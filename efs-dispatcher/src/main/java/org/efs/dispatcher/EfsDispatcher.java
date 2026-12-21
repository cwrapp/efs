//
// Copyright 2025, 2026 Charles W. Rapp
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
//

package org.efs.dispatcher;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigBeanFactory;
import com.typesafe.config.ConfigException;
import com.typesafe.config.ConfigFactory;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import java.io.File;
import java.time.Duration;
import java.util.Arrays;
import java.util.Deque;
import java.util.Formatter;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import net.sf.eBus.util.ValidationException;
import net.sf.eBus.util.Validator;
import org.efs.dispatcher.AgentStatusEvent.RegistrationStatus;
import org.efs.dispatcher.EfsDispatcherThreadAbstract.DispatcherThreadStats;
import org.efs.dispatcher.config.EfsDispatcherConfig;
import org.efs.dispatcher.config .EfsDispatchersConfig;
import org.efs.dispatcher.config.ThreadAffinityConfig;
import org.efs.dispatcher.config.ThreadType;
import org.efs.event.IEfsEvent;
import org.jctools.queues.atomic.MpmcAtomicArrayQueue;
import org.jctools.queues.atomic.MpscAtomicArrayQueue;
import org.jctools.util.Pow2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * This class forwards {@link IEfsEvent events} to
 * {@link IEfsAgent agents} and has each agent process those
 * events in a way that is effectively single-threaded. See the
 * {@link org.efs.dispatcher package info} for detailed
 * explanation on how dispatchers, agents, and events work
 * together to accomplish this.
 * <h2>Creating Dispatchers</h2>
 * There are three ways to create dispatchers in an application:
 * <ol>
 *   <li>
 *     loading that typesafe configuration file manually via
 *     {@link EfsDispatcher#loadDispatchersConfigFile(File)},
 *   </li>
 *   <li>
 *     manually creating an
 *     {@link EfsDispatchersConfig EfsDispatchersConfig}
 *     and loading it via
 *     {@link EfsDispatcher#loadDispatchers(EfsDispatchersConfig)}
 *     (not recommend - next option preferred), and
 *   </li>
 *   <li>
 *     use
 *     {@link EfsDispatcher.Builder EfsDispatcher.Builder}
 *     to programmatically create dispatchers. See {@code Builder}
 *     class javadoc for detailed explanation on building a
 *     dispatcher.
 *   </li>
 * </ol>
 * <p>
 * For example, the following creates and starts an EFS
 * dispatcher with two blocking worker threads. The call to
 * {@code build()} stores the dispatcher by name and starts its
 * threads before returning.
 * </p>
 * <pre><code>import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.EfsDispatcher.DispatcherType;
import org.efs.dispatcher.IEfsDispatcher;
import org.efs.dispatcher.config.ThreadType;

final IEfsDispatcher orderDispatcher =
    EfsDispatcher.builder("OrderDispatcher")
                 .dispatcherType(DispatcherType.EFS)
                 .threadType(ThreadType.BLOCKING)
                 .numThreads(2)
                 .eventQueueCapacity(128)
                 .runQueueCapacity(16)
                 .maxEvents(8)
                 .build();</code></pre>
 * <p>
 * Create and register agents after the dispatcher has been built:
 * </p>
 * <pre><code>final IEfsAgent orderAgent = new OrderAgent();

EfsDispatcher.register(orderAgent, "OrderDispatcher");</code></pre>
 * <p>
 * <strong>Note:</strong> dispatchers must be created and started
 * when the application starts and are run for application's
 * duration. Dispatchers must be up and running prior to create
 * any {@link IEfsAgent} instances which are dependent on
 * specific dispatchers. If an agent is
 * {@link EfsDispatcher#register(IEfsAgent, String) registered}
 * to an undefined dispatcher, this results in a thrown
 * {@code IllegalArgumentException} due to an unknown dispatcher.
 * </p>
 * <p>
 * Also note that there is no way is provided to stop a
 * dispatcher once started.
 * </p>
 * <h2>Creating a Pinned Dispatcher</h2>
 * <p>
 * A {@link DispatcherType#EFS_PINNED pinned dispatcher}
 * contains a single
 * {@link EfsDispatcherThreadPinned pinned thread} and a single
 * {@link IEfsAgent pinned agent}. The thread <em>must</em>
 * have core affinity set because the agent busy spins on its
 * event queue, waiting for events to arrive. The pinned
 * dispatcher's goal is to deliver events to the agent as rapidly
 * as possible.
 * </p>
 * <p>
 * This dispatcher differs from the other types in that:
 * </p>
 * <ul>
 *   <li>
 *     Dispatcher has exactly one thread associated with it, no
 *     more, no less.
 *   </li>
 *   <li>
 *     There is no run queue.
 *   </li>
 *   <li>
 *     Agent is constantly waiting for events to arrive. That
 *     means the agent is always running in its dispatcher
 *     thread.
 *   </li>
 *   <li>
 *     Agent is registered with its pinned dispatcher when that
 *     dispatcher is built. That means the agent must be created
 *     <em>before</em> the dispatcher.
 *   </li>
 *   <li>
 *     Agent cannot be de-registered from its dispatcher.
 *   </li>
 * </ul>
 * <p>
 * The pinned agent must be created before the dispatcher. The
 * following example assigns the dispatcher thread to any
 * available core, binds the thread to that core, and reserves
 * the whole core:
 * </p>
 * <pre><code>import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.EfsDispatcher.DispatcherType;
import org.efs.dispatcher.IEfsAgent;
import org.efs.dispatcher.IEfsDispatcher;
import org.efs.dispatcher.config.ThreadAffinityConfig;
import org.efs.dispatcher.config.ThreadAffinityConfig.AffinityType;

final IEfsAgent marketDataAgent = new MarketDataAgent();
final ThreadAffinityConfig affinity = new ThreadAffinityConfig();
affinity.setAffinityType(AffinityType.ANY_CORE);
affinity.setBindFlag(true);
affinity.setWholeCoreFlag(true);

final IEfsDispatcher marketDataDispatcher =
    EfsDispatcher.builder("MarketDataDispatcher")
                 .dispatcherType(DispatcherType.EFS_PINNED)
                 .threadAffinity(affinity)
                 .eventQueueCapacity(1024)
                 .pinnedAgent(marketDataAgent)
                 .build();</code></pre>
 * <p>
 * Building the dispatcher registers the agent and starts its
 * pinned thread. Do not call
 * {@link EfsDispatcher#register(IEfsAgent, String)} for this
 * agent.
 * </p>
 * <p>
 * Unlike {@code EFS} and {@code SPECIAL} dispatcher types,
 * an {@code EFS_PINNED} dispatcher cannot be defined in a
 * configuration file and automatically created when that file
 * is loaded. That is due to the fact that the pinned agent must
 * be created <em>before</em> the pinned dispatcher. Therefore,
 * pinned dispatchers may only be created programatically.
 * </p>
 * <p>
 * Pinned dispatchers should be used with care and should be
 * considered an advanced use of {@code EfsDispatcher}. This
 * type requires an understanding of core isolation from the
 * operating system and thread/core affinity.
 * </p>
 *
 * @see EfsDispatcherConfig
 * @see EfsDispatcher.Builder
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsDispatcher
    implements IEfsDispatcher
{
//---------------------------------------------------------------
// Member Enums.
//

    /**
     * A dispatcher is either stopped, started, or failed to
     * start.
     */
    public enum DispatcherState
    {
        /**
         * Dispatcher is stopped, has no subordinate threads, and
         * may be started.
         */
        STOPPED,

        /**
         * Dispatcher is successfully started and its subordinate
         * threads are running, and may be stopped.
         */
        STARTED,

        /**
         * Dispatcher failed to start and may not be re-started.
         */
        START_FAILED
    } // end of enum DispatcherState

//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Thread name format consists of:
     * <ul>
     *   <li>
     *     thread type ("hot" or "cold"),
     *   </li>
     *   <li>
     *     thread index, and
     *   </li>
     *   <li>
     *     dispatcher name.
     *   </li>
     * </ul>
     */
    public static final String THREAD_NAME_FORMAT =
        "[[%s-%d]%s]";

    /**
     * Hot thread type. Means thread either busy spin, parking
     * spin, or yielding spin.
     */
    public static final String HOT_THREAD = "Hot";

    /**
     * Cold thread type. Means thread is blocking.
     */
    public static final String COLD_THREAD = "Cold";

    /**
     * Thread which checks for ready agents not on run queue is
     * named "[Cold-0]agent-monitor". This thread is not
     * associated with any {@code EfsDispatcher} instance.
     */
    public static final String MONITOR_THREAD_NAME =
        String.format(THREAD_NAME_FORMAT,
                      COLD_THREAD,
                      0,
                      "agent-monitor");

    /**
     * Check for ready agents not on run queue every {@value}
     * milliseconds.
     */
    public static final long MONITOR_DELAY = 100; // millis

    /**
     * Run-ready agent monitory {@code MONITOR_DELAY} is in
     * milliseconds.
     */
    public static final TimeUnit MONITOR_UNIT =
        TimeUnit.MILLISECONDS;

    //
    // Default values.
    //

    /**
     * Default dispatcher thread type is
     * {@link ThreadType#BLOCKING}.
     */
    public static final ThreadType DEFAULT_THREAD_TYPE =
        ThreadType.BLOCKING;

    /**
     * Default dispatcher has {@link Thread#NORM_PRIORITY}
     * priority.
     */
    public static final int DEFAULT_PRIORITY =
        Thread.NORM_PRIORITY;

    /**
     * Default dispatcher event queue capacity is {@value}.
     */
    public static final int DEFAULT_EVENT_QUEUE_CAPACITY = 1_024;

    /**
     * Event queue minimum allowed size is {@value}.
     */
    public static final int MIN_QUEUE_SIZE = 2;

    /**
     * Default dispatcher run queue capacity is {@value}.
     */
    public static final int DEFAULT_RUN_QUEUE_CAPACITY = 64;

    /**
     * The default spin limit is {@value} calls to
     * {@link java.util.Queue#poll()} before parking or yielding.
     */
    public static final int DEFAULT_SPIN_LIMIT = 2_500_000;

    /**
     * The default park time after spinning is 1 microsecond.
     */
    public static final Duration DEFAULT_PARK_TIME =
        Duration.ofNanos(1_000L);

    /**
     * The default maximum events per call out is {@value}.
     */
    public static final int DEFAULT_MAX_EVENTS = 4;

    //
    // Property keys.
    //

    /**
     * Key {@value} sets dispatcher thread name prefix.
     */
    public static final String DISPATCHER_NAME_KEY =
        "dispatcherName";

    /**
     * Key {@value} sets dispatcher thread count;
     */
    public static final String NUM_THREADS_KEY = "numThreads";

    /**
     * Key {@value} sets dispatcher thread type.
     * <p>
     * The default value is {@link #DEFAULT_THREAD_TYPE}.
     * </p>
     */
    public static final String THREAD_TYPE_KEY = "threadType";

    /**
     * Key {@value} sets thread spin limit for
     * {@link ThreadType#SPINPARK spin+park} or
     * {@link ThreadType#SPINYIELD} thread types.
     * This setting defines the number of times the dispatcher
     * thread may call {@link java.util.Queue#poll()} before
     * parking or yielding.
     * <p>
     * This value must be &gt; zero.
     * </p>
     * <p>
     * Default values is {@link #DEFAULT_SPIN_LIMIT}.
     * </p>
     * <p>
     * This property is ignored is the thread type is not
     * spin+park or spin+yield.
     * </p>
     */
    public static final String SPIN_LIMIT_KEY = "spinLimit";

    /**
     * Key {@value} sets park time for
     * {@link ThreadType#SPINPARK spin+park} dispatcher thread.
     * This setting specifies <em>nanosecond</em> park time taken
     * between {@link java.util.Queue#poll() poll} spin cycles.
     * <p>
     * This value must be &gt; zero.
     * </p>
     * <p>
     * Default values is {@link #DEFAULT_PARK_TIME}.
     * </p>
     * <p>
     * This property is ignored is the thread type is not
     * spin+park.
     * </p>
     */
    public static final String PARK_TIME_KEY = "parkTime";

    /**
     * Key {@value} sets dispatcher thread priority.
     * <p>
     * The default value is {@link Thread#NORM_PRIORITY}.
     * </p>
     */
    public static final String PRIORITY_KEY = "priority";

    /**
     * Key {@value} set agent maximum events per call out.
     * When a agent hits this limit, that agent is
     * placed back on the run queue.
     */
    public static final String MAX_EVENTS_KEY = "maxEvents";

    /**
     * Key {@value} sets dispatcher thread type.
     * This property allows efs events to be executed on
     * supported third-party threads.
     * <p>
     * The default value is {@link DispatcherType#EFS}.
     * </p>
     */
    public static final String DISPATCHER_TYPE_KEY =
        "dispatcherType";

    /**
     * Key {@value} sets dispatcher method.
     */
    public static final String DISPATCHER_KEY = "dispatcher";

    /**
     * Key {@value} sets efs agent maximum event queue capacity.
     * This value is used only for non-blocking dispatcher
     * thread types.
     * <p>
     * Default value is {@link #DEFAULT_EVENT_QUEUE_CAPACITY}.
     * </p>
     */
    public static final String EVENT_QUEUE_CAPACITY_KEY =
        "eventQueueCapacity";

    /**
     * Key {@value} sets run queue maximum size. Only used for
     * non-blocking thread types.
     * <p>
     * Default value is {@link #DEFAULT_RUN_QUEUE_CAPACITY}.
     * </p>
     */
    public static final String RUN_QUEUE_CAPACITY_KEY =
        "runQueueCapacity";

    /**
     * Key {@value} sets HFT thread affinity. Only used for
     * spinning thread type.
     * <p>
     * Default value is {@code null}.
     * </p>
     */
    public static final String AFFINITY_KEY = "threadAffinity";

    /**
     * Key {@value} sets solitary agent for a pinned dispatcher.
     * May not be set for other dispatcher types.
     * <p>
     * Default value is {@code null}.
     * </p>
     */
    public static final String PINNED_AGENT_KEY = "pinnedAgent";

    //
    // Exception messages.
    //

    /**
     * Invalid name {@code IllegalArgumentException} message is
     * {@value}.
     */
    public static final String INVALID_NAME =
        "name is either null, empty, or blank string";

    /**
     * {@code IllegalArgumentException} for an invalid thread
     * name has message {@value}.
     */
    public static final String INVALID_THREAD_NAME =
        "threadName is either null, an empty string, or blank";

    /**
     * Missing agent name message is {@value}.
     */
    public static final String MISSING_AGENT_NAME =
        "agent name is either null, empty, or blank string";

    /**
     * Invalid dispatcher type {@code NullPointerException}
     * message is {@value}.
     */
    public static final String NULL_TYPE = "type is null";

    /**
     * {@code NullPointerException} for a null thread type has
     * message {@value}.
     */
    public static final String NULL_THREAD_TYPE =
        "threadType is null";

    /**
     * Invalid efs agent {@code NullPointerException} message
     * is {@value}.
     */
    public static final String NULL_AGENT = "agent is null";

    /**
     * Invalid dispatch task {@code NullPointerException}
     * message is {@value}.
     */
    public static final String NULL_TASK = "task is null";

    /**
     * Invalid callback {@code NullPointerException} message is
     * {@value}.
     */
    public static final String NULL_CALLBACK =
        "callback is null";

    /**
     * Invalid event {@code NullPointerException} message is
     * {@value}.
     */
    public static final String NULL_EVENT = "event is null";

    /**
     * Invalid dispatcher configuration file
     * {@code NullPointException} message is {@value}.
     */
    public static final String NULL_CONFIG_FILE =
        "configFile is null";

    /**
     * Invalid dispatch target {@code NullPointerException}
     * message is {@value}.
     */
    public static final String NULL_DISPATCH_TARGET =
        "target is null";

    /**
     * Null park time {@code NullPointerException} message is
     * {@value}.
     */
    public static final String NULL_TIME = "time is null";

    /**
     * Null dispatcher {@code NullPointerException} message is
     * {@value}.
     */
    public static final String NULL_DISPATCHER =
        "dispatcher is null";

    /**
     * {@code NullPointerException} for a null run queue has
     * message {@value}.
     */
    public static final String NULL_RUN_QUEUE = "queue is null";

    /**
     * Invalid thread count {@code IllegalArgumentException}
     * message is {@value}.
     */
    public static final String INVALID_NUM_THREADS =
        "numThreads <= zero";

    /**
     * Out-of-bounds thread priority
     * {@code IllegalArgumentException} message is {@value}.
     */
    public static final String INVALID_PRIORITY =
        "priority out of bounds";

    /**
     * Spin limit &le; zero
     * {@code IllegalArgumentException} message is {@value}.
     */
    public static final String INVALID_SPIN_LIMIT =
        "limit <= zero";

    /**
     * Park time &le; zero
     * {@code IllegalArgumentException} message is {@value}.
     */
    public static final String INVALID_TIME =
        "time <= zero";

    /**
     * Event queue capacity &lt; {@link #MIN_QUEUE_SIZE}
     * {@code IllegalArgumentException} message is {@value}.
     */
    public static final String INVALID_EVENT_QUEUE_CAPACITY =
        "capacity < " + MIN_QUEUE_SIZE;

    /**
     * Run queue capacity &le; zero
     * {@code IllegalArgumentException} message is {@value}.
     */
    public static final String INVALID_RUN_QUEUE_CAPACITY =
        "capacity <= zero";

    /**
     * Maximum allowed events &le; zero
     * {@code IllegalArgumentException} message is {@value}.
     */
    public static final String INVALID_MAX_EVENTS =
        "maxEvents <= zero";

    /**
     * An agent not registered with a dispatcher
     * results in an {@code IllegalStateException} with message
     * {@value} containing agent name.
     */
    public static final String UNREGISTERED_AGENT =
        "%s is not registered with a dispatcher";

    /**
     * An agent pinned to a dispatcher may not be de-registered
     * directly expect by class the dispatcher.
     */
    public static final String PINNED_AGENT =
       "%s is pinned to dispatcher, cannot de-register";

    /**
     * {@code NullPointerException} for a null agent names list
     * has message {@value}.
     */
    public static final String NULL_AGENT_NAMES =
        "agentNames is null";

    /**
     * A crash identifier &lt; zero results in a thrown
     * {@code IllegalArgumentException} where message is
     * {@value}.
     */
    public static final String INVALID_CRASH_ID =
        "crashId < zero";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Maps dispatcher name to its dispatcher instance.
     */
    private static final Map<String, IEfsDispatcher> sDispatchers =
        new ConcurrentHashMap<>();

    /**
     * Maps {@link IEfsAgent#name()} to its matching
     * {@code EfsAgent}. This is why efs object names must be
     * unique within the JVM.
     */
    private static final Map<String, EfsAgentAbstract> sAgents =
        new ConcurrentHashMap<>();

    /**
     * Maps agent name to its registration status listeners.
     * Listeners must be stored here rather than in
     * {@link EfsAgentAbstract} because a listener may be
     * registered prior to agent registration - which creates
     * the efs agent instance.
     */
    private static final Map<String,
                             Deque<EfsDispatchTarget<AgentStatusEvent>>> sStatusListeners =
        new ConcurrentHashMap<>();

    /**
     * Single-thread scheduled executor service named
     * {@link #MONITOR_THREAD_NAME}.
     */
    private static final ScheduledExecutorService sTimerService;

    /**
     * When executed, checks for agents which are ready to run
     * but not posted to run queue. These agents are then posted
     * to run queue.
     * <p>
     * This timer runs for the JDK duration.
     * </p>
     */
    private static ScheduledFuture<?> sMonitorTimer;

    /**
     * Logging subsystem interface. Must use slf4j Logger and
     * not {@code AsyncLogger] due to {@code AsyncLogger} being
     * dependent on {@code EfsDispatcher}.
     */
    private static final Logger sLogger =
        LoggerFactory.getLogger(EfsDispatcher.class);

    // Class static initialization.
    static
    {
        sTimerService =
            Executors.newSingleThreadScheduledExecutor(
                EfsDispatcher::createMonitorThread);

        sLogger.trace(
            "Scheduling monitor timer to run every {} {}.",
            MONITOR_DELAY,
            MONITOR_UNIT);

        sMonitorTimer =
            sTimerService.scheduleAtFixedRate(
                EfsDispatcher::checkForReadyAgents,
                MONITOR_DELAY,
                MONITOR_DELAY,
                MONITOR_UNIT);

        sLogger.trace("Monitor timer state {}.",
                      sMonitorTimer.state());
    } // end of class static initialization.

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Thread name prefix which is combined with an integer index
     * to create {@link EfsDispatcherThread} name.
     */
    private final String mDispatcherName;

    /**
     * The dispatcher type. Defines the dispatch method handle.
     */
    private final DispatcherType mDispatcherType;

    /**
     * Dispatcher threads associated with an
     * {@link DispatcherType#EFS efs} dispatcher. Will be an
     * empty thread for a special dispatcher.
     */
    private final EfsDispatcherThreadAbstract[] mThreads;

    /**
     * Thread runs at this priority. Must be
     * &ge; {@link Thread#MIN_PRIORITY} and
     * &le; {@link Thread#MAX_PRIORITY}.
     */
    private final int mPriority;

    /**
     * Specifies thread operation: blocking, spinning,
     * spin+park, or spin+yield.
     */
    private final ThreadType mThreadType;

    /**
     * If {@link #mThreadType} is
     * {@link ThreadType#SPINPARK spin+park} or
     * {@link ThreadType#SPINYIELD spin+yield}, then spin
     * this many times on trying to acquire the next agent
     * before parking/yielding.
     */
    private final long mSpinLimit;

    /**
     * If {@link #mThreadType} is
     * {@link ThreadType#SPINPARK spin+park}, then park for
     * this many time limit before returning to spinning.
     */
    private final Duration mParkTime;

    /**
     * Optional thread affinity configuration. Defaults to
     * {@code null}. Thread affinity should be considered
     * when using {@link ThreadType#SPINNING} thread type.
     */
    @Nullable private final ThreadAffinityConfig mAffinity;

    /**
     * Specifies efs agent event queue capacity.
     */
    private final int mEventQueueCapacity;

    /**
     * Maximum number of events a agent may execute per call out.
     */
    private final int mMaxEvents;

    /**
     * Dispatch run queue shared by dispatcher threads. This
     * value is {@code null} for special dispatcher type.
     */
    @Nullable private final Queue<EfsAgent> mRunQueue;

    /**
     * Used to post agent process event to special dispatcher
     * queue.
     */
    private final Consumer<Runnable> mEventDispatcher;

    /**
     * Method used to post agents to run queue. Defaults to
     * {@link #doDispatch(EfsAgent)}.
     */
    private final Consumer<EfsAgent> mDispatcher;

    /**
     * Tracks this dispatcher's current state. When dispatcher
     * is stopped, subordinate dispatcher threads do not
     * exist.
     */
    private volatile DispatcherState mState;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new efs dispatcher instance based on builder
     * settings.
     * @param builder contains valid efs dispatcher settings.
     */
    private EfsDispatcher(final Builder builder)
    {
        mDispatcherName = builder.mDispatcherName;
        mThreadType = builder.mThreadType;
        mSpinLimit = builder.mSpinLimit;
        mParkTime = builder.mParkTime;
        mPriority = builder.mPriority;
        mAffinity = builder.mAffinity;
        mDispatcherType = builder.mDispatcherType;
        mEventQueueCapacity = builder.mEventQueueCapacity;
        mMaxEvents = builder.mMaxEvents;
        mRunQueue = builder.mRunQueue;
        mEventDispatcher = builder.mSpecialDispatcher;
        mDispatcher = (mDispatcherType == DispatcherType.EFS ?
                       this::doDispatch :
                       this::doSpecialDispatch);
        mThreads =
            switch (mDispatcherType)
            {
                case EFS ->
                    new EfsDispatcherThreadAbstract[builder.mNumThreads];
                case EFS_PINNED ->
                    new EfsDispatcherThreadAbstract[1];
                default -> new EfsDispatcherThreadAbstract[0];
        };

        // A special dispatcher type is considered already
        // started.
        mState = (mDispatcherType == DispatcherType.SPECIAL ?
                  DispatcherState.STARTED :
                  DispatcherState.STOPPED);
    } // end of EfsDispatcher(Builder)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // IEfsDispatcher Interface Implementation.
    //

    /**
     * Returns dispatcher name.
     * @return dispatcher name.
     */
    @Override
    public String name()
    {
        return (mDispatcherName);
    } // end of name()

    /**
     * Returns dispatcher type.
     * @return dispatcher type.
     */
    @Override
    public DispatcherType dispatcherType()
    {
        return (mDispatcherType);
    } // end of dispatcherType()

    /**
     * Returns dispatcher's subordinate thread count.
     * @return dispatcher thread count.
     */
    @Override
    public int threadCount()
    {
        return (mThreads.length);
    } // end of threadCount()

    /**
     * Returns maximum number of events an agent is allowed to
     * process per callback.
     * @return maximum events per agent callback.
     */
    @Override
    public int maxEvents()
    {
        return (mMaxEvents);
    } // end of maxEvents()

    /**
     * Returns configured agent event queue maximum capacity.
     * @return agent event queue maximum capacity.
     */
    @Override
    public int eventQueueCapacity()
    {
        return (mEventQueueCapacity);
    } // end of eventQueueCapacity()

    /**
     * Enqueues given agent to this dispatcher's run queue.
     * @param agent enqueue this efs agent.
     * @throws IllegalStateException
     * if dispatcher run queue is full and {@code agent} was not
     * enqueued.
     */
    @Override
    public void dispatch(final EfsAgent agent)
    {
        // Note: this consumer lambda posts agent to the
        // dispatcher's agent run queue.
        mDispatcher.accept(agent);
    } // end of dispatch(IEfsAgent)

    //
    // end of IEfsDispatcher Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    /**
     * Returns text containing efs dispatcher settings.
     * @return efs dispatcher settings in text.
     */
    @Override
    public String toString()
    {
        final StringBuilder output = new StringBuilder();

        output.append('[').append(mDispatcherName)
              .append(" type=").append(mDispatcherType)
              .append(", # threads=").append(mThreads.length)
              .append(", priority=").append(mPriority)
              .append(", max events=").append(mMaxEvents)
              .append(", thread type=").append(mThreadType);

        if (mThreadType == ThreadType.SPINPARK ||
            mThreadType == ThreadType.SPINYIELD)
        {
            output.append(", spin limit=").append(mSpinLimit);

            if (mThreadType == ThreadType.SPINPARK)
            {
                output.append(", park time=").append(mParkTime);
            }
        }

        return (output.append(']').toString());
    } // end of toString()

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns current dispatcher agentState.
     * @return dispatcher agentState.
     */
    public DispatcherState dispatcherState()
    {
        return (mState);
    } // end of dispatcherState()

    /**
     * Returns underlying thread type.
     * @return underlying thread type.
     */
    public ThreadType threadType()
    {
        return (mThreadType);
    } // end of threadType()

    /**
     * Returns priority of dispatcher threads.
     * @return dispatcher thread priorty.
     */
    public int priority()
    {
        return (mPriority);
    } // end of priority()

    /**
     * Returns {@code true} if given agent is currently
     * registered with an efs dispatcher and {@code false} if not
     * registered.
     * @param agent check if this agent is registered with an
     * efs dispatcher.
     * @return {@code true} if {@code agent} is currently
     * registered.
     * @throws NullPointerException
     * if {@code agent} is {@code null}.
     *
     * @see #register(IEfsAgent, String)
     * @see #deregister(IEfsAgent)
     */
    public static boolean isRegistered(final IEfsAgent agent)
    {
        Objects.requireNonNull(agent, NULL_AGENT);

        return (sAgents.containsKey(agent.name()));
    } // end of isRegistered(IEfsAgent)

    /**
     * Returns efs agent instance with the given name. If there
     * is no such named agent, then returns {@code null}.
     * @param agentName find agent with this name.
     * @return efs agent named {@code agentName}.
     */
    @Nullable public static IEfsAgent agent(final String agentName)
    {
        final EfsAgentAbstract agent = sAgents.get(agentName);

        return (agent == null ? null : agent.agent());
    } // end of agent(String)

    /**
     * Returns agent's assigned dispatcher's name. If agent is
     * not currently registered, then returns {@code null}.
     * @param agent registered agent.
     * @return agent's assigned dispatcher's name.
     * @throws NullPointerException
     * if {@code agent} is {@code null}.
     */
    @Nullable public static String dispatcher(final IEfsAgent agent)
    {
        String retval = null;

        Objects.requireNonNull(agent, NULL_AGENT);

        final EfsAgentAbstract efsAgent =
            sAgents.get(agent.name());

        if (efsAgent != null)
        {
            retval = (efsAgent.dispatcher()).name();
        }

        return (retval);
    } // end of dispatcher(IEfsAgent)

    /**
     * Returns {@code true} if given name is a known dispatcher
     * and {@code false} otherwise.
     * @param name unique dispatcher name.
     * @return {@code true} if {@code name} is a known
     * dispatcher.
     * @throws IllegalArgumentException
     * if {@code name} is either {@code null} or an empty string.
     */
    public static boolean isDispatcher(final String name)
    {
        if (Strings.isNullOrEmpty(name) || name.isBlank())
        {
            throw (new IllegalArgumentException(INVALID_NAME));
        }

        return (sDispatchers.containsKey(name));
    } // end of isDispatcher(String)

    /**
     * Returns an immutable copy of dispatcher names.
     * @return dispatcher names list.
     */
    public static List<String> dispatcherNames()
    {
        return (ImmutableList.copyOf(sDispatchers.keySet()));
    } // end of dispatcherNames()

    /**
     * Returns dispatcher associated with the given name. Returns
     * {@code null} if no dispatcher is associated with the name.
     * @param name dispatcher name.
     * @return dispatcher named {@code name}.
     * @throws IllegalArgumentException
     * if {@code name} is {@code null} or an empty string.
     */
    public static @Nullable IEfsDispatcher getDispatcher(final String  name)
    {
        if (Strings.isNullOrEmpty(name) || name.isBlank())
        {
            throw (new IllegalArgumentException(INVALID_NAME));
        }

        return (sDispatchers.get(name));
    } // end of getDispatcher(String)

    /**
     * Returns named dispatcher's performance statistics
     * snapshot. This snapshot is <em>not</em> dynamically
     * updated. This method must be called to receive changes
     * in dispatcher's performance.
     * <p>
     * <strong>Note:</strong> when using a
     * {@link DispatcherType#EFS_PINNED pinned dispatcher},
     * dispatcher stats will most likely be empty because a
     * pinned dispatcher has only one thread and one registered
     * agent where the dispatcher's thread spends all its time
     * {@link EfsAgentPinned#processEvents() processing agent events}.
     * Therefore there are no dispatcher, thread, or agent stats
     * to collect.
     * </p>
     * @param name dispatcher name.
     * @return named dispatcher's performance.
     * @throws IllegalArgumentException
     * if {@code name} is either {@code null} or an empty string.
     */
    public static @Nullable DispatcherStats performanceStats(final String name)
    {
        final EfsDispatcher dispatcher;

        if (Strings.isNullOrEmpty(name) || name.isBlank())
        {
            throw (
                new IllegalArgumentException(INVALID_NAME));
        }

        dispatcher = (EfsDispatcher) sDispatchers.get(name);

        return (dispatcher == null ?
                null :
                dispatcher.performanceStats());
    } // end of performanceStats(String)

    /**
     * Returns current efs agents in an immutable list.
     * @return immutable list of efs agents.
     */
    /* package */ static List<EfsAgentAbstract> agents()
    {
        return (ImmutableList.copyOf(sAgents.values()));
    } // end of agents()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Registers agent with named dispatcher. Allows programmatic
     * matching of agents with dispatcher.
     * @param agent assign this agent with named dispatcher.
     * @param dispatcherName unique dispatcher name.
     * @throws NullPointerException
     * if {@code agent} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code agent.name()} returns a {@code null}, empty, or
     * blank string or dispatcher name is {@code null}, empty, or
     * blank string. or an unknown dispatcher.
     * @throws IllegalStateException
     * if this dispatcher is pinned (and so new agents cannot be
     * registered to it) or {@code agent} is already registered.
     *
     * @see #dispatch(Runnable, IEfsAgent)
     * @see #dispatch(Consumer, IEfsEvent, IEfsAgent)
     * @see #deregister(IEfsAgent)
     */
    public static void register(final IEfsAgent agent,
                                final String dispatcherName)
    {
        Objects.requireNonNull(agent, NULL_AGENT);
        validateDispatcherName(dispatcherName);
        validateAgentName(agent);

        doRegister(agent, sDispatchers.get(dispatcherName));
    } // end of register(IEfsAgent, String)

    /**
     * Forwards event to agent using given callback.
     * <p>
     * {@code callback} should reference a method in agent but
     * this is not enforced.
     * </p>
     * <p>
     * <strong>Note:</strong> an {@code IllegalStateException} if
     * {@code agent} is not currently registered with a
     * dispatcher <em>but</em> if agent is de-registered
     * simultaneously with this call, it is possible for the
     * event to be either posted to agent event queue or
     * quietly dropped. This behavior is not a problem since
     * events are not normally expected to be delivered after
     * de-registration (but may still happen).
     * </p>
     * @param <E> event class.
     * @param callback {@code Consumer} instance used to forward
     * {@code event} to {@code agent}.
     * @param event send this event to {@code agent}.
     * @param agent efs agent to receive given event.
     * @throws NullPointerException
     * if either {@code callback}, {@code event}, {@code agent},
     * or agent name is {@code null}.
     * @throws IllegalStateException
     * if {@code agent} is not
     * {@link #register(IEfsAgent, String) registered} or if
     * {@code agent}'s event queue is full preventing
     * {@code event} from being enqueued.
     *
     * @see #register(IEfsAgent, String)
     * @see #dispatch(Runnable, IEfsAgent)
     * @see #deregister(IEfsAgent)
     */
    public static <E extends IEfsEvent> void dispatch(final Consumer<E> callback,
                                                      final E event,
                                                      final IEfsAgent agent)
    {
        final EfsAgentAbstract efsAgent;

        Objects.requireNonNull(callback, NULL_CALLBACK);
        Objects.requireNonNull(event, NULL_EVENT);
        Objects.requireNonNull(agent, NULL_AGENT);
        Objects.requireNonNull(agent.name(), MISSING_AGENT_NAME);

        efsAgent = validateAgentDispatch(agent);
        efsAgent.dispatch(callback, event);
    } // end of dispatch(Consumer<>, E, IEfsAgent)

    /**
     * Forwards event to agent and callback contained in dispatch
     * target.
     * <p>
     * <strong>Note:</strong> an {@code IllegalStateException} if
     * {@code agent} is not currently registered with a
     * dispatcher <em>but</em> if agent is de-registered
     * simultaneously with this call, it is possible for the
     * event to be either posted to agent event queue or
     * quietly dropped. This behavior is not a problem since
     * events are not normally expected to be delivered after
     * de-registration (but may still happen).
     * </p>
     * @param <E> event class.
     * @param target contains non-{@code null} callback and agent
     * to which {@code event} is dispatched.
     * @param event send this event to targeted agent.
     * @throws NullPointerException
     * if either {@code target} or {@code event} is {@code null}.
     * @throws IllegalStateException
     * if {@code agent}'s event queue is full preventing
     * {@code event} from being enqueued.
     */
    public static <E extends IEfsEvent> void dispatch(final EfsDispatchTarget<E> target,
                                                      final E event)
    {
        Objects.requireNonNull(target, NULL_DISPATCH_TARGET);
        Objects.requireNonNull(event, NULL_EVENT);

        // Note: no need to validate that target agent is
        // registered with a dispatcher because EfsDispatchTarget
        // constructor made that check.

        target.dispatch(event);
    } // end of dispatch(EfsDispatchTarget)

    /**
     * Executes given task in agent dispatcher inline with
     * dispatched tasks. This means task is performed in agent's
     * virtually single threaded manner.
     * @param task perform this task inline with events.
     * @param agent run {@code task} inline with this agent's
     * events.
     * @throws NullPointerException
     * if either {@code task}, {@code agent}, or agent name is
     * {@code null}.
     * @throws IllegalStateException
     * if {@code agent} is not registered with a dispatcher or
     * agent's event queue is full preventing {@code task} from
     * being enqueued.
     *
     * @see #register(IEfsAgent, String)
     * @see #dispatch(Consumer, IEfsEvent, IEfsAgent)
     * @see #deregister(IEfsAgent)
     */
    public static void dispatch(final Runnable task,
                                final IEfsAgent agent)
    {
        final EfsAgentAbstract efsAgent;

        Objects.requireNonNull(task, NULL_TASK);
        Objects.requireNonNull(agent, NULL_AGENT);
        Objects.requireNonNull(agent.name(), MISSING_AGENT_NAME);

        efsAgent = validateAgentDispatch(agent);

        try
        {
            efsAgent.dispatch(
                new RunnableTask(task, agent.name()));
        }
        catch (IllegalStateException statex)
        {
            // Agent is crashed due to event queue overflow.
            // Forward the crash status, then re-throw. The crash
            // task will de-register this agent after cleanup.
            if (!(efsAgent instanceof EfsAgentPinned))
            {
                forwardStatus(
                    agent.name(), RegistrationStatus.CRASHED);
            }

            throw (statex);
        }
    } // end of dispatch(Runnable, IEfsAgent)

    /**
     * De-registers agent from its dispatcher.
     * <p>
     * <strong>Note:</strong> it is still possible that an event
     * will still be delivered to agent after this call due to
     * this de-registration and event dispatch occurring on
     * different, concurrent threads. Therefore care must be
     * taken to handle this possibility.
     * </p>
     * @param agent de-register this agent from its dispatcher.
     * @throws NullPointerException
     * if {@code agent} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code agent} name is either {@code null}, empty, or
     * blank string.
     * @throws IllegalStateException
     * if {@code agent} is pinned to the dispatcher.
     *
     * @see #register(IEfsAgent, String)
     * @see #dispatch(Runnable, IEfsAgent)
     * @see #dispatch(Consumer, IEfsEvent, IEfsAgent)
     */
    public static void deregister(final IEfsAgent agent)
    {
        final EfsAgentAbstract efsAgent;
        final String agentName;

        Objects.requireNonNull(agent, NULL_AGENT);
        validateAgentName(agent);

        agentName = agent.name();
        efsAgent = sAgents.get(agentName);

        // Ignore un-registered efs agent.
        if (efsAgent != null)
        {
            // Is this a pinned agent?
            if (efsAgent instanceof EfsAgentPinned)
            {
                // Yes. Cannot de-register a pinned agent.
                throw (
                    new IllegalStateException(
                        String.format(
                            PINNED_AGENT, agentName)));
            }

            // Remove from agents map and mark as de-registered.
            sAgents.remove(agentName);
            efsAgent.deregister();

            // Inform agent status listeners that agent is now
            // de-registered.
            forwardStatus(
                agentName, RegistrationStatus.DEREGISTERED);
        }
    } // end of deregister(IEfsAgent)

    /**
     * Adds registration listener for agents named in the given
     * list and reports each agent's current registration status.
     * @param agentNames listen to registration status change for
     * these named agents.
     * @param target post {@link AgentStatusEvent}s to this
     * dispatch target.
     * @throws NullPointerException
     * if either {@code agentNames} or {@code target} is
     * {@code null}.
     * @throws IllegalArgumentException
     * if {@code agentNames} contains an invalid agent name.
     */
    public static void addStatusListener(final List<String> agentNames,
                                         final EfsDispatchTarget<AgentStatusEvent> target)
    {
        Deque<EfsDispatchTarget<AgentStatusEvent>> listeners;
        RegistrationStatus status;

        Objects.requireNonNull(agentNames, NULL_AGENT_NAMES);
        Objects.requireNonNull(target, NULL_DISPATCH_TARGET);
        validateAgentNames(agentNames);

        for (String n : agentNames)
        {
            listeners =
                sStatusListeners.computeIfAbsent(
                    n,
                    t -> new ConcurrentLinkedDeque<>());

            // Is this target already in the list?
            if (!listeners.contains(target))
            {
                // No. Add listener to list.
                listeners.addLast(target);

                // Report agent's current registration status to
                // listener.
                status = (sAgents.containsKey(n) ?
                          RegistrationStatus.REGISTERED :
                          RegistrationStatus.UNKNOWN);
                target.dispatch(new AgentStatusEvent(n, status));
            }
        }
    } // end of addStatusListener(List<>, EfsDispatchTarget)

    /**
     * Removes registration listener for agents named in the
     * given list.
     * @param agentNames remove listener from these named agents.
     * @param target remove this listener callback target.
     * @throws NullPointerException
     * if either {@code agentNames} or {@code target} is
     * {@code null}.
     * @throws IllegalArgumentException
     * if {@code agentNames} contains an invalid agent name.
     */
    public static void removeStatusListener(final List<String> agentNames,
                                            final EfsDispatchTarget<AgentStatusEvent> target)
    {
        Deque<EfsDispatchTarget<AgentStatusEvent>> listeners;

        Objects.requireNonNull(agentNames, NULL_AGENT_NAMES);
        Objects.requireNonNull(target, NULL_DISPATCH_TARGET);
        validateAgentNames(agentNames);

        for (String n : agentNames)
        {
            listeners = sStatusListeners.get(n);

            if (listeners != null)
            {
                listeners.remove(target);
            }
        }
    } // end of removeStatusListener(List<>, EfsDispatchTarget)

    /**
     * Returns a new dispatcher configuration builder. It is
     * <em>strongly</em> that a new builder be used for each
     * new dispatcher configuration.
     * @param name unique dispatcher name.
     * @return a new dispatcher configuration builder.
     * @throws IllegalArgumentException
     * if {@code dispatcherName} is either {@code null}, empty,
     * or a blank string.
     * @throws IllegalStateException
     * if there already is a dispatcher named
     * {@code dispatcherName}.
     */
    public static Builder builder(final String name)
    {
        if (Strings.isNullOrEmpty(name) || name.isBlank())
        {
            throw (new IllegalArgumentException(INVALID_NAME));
        }

        // Note: duplicate dispatchers with the same name is
        // checked for *when* Builder.build() is called.

        return (new Builder(name));
    } // end of builder()

    /**
     * Loads dispatcher definitions from named file and then
     * creates and starts dispatchers based on those definitions.
     * <p>
     * <strong>Note:</strong> if this method is called from
     * application code, then it must be called prior to creating
     * any agent which use the dispatchers defined in
     * {@code fileName}. If not,
     * {@link #register(IEfsAgent, String) agent registration}
     * will fail with an {@code IllegalArgumentException} due to
     * unknown dispatcher.
     * </p>
     * <p>
     * See {@link EfsDispatchersConfig} for an example
     * dispatchers configuration file in {@code typesafe} HOCON
     * format.
     * </p>
     * @param configFile file containing efs dispatcher
     * definitions.
     * @throws NullPointerException
     * if {@code configFile} is {@code null}.
     * @throws IllegalArgumentException
     * if:
     * <ul>
     *   <li>
     *     {@code configFile} is a non-existent file,
     *   </li>
     *   <li>
     *     {@code configFile} is not a regular file,
     *   </li>
     *   <li>
     *     {@code configFile} cannot be read.
     *   </li>
     * </ul>
     * @throws ConfigException
     * if {@code fileName} contains an invalid dispatcher
     * configuration.
     * @throws ThreadStartException
     * if an efs dispatcher thread fails to start.
     *
     * @see EfsDispatchersConfig
     */
    public static void loadDispatchersConfigFile(final File configFile)
    {
        Objects.requireNonNull(configFile, NULL_CONFIG_FILE);

        final String fileName = configFile.getAbsolutePath();
        final Config configSource;
        final EfsDispatchersConfig dispatchersConfig;

        if (!configFile.exists())
        {
            throw (
                new IllegalArgumentException(
                    "\"" + fileName + "\" does not exist"));
        }

        if (!configFile.isFile())
        {
            throw (
                new IllegalArgumentException(
                    "\"" + fileName + "\" not regular file"));
        }

        if (!configFile.canRead())
        {
            throw (
                new IllegalArgumentException(
                    "\"" + fileName + "\" unreadable"));
        }

        configSource = ConfigFactory.parseFile(configFile);
        dispatchersConfig =
            ConfigBeanFactory.create(
                configSource, EfsDispatchersConfig.class);

        loadDispatchers(dispatchersConfig);
    } // end of loadDispatchersConfig(String)

    /**
     * Loads dispatcher definitions from named file and then
     * creates and starts dispatchers based on those definitions.
     * <p>
     * <strong>Note:</strong> if this method is called from
     * application code, then it must be called prior to creating
     * any agent which use the dispatchers defined in
     * {@code dispatchersConfig}. If not,
     * {@link #register(IEfsAgent, String) agent registration}
     * will fail with an {@code IllegalArgumentException} due to
     * unknown dispatcher.
     * </p>
     * @param dispatchersConfig dispatcher configurations.
     * @throws ThreadStartException
     * if an efs dispatcher thread fails to start.
     */
    public static void loadDispatchers(final EfsDispatchersConfig dispatchersConfig)
    {
        for (EfsDispatcherConfig c :
                 dispatchersConfig.getDispatchers())
        {
            createDispatcher(c);
        }
    } // end of loadDispatchers(EfsDispatchersConfig)

    /**
     * Cleans up all registered agents. Needed for testing only.
     */
    @VisibleForTesting
    /* package */ static void clearAgents()
    {
        sAgents.clear();
    } // end of clearAgents()

    /**
     * Stops this dispatcher and its threads. Provided for
     * testing purposes only.
     */
    @VisibleForTesting
    /* package */ void stopDispatcher()
    {
        stopThreads();
    } // end of stopDispatcher()

    /**
     * Stops all extant dispatcher threads. Provided for testing
     * purposes only.
     */
    @VisibleForTesting
    /* package */ static void stopDispatchers()
    {
        sLogger.trace("Stopping all dispatchers.");

        // Stop monitor thread.
        if (sMonitorTimer != null)
        {
            sLogger.trace("Stopping agent monitor.");

            sMonitorTimer.cancel(false);
            sMonitorTimer = null;
        }

        for (IEfsDispatcher d : sDispatchers.values())
        {
            if (d instanceof EfsDispatcher efsDispatcher)
            {
                efsDispatcher.stopThreads();
            }
        }
    } // end of stopDispatchers()

    /**
     * Clears the dispatcher map. Needed for testing purposes
     * only.
     */
    @VisibleForTesting
    /* package */ static void clearDispatchers()
    {
        sDispatchers.clear();
    } // end of clearDispatchers()

    /**
     * Performs the actual work to start up an efs dispatcher by
     * creating underlying dispatcher threads and starting them.
     * If any of the underlying dispatcher threads fails to start
     * cleanly, then all other threads are stopped prior to
     * throwing {@link ThreadStartException}.
     * @throws ThreadStartException
     * if an efs dispatcher thread fails to start. All previously
     * started dispatcher threads are stopped prior to this
     * exception being thrown.
     */
    private void startup()
    {
        final int numThreads = mThreads.length;
        int index;
        String threadName = "(not set)";
        int startCount = 0;

        try
        {
            // Yes. Then create dispatcher threads and start them
            // running.
            // Note: if dispatcher type is special then
            // mThreads.length is zero - meaning no threads are
            // created.
            for (index = 0; index < numThreads; ++index)
            {
                threadName = generateThreadName(index);
                mThreads[index] =
                    createDispatcherThread(threadName);

                // Make sure this thread is daemon otherwise
                // it may hang application on shut down.
                mThreads[index].setDaemon(true);

                mThreads[index].start();
                ++startCount;
            }

            mState = DispatcherState.STARTED;
        }
        catch (Exception jex)
        {
            sLogger.warn(
                "Attempt to start dispatcher {} failed.",
                mDispatcherName,
                jex);

            // Stop all running threads before leaving.
            for (index = 0; index < startCount; ++index)
            {
                if (mThreads[index] != null)
                {
                    mThreads[index].shutdown();
                }
            }

            mState = DispatcherState.START_FAILED;

            throw (
                new ThreadStartException(
                    mDispatcherName,
                    threadName,
                    "dispatcher thread start failed",
                    jex));
        }
    } // end of startup()

    /**
     * Creates a single
     * {@link EfsDispatcherThreadPinned pinned dispatcher thread}
     * and registers given agent to this dispatcher.
     * @param agent efs agent pinned to this dispatcher.
     */
    @SuppressWarnings({"java:S1141"})
    private void startupPinned(final IEfsAgent agent)
    {
        final String threadName = generateThreadName(0);
        Exception startupException = null;

        try
        {
            final String agentName = agent.name();
            final EfsAgentPinned.Builder agentBuilder =
                EfsAgentPinned.builder();
            final EfsAgentPinned pinnedAgent =
                agentBuilder.agent(agent)
                            .dispatcher(this)
                            .eventQueueCapacity(mEventQueueCapacity)
                            .build();
            final CountDownLatch agentStartSignal =
                pinnedAgent.startSignal();
            final EfsDispatcherThreadPinned.Builder threadBuilder =
                EfsDispatcherThreadPinned.builder();

            // Pinned agent is automatically registered with this
            // dispatcher.
            sAgents.put(agentName, pinnedAgent);

            mThreads[0] = threadBuilder.threadName(threadName)
                                       .threadType(mThreadType)
                                       .priority(mPriority)
                                       .affinity(mAffinity)
                                       .pinnedAgent(pinnedAgent)
                                       .build();
            mThreads[0].start();

            // Wait for agent to start processing events.
            while (agentStartSignal.getCount() > 0)
            {
                try
                {
                    agentStartSignal.await();
                }
                catch (InterruptedException interrupt)
                {
                    (Thread.currentThread()).interrupt();
                }
            }

            if (mThreads[0].isRunning())
            {
                mState = DispatcherState.STARTED;

                forwardStatus(
                    agentName, RegistrationStatus.REGISTERED);
            }
            else
            {
                mState = DispatcherState.START_FAILED;
            }
        }
        catch (Exception jex)
        {
            sLogger.warn(
                "Attempt to start dispatcher {} failed.",
                mDispatcherName,
                jex);

            // Stop pinned thread if running.
            if (mThreads[0] != null)
            {
                mThreads[0].shutdown();
            }

            mState = DispatcherState.START_FAILED;
            startupException = jex;
        }

        if (mState == DispatcherState.START_FAILED)
        {
            throw (
                new ThreadStartException(
                    mDispatcherName,
                    threadName,
                    "dispatcher thread start failed",
                    startupException));
        }
    } // end of startupPinned(IEfsAgent)

    /**
     * Validates that {@code names} contains only valid agent
     * names.
     * @param names agent names list.
     * @throws IllegalArgumentException
     * if any of the agent names in {@code names} is invalid.
     */
    private static void validateAgentNames(final List<String> names)
    {
        for (String n : names)
        {
            if (Strings.isNullOrEmpty(n) || n.isBlank())
            {
                throw (
                    new IllegalArgumentException(
                        MISSING_AGENT_NAME));
            }
        }
    } // end of validateAgentNames(List<>)

    /**
     * Validates that {@code agent} has a non-{@code null},
     * non-empty, non-blank name. This method is called for
     * effect only.
     * @param agent validate agent's name.
     * @throws IllegalArgumentException
     * if {@code agent.name()} returns a {@code null}, empty, or
     * blank string.
     */
    private static void validateAgentName(final IEfsAgent agent)
    {
        final String agentName = agent.name();

        if (Strings.isNullOrEmpty(agentName) ||
            agentName.isBlank())
        {
            throw (
                new IllegalArgumentException(
                    MISSING_AGENT_NAME));
        }
    } // end of validateAgentName(IEfsAgent)

    /**
     * Validates that {@code agent} is registered with its
     * dispatcher. This method is called for effect only.
     * @param agent validate agent's registration.
     * @return {@code EfsAgent} encapsulating {@code agent}. This
     * value will <em>not</em> be {@code null} since if
     * {@code agent} is not registered, an
     * {@code IllegalStateException} is thrown.
     * @throws IllegalStateException
     * if {@code agent} is not registered with a dispatcher.
     */
    @Nonnull
    private static EfsAgentAbstract validateAgentDispatch(final IEfsAgent agent)
    {
        final String agentName = agent.name();
        final EfsAgentAbstract retval = sAgents.get(agentName);

        // Is this a registered efs agent?
        if (retval == null)
        {
            // Nope. Can't dispatch events to un-registered
            // agents.
            throw (
                new IllegalStateException(
                    "efs agent " +
                    agentName +
                    " not registered"));
        }

        return (retval);
    } // end of validateAgentDispatch(IEfsAgent)

    /**
     * Validates that {@code dispatcherName} has a
     * non-{@code null}, non-empty, unique name, and references
     * a known dispatcher.
     * @param name validate this dispatcher name.
     * @throws IllegalArgumentException
     * if {@code dispatcherName} is either {@code null},
     * empty, or blank string, or does not reference a known
     * dispatcher.
     */
    private static void validateDispatcherName(final String name)
    {
        if (Strings.isNullOrEmpty(name) || name.isBlank())
        {
            throw (new IllegalArgumentException(INVALID_NAME));
        }

        // Is this a known dispatcher?
        if (!sDispatchers.containsKey(name))
        {
            throw (
                new IllegalArgumentException(
                    "unknown dispatcher \"" +
                    name +
                    "\""));
        }
    } // end of validateDispatcherName(String)

    /**
     * Creates a {@link EfsAgent} instance encapsulating given
     * efs agent and associated with the given dispatcher.
     * Created efs agent is initially stopped and must be
     * explicitly started.
     * @param agent register this efs agent.
     * @param dispatcher associate {@code agent} with this
     * dispatcher.
     * @throws IllegalStateException
     * if this dispatcher is pinned (and so new agents cannot be
     * registered to it) or {@code agent} is already registered.
     */
    private static void doRegister(final IEfsAgent agent,
                                   final IEfsDispatcher dispatcher)
    {
        if ((dispatcher.dispatcherType()).isPinned())
        {
            throw (
                new IllegalStateException(
                   "efs dispatcher \"" +
                   dispatcher.name() +
                   "\" is pinned and does not accept new agents"));
        }

        final String agentName = agent.name();
        final EfsAgent.Builder builder = EfsAgent.builder();
        final EfsAgent newAgent =
             builder.agent(agent)
                    .dispatcher(dispatcher)
                    .maxEvents(dispatcher.maxEvents())
                    .eventQueueCapacity(
                        dispatcher.eventQueueCapacity())
                    .build();
        final EfsAgentAbstract existingAgent =
            sAgents.putIfAbsent(agentName, newAgent);

        // Is this agent currently registered?
        if (existingAgent != null)
        {
            // Yes, and that is not allowed.
            throw (
                new IllegalStateException(
                    "efs agent \"" +
                    agentName +
                    "\" currently registered"));
        }

        // Report this agent is now registered.
        forwardStatus(agentName, RegistrationStatus.REGISTERED);
    } // end of doRegister(IEfsAgent, EfsDispatcher)

    /**
     * Returns a new dispatcher thread for the given index.
     * Returned thread is <em>not</em> started.
     * @param threadName unique dispatcher thread name.
     * @return new dispatcher thread.
     */
    private EfsDispatcherThread createDispatcherThread(final String threadName)
    {

        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        builder.threadName(threadName)
               .threadType(mThreadType)
               .priority(mPriority)
               .maxEvents(mMaxEvents)
               .runQueue(mRunQueue)
               .affinity(mAffinity);

        if (mThreadType == ThreadType.SPINPARK ||
            mThreadType == ThreadType.SPINYIELD)
        {
            builder.spinLimit(mSpinLimit);
        }

        if (mThreadType == ThreadType.SPINPARK)
        {
            builder.parkTime(mParkTime);
        }

        return (builder.build());
    } // end of createDispatcherThread(String)

    /**
     * Generates dispatcher thread name based on thread type,
     * thread index, and dispatcher name.
     * @param index dispatcher thread index.
     * @return dispatcher thread name.
     */
    private String generateThreadName(final int index)
    {
        final String temperature =
            (mThreadType == ThreadType.BLOCKING ?
             COLD_THREAD :
             HOT_THREAD);

        return (String.format(THREAD_NAME_FORMAT,
                              temperature,
                              index,
                              mDispatcherName));
    } // end of generateThreadName(int)

    /**
     * Posts agent to run queue so that it may be picked up by
     * {@link EfsDispatcherThread dispatcher thread}.
     * @param agent post this agent to run queue.
     * @throws IllegalStateException
     * if dispatcher run queue is full and {@code agent} was not
     * enqueued.
     */
    private void doDispatch(final EfsAgent agent)
    {
        // Put event on agent's queue.
        // Let IllegalStateException flow back to
        // EfsAgent.postToRunQueue so that it can handle this
        // exception.
        mRunQueue.add(agent);
    } // end of doDispatch(EfsAgent)

    /**
     * Posts agent to special dispatcher run queue so that it may
     * be picked up by the non-efs dispatcher thread.
     * @param agent post this agent to run queue.
     */
    private void doSpecialDispatch(final EfsAgent agent)
    {
        // Wrap EfsAgent processEvents method in a Runnable task.
        mEventDispatcher.accept(agent::processEvents);
    } // end of doSpecialDispatch(EfsAgent)

    /**
     * Returns a snapshot of this dispatcher's current
     * performance statistics. The returned
     * {@code DispatcherStats} is <em>not</em> dynamically
     * updated. This method should be called again to get
     * changes to performance statistics.
     * @return dispatcher performance statistics snapshot.
     */
    private DispatcherStats performanceStats()
    {
        return (new DispatcherStats());
    } // end of performanceStats()

    /**
     * Stops this dispatcher's associated threads. Used for
     * test purposes only.
     */
    private void stopThreads()
    {
        if (mState == DispatcherState.STARTED)
        {
            final int numThreads = mThreads.length;
            int index;

            for (index = 0; index < numThreads; ++index)
            {
                mThreads[index].shutdown();
            }

            mState = DispatcherState.STOPPED;
        }
    } // end of stopThreads()

    /**
     * Creates and starts an efs dispatcher based on given
     * dispatcher configuration. Created dispatcher is
     * automatically stored in dispatchers map and started.
     * @param dc dispatcher definition.
     * @throws IllegalStateException
     * if {@code dc} contains a duplicate dispatcher name.
     * @throws ThreadStartException
     * if an efs dispatcher thread fails to start.
     */
    private static void createDispatcher(final EfsDispatcherConfig dc)
    {
        final ThreadType threadType = dc.getThreadType();
        final Builder builder = builder(dc.getDispatcherName());

        builder.dispatcherType(DispatcherType.EFS)
               .threadType(threadType)
               .priority(dc.getPriority())
               .numThreads(dc.getNumThreads());

        if (threadType == ThreadType.SPINPARK ||
            threadType == ThreadType.SPINYIELD)
        {
            builder.spinLimit(dc.getSpinLimit());

            if (threadType == ThreadType.SPINPARK)
            {
                builder.parkTime(dc.getParkTime());
            }
        }

        builder.threadAffinity(dc.getAffinity())
               .eventQueueCapacity(dc.getEventQueueCapacity())
               .maxEvents(dc.getMaxEvents())
               .runQueueCapacity(dc.getRunQueueCapacity())
               .build();
    } // end of createDispatcher(EfsDispatcherConfig)

    /**
     * Creates a new {@code ScheduledExecutorService} daemon
     * thread named {@link #MONITOR_THREAD_NAME}.
     * @param task scheduled executor task.
     * @return scheduled executor thread.
     */
    private static Thread createMonitorThread(final Runnable task)
    {
        final Thread retval =
            new Thread(task, MONITOR_THREAD_NAME);

        retval.setDaemon(true);

        sLogger.trace("Created {} thread.", MONITOR_THREAD_NAME);

        return (retval);
    } // end of createMonitorThread(Runnable)

    /**
     * This method is executed when {@link #sMonitorTimer}
     * expires. Iterates on {@link #sAgents} looking for agents
     * ready to run (event queue is not empty) but is not on its
     * run queue. This occurs when attempt to place agent on run
     * queue failed due to queue being full.
     */
    private static void checkForReadyAgents()
    {
        final List<EfsAgentAbstract> agents =
            ImmutableList.copyOf(sAgents.values());

        sLogger.trace("Checking for ready agents unable to run.");

        // Iterate over a copy of the agent list in case it
        // changes during this check.
        agents.stream()
               // Is the agent ready to run but not on run queue?
              .filter(a -> (a.getAndClearRunQueueWaitFlag()))
              // Yes. Place this agent on its run queue.
              // Note: only an EfsAgent returns true so it is OK
              // to downcast here.
              .forEachOrdered(
                  a -> ((EfsAgent) a).postToRunQueue());
    } // end of checkForReadyAgents()

    /**
     * Forwards update to named agent's registration status to
     * all agent's status listeners. If a listener is unable to
     * accept the event, it is removed from the listener list.
     * @param agentName status update applies to this agent.
     * @param status agent's new status.
     */
    private static void forwardStatus(final String agentName,
                                      final RegistrationStatus status)
    {
        final Deque<EfsDispatchTarget<AgentStatusEvent>> listeners =
            sStatusListeners.get(agentName);

        // Are there any listeners for this agent?
        if (listeners != null && !listeners.isEmpty())
        {
            final AgentStatusEvent event =
                new AgentStatusEvent(agentName, status);
            final Iterator<EfsDispatchTarget<AgentStatusEvent>> lIt =
                listeners.iterator();
            EfsDispatchTarget<AgentStatusEvent> listener;

            while (lIt.hasNext())
            {
                listener = lIt.next();

                try
                {
                    listener.dispatch(event);
                }
                catch (IllegalStateException statex)
                {
                    sLogger.warn(
                        "{} event dispatch failure; removing status listener.",
                        (listener.agent()).name(),
                        statex);

                    lIt.remove();
                }
            }
        }
        // Else noo listeners.
    } // end of fowardStatus(String, RegistrationStatus)

//---------------------------------------------------------------
// Inner classes.
//

    /**
     * Builder for constructing {@link EfsDispatcher} instance.
     * <table class="builder-properties">
     *   <caption>EfsDispatcher Properties</caption>
     *   <tr>
     *     <th>Name</th>
     *     <th>Type</th>
     *     <th>Required?</th>
     *     <th>Default Value</th>
     *     <th>Description</th>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">dispatcher name</td>
     *     <td>{@code String}</td>
     *     <td>Yes</td>
     *     <td>NA</td>
     *     <td>
     *       Unique dispatcher name within JVM. May not be
     *       {@code null} or an empty string.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">dispatcher type</td>
     *     <td>{@link DispatcherType DispatcherType}</td>
     *     <td>Yes</td>
     *     <td>NA</td>
     *     <td>
     *       Specifies whether this is an efs dispatcher or a
     *       special dispatcher (such as Swing or JavaFX GUI
     *       thread).
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">thread type</td>
     *     <td>{@link ThreadType ThreadType}</td>
     *     <td>No</td>
     *     <td>
     *       {@link #DEFAULT_THREAD_TYPE DEFAULT_THREAD_TYPE}
     *     </td>
     *     <td>
     *       Specifies whether this thread is blocking, spinning,
     *       spin+park, or spin+yield.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">
     *       dispatcher thread count
     *     </td>
     *     <td>{@code int}</td>
     *     <td>Yes</td>
     *     <td>NA</td>
     *     <td>
     *       Dispatcher's subordinate thread count. Ignored if
     *       dispatcher type is
     *       {@link DispatcherType#SPECIAL special}.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">thread priority</td>
     *     <td>{@code int}</td>
     *     <td>No</td>
     *     <td>{@link #DEFAULT_PRIORITY DEFAULT_PRIORITY}</td>
     *     <td>
     *       Each dispatcher subordinate thread is set to this
     *       priority. Values must be
     *       {@link Thread#MIN_PRIORITY} &le; priority &le;
     *       {@link Thread#MAX_PRIORITY}.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">spin limit</td>
     *     <td>{@code long}</td>
     *     <td>
     *       No
     *     </td>
     *     <td>{@link #DEFAULT_SPIN_LIMIT DEFAULT_SPIN_LIMIT}</td>
     *     <td>
     *       Each dispatcher thread spins this many times
     *       attempting to acquire next runnable agent before
     *       parking or yield. Property only used if thread type
     *       is spin+park or spin+yield.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">park time</td>
     *     <td>{@code Duration}</td>
     *     <td>No</td>
     *     <td>{@link #DEFAULT_PARK_TIME DEFAULT_PARK_TIME}</td>
     *     <td>
     *       Each dispatcher thread parks this amount of time
     *       before spinning on agent queue again. Property only
     *       used if thread type is spin+park.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">affinity</td>
     *     <td>{@link ThreadAffinityConfig}</td>
     *     <td>No</td>
     *     <td>{@code null}</td>
     *     <td>
     *       Thread affinity for dispatcher subordinate threads.
     *       Ignored if dispatcher type is special.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">event queue capacity</td>
     *     <td>{@code int}</td>
     *     <td>No</td>
     *     <td>{@link #DEFAULT_EVENT_QUEUE_CAPACITY}</td>
     *     <td>
     *       Agent maximum event queue size assigned to agents
     *       registered with this dispatcher.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">agent queue capacity</td>
     *     <td>{@code int}</td>
     *     <td>Yes</td>
     *     <td>Na</td>
     *     <td>
     *       Maximum number of runnable agents which may be
     *       posted to dispatcher run queue.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">
     *         maximum events per agent callout
     *     </td>
     *     <td>{@code int}</td>
     *     <td>Yes</td>
     *     <td>NA</td>
     *     <td>
     *       An agent may process up to this many events in a
     *       single run. This is to prevent one agent from
     *       dominating its dispatcher, prevents other agents
     *       from processing events.
     *     </td>
     *   </tr>
     *   <tr>
     *     <td style="font-weight:bold;">dispatcher lambda</td>
     *     <td>{@code Consumer<Runnable>}</td>
     *     <td>Yes if dispatcher type is special</td>
     *     <td>NA</td>
     *     <td>
     *       Method used to post a {@code Runnable} task to
     *       special dispatcher thread.
     *     </td>
     *   </tr>
     * </table>
     * <h2>Example Building EfsDispatcher</h2>
     * <pre><code>import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.EfsDispatcher.DispatcherType;
import org.efs.dispatcher.config.ThreadType;

    // EfsDispatcher.Builder automatically stores dispatcher
    // instance in dispatcher map using its unique name as key
    // and starts dispatcher.
    // Therefore there is no reason to place built EfsDispatcher
    // in a local variable since that dispatcher instance can be
    // readily accessed by its name via
    // EfsDispatcher.getDispatcher(name).
    (EfsDispatcher.builder()).dispatcherName("FastAlgoDispatcher")
                             .dispatcherType(DispatcherType.EFS)
                             .threadType(ThreadType.SPINNING)
                             .numThreads(1)
                             .priority(Thread.MAX_PRIORITY)
                             // See {@link ThreadAffinityConfig}.
                             .threadAffinity(sFastAlgoAffinity)
                             .eventQueueCapacity(128)
                             .runQueueCapacity(64)
                             .maxEvents(16)
                             .build();
    (EfsDispatcher.builder()).dispatcherName("SlowAlgoDispatcher")
                             .dispatcherType(DispatcherType.EFS)
                             .threadType(ThreadType.SPINPARK)
                             .numThreads(1)
                             .priority(Thread.MAX_PRIORITY - 1)
                             // Spin 1,000,000 times then park for 1 microsecond.
                             .spinLimit(1_000_000L)
                             .parkTime(Duration.ofNanos(1_000L)
                             // See {@link ThreadAffinityConfig}.
                             .threadAffinity(sSlotAlgoffinity)
                             .eventQueueCapacity(128)
                             .runQueueCapacity(64)
                             .maxEvents(16)
                             .build();
    (EfsDispatcher.builder()).dispatcherName("DefaultDispatcher")
                             .dispatcherType(DispatcherType.EFS)
                             .threadType(ThreadType.BLOCKING)
                             .numThreads(8)
                             .priority(Thread.MIN_PRIORITY)
                             .eventQueueCapacity(128)
                             .runQueueCapacity(128)
                             .maxEvents(8)
                             .build();</code></pre>
     * <p>
     * When an efs (non-special) dispatcher is built, prior to
     * returning all dispatcher thread(s) are started. If any one
     * of these threads fails to start cleanly, then all other
     * threads are stopped prior to throwing
     * {@link ThreadStartException}.
     * </p>
     */
    public static final class Builder
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        private final String mDispatcherName;
        private DispatcherType mDispatcherType;
        private ThreadType mThreadType;
        private int mNumThreads;
        private int mPriority;
        private long mSpinLimit;
        private Duration mParkTime;
        @Nullable private ThreadAffinityConfig mAffinity;
        private int mEventQueueCapacity;
        private int mRunQueueCapacity;
        private int mMaxEvents;
        @Nullable private Queue<EfsAgent> mRunQueue;
        private Consumer<Runnable> mSpecialDispatcher;

        /**
         * Agent pinned to a single, busy spin dispatcher thread.
         */
        @Nullable private IEfsAgent mPinnedAgent;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates dispatcher builder with default settings.
         */
        private Builder(final String dispatcherName)
        {
            mDispatcherName = dispatcherName;

            mNumThreads = -1;
            mThreadType = DEFAULT_THREAD_TYPE;
            mPriority = DEFAULT_PRIORITY;
            mEventQueueCapacity = DEFAULT_EVENT_QUEUE_CAPACITY;
            mParkTime = DEFAULT_PARK_TIME;
            mSpinLimit = DEFAULT_SPIN_LIMIT;
            mMaxEvents = 0;
        } // end of Builder(String)

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Set Methods.
        //

        /**
         * Sets dispatcher type.
         * @param type dispatcher type.
         * @return {@code this} dispatcher builder.
         * @throws NullPointerException
         * if {@code type} is {@code null}.
         */
        public Builder dispatcherType(final DispatcherType type)
        {
            mDispatcherType =
                Objects.requireNonNull(type, NULL_TYPE);

            if (type == DispatcherType.EFS_PINNED)
            {
                mThreadType = ThreadType.SPINNING;
                mNumThreads = 1;
                mPriority = Thread.MAX_PRIORITY;
            }

            return (this);
        } // end of dispatcherType(DispatcherType)

        /**
         * Sets dispatcher thread type.
         * @param type thread type.
         * @return {@code this} dispatcher builder.
         * @throws NullPointerException
         * if {@code type} is {@code null}.
         */
        public Builder threadType(final ThreadType type)
        {
            mThreadType =
                Objects.requireNonNull(type, NULL_TYPE);

            return (this);
        } // end of threadType(ThreadType)

        /**
         * Sets dispatcher thread count.
         * @param numThreads number of threads in dispatcher.
         * @return {@code this} dispatcher builder.
         * @throws IllegalArgumentException
         * if {@code numThreads} is &le; zero.
         */
        public Builder numThreads(final int numThreads)
        {
            if (numThreads <= 0)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_NUM_THREADS));
            }

            mNumThreads = numThreads;

            return (this);
        } // end of numThreads(int)

        /**
         * Sets the thread priority. Must be
         * &ge; {@link Thread#MIN_PRIORITY} and &le;
         * {@link Thread#MAX_PRIORITY}. If not set, then defaults
         * to {@link Thread#NORM_PRIORITY}.
         * @param priority assigned thread priority for scheduled
         * executor thread.
         * @return {@code this} dispatcher builder.
         * @throws IllegalArgumentException
         * if {@code priority} &lt; {@code Threads.MIN_PRIORITY}
         * or &gt; {@code Thread.MAX_PRIORITY}.
         */
        public Builder priority(final int priority)
        {
            if (priority < Thread.MIN_PRIORITY ||
                priority > Thread.MAX_PRIORITY)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_PRIORITY));
            }

            mPriority = priority;

            return (this);
        } // end of priority(int)

        /**
         * Sets {@link ThreadType#SPINPARK} or
         * {@link ThreadType#SPINYIELD} spin limit. This setting
         * is ignored for any other dispatcher thread type.
         * @param limit spin limit.
         * @return {@code this} dispatcher builder.
         * @throws IllegalArgumentException
         * if {@code limit} &le; zero.
         */
        public Builder spinLimit(final long limit)
        {
            if (limit <= 0L)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_SPIN_LIMIT));
            }

            mSpinLimit = limit;

            return (this);
        } // end of spinLimit(long)

        /**
         * Sets {@link ThreadType#SPINPARK spin+park} park time
         * limit. This setting is ignored for any other
         * dispatcher thread type.
         * @param time park time limit.
         * @return {@code this} dispatcher builder.
         * @throws NullPointerException
         * if {@code time} is {@code null}.
         * @throws IllegalArgumentException
         * if {@code time} is &le; zero.
         */
        public Builder parkTime(final Duration time)
        {
            Objects.requireNonNull(time, NULL_TIME);

            if (time.compareTo(Duration.ZERO) <= 0)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_TIME));
            }

            mParkTime = time;

            return (this);
        } // end of parkTime(Duration)

        /**
         * Sets optional thread affinity to the given
         * configuration list. Thread affinity should be
         * considered when using spinning thread types.
         * @param affinity thread affinity configuration.
         * @return {@code this} thread builder.
         */
        public Builder threadAffinity(@Nullable final ThreadAffinityConfig affinity)
        {
            mAffinity = affinity;

            return (this);
        } // end of threadAffinity(ThreadAffinityConfig)

        /**
         * Sets efs agent event queue capacity. This capacity
         * is applied to each efs agent
         * <em>associated with this dispatcher</em>.
         * <p>
         * {@code capacity} should be a 2 power value. If not,
         * event queue capacity is set to the next 2 power value
         * &gt; given capacity.
         * </p>
         * @param capacity event queue maximum capacity.
         * @return {@code this Builder} instance.
         * @throws IllegalArgumentException
         * if {@code capacity} is &lt;
         * {@link #MIN_QUEUE_SIZE} or next highest 2 power
         * exceeds 2^31.
         */
        public Builder eventQueueCapacity(final int capacity)
        {
            if (capacity < MIN_QUEUE_SIZE)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_EVENT_QUEUE_CAPACITY));
            }

            mEventQueueCapacity =
                Pow2.roundToPowerOfTwo(capacity);

            return (this);
        } // end of eventQueueCapacity(int)

        /**
         * Sets efs dispatcher agent queue capacity. This value
         * should be &ge; number of agents assigned to this
         * dispatcher. If &lt; assigned agent count, then there
         * is a possibility that a runnable agent (one with
         * events to process) will fail to be dispatched due to
         * run queue overflow. But this may be an acceptable risk
         * if agents are seldom runnable and run queue capacity
         * is configured for "busy second" performance and a
         * low "grade of service" (1% failure).
         * <p>
         * The capacity should be a 2 power value. If not, agent
         * queue capacity is set to the next 2 power value &gt;
         * given capacity.
         * </p>
         * @param capacity run queue maximum capacity.
         * @return {@code this} dispatcher builder.
         * @throws IllegalArgumentException
         * if {@code capacity} is &le; zero or next highest 2
         * power exceeds 2^31.
         */
        public Builder runQueueCapacity(final int capacity)
        {
            if (capacity <= 0)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_RUN_QUEUE_CAPACITY));
            }

            mRunQueueCapacity =
                Pow2.roundToPowerOfTwo(capacity);

            return (this);
        } // end of runQueueCapacity(int)

        /**
         * Sets maximum number of events agent is allowed to
         * process per call out.
         * @param maxEvents maximum events per call out..
         * @return {@code this} dispatcher builder.
         * @throws IllegalArgumentException
         * if {@code maxEvents} is &le; zero.
         */
        public Builder maxEvents(final int maxEvents)
        {
            if (maxEvents <= 0)
            {
                throw (
                    new IllegalArgumentException(
                        INVALID_MAX_EVENTS));
            }

            mMaxEvents = maxEvents;

            return (this);
        } // end of maxEvents(int)

        /**
         * Sets dispatcher method used to post efs agent to
         * dispatcher run queue
         * <em>for a
         * {@link DispatcherType#SPECIAL special dispatcher}
         * only</em>.
         * This value is ignored for
         * {@link DispatcherType#EFS efs dispatcher}.
         * @param dispatcher dispatcher method.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code dispatcher} is {@code null}.
         */
        public Builder dispatcher(final Consumer<Runnable> dispatcher)
        {
            mSpecialDispatcher =
                Objects.requireNonNull(
                    dispatcher, NULL_DISPATCHER);

            return (this);
        } // end of dispatcher(Consumer<>)

        /**
         * Sets solo agent for a pinned dispatcher. Attempt to
         * set an agent for an unpinned dispatcher results in a
         * build failure.
         * @param agent agent pinned to this dispatcher.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code agent} is {@code null}.
         */
        public Builder pinnedAgent(final IEfsAgent agent)
        {
            mPinnedAgent =
                Objects.requireNonNull(agent, NULL_AGENT);

            return (this);
        } // end of pinnedAgent(IEfsAgent)


        /**
         * Configures efs dispatcher as per given configuration.
         * Note that this configuration only supports
         * {@link DispatcherType#EFS efs dispatcher type} and
         * <em>not</em> {@link DispatcherType#EFS_PINNED}.
         * @param config efs dispatcher configuration.
         * @return {@code this Builder} instance.
         * @throws ClassNotFoundException
         * if {@code config.getClasses()} contains a class name
         * which cannot be converted into a Java class instance.
         */
        public Builder set(final EfsDispatcherConfig config)
            throws ClassNotFoundException
        {
            mDispatcherType = DispatcherType.EFS;
            threadType(config.getThreadType());
            numThreads(config.getNumThreads());
            priority(config.getPriority());

            if (mThreadType == ThreadType.SPINPARK ||
                mThreadType == ThreadType.SPINYIELD)
            {
                spinLimit(config.getSpinLimit());
            }

            if (mThreadType == ThreadType.SPINPARK)
            {
                parkTime(config.getParkTime());
            }

            if (config.getAffinity() != null)
            {
                threadAffinity(config.getAffinity());
            }

            eventQueueCapacity(config.getEventQueueCapacity());
            runQueueCapacity(config.getRunQueueCapacity());
            maxEvents(config.getMaxEvents());

            return (this);
        } // end of set(EfsDispatcherConfig)

        //
        // end of Set Methods.
        //-------------------------------------------------------

        /**
         * Returns a new {@code IEfsDispatcher} instance based on
         * this builder's settings. Has side effect of storing
         * returned dispatcher in dispatcher map and starting
         * this dispatcher running prior to return.
         * <p>
         * If any one of the dispatcher threads fails to
         * successfully start, all other threads are stopped
         * prior to throwing {@link ThreadStartException}.
         * </p>
         * @return new dispatcher created from this builder's
         * settings.
         * @throws ValidationException
         * if {@code this Builder} instance contains one or more
         * invalid settings.
         * @throws IllegalStateException
         * if a dispatcher with configured name already exists.
         * @throws ThreadStartException
         * if an underlying dispatcher thread fails to start.
         * All previously started dispatcher threads are stopped
         * prior to this exception being thrown.
         */
        public IEfsDispatcher build()
        {
            final IEfsDispatcher existingDispatcher;
            final EfsDispatcher retval;

            // Validate this builder's settings.
            validate();

            // Is this an un-pinned efs dispatcher?
            if (mDispatcherType == DispatcherType.EFS)
            {
                // Yes, create run queue based on thread type.
                // Set queue capacity to configured maximum.
                mRunQueue = createRunQueue();
            }

            // Limit building to one at a time.
            retval = new EfsDispatcher(this);
            existingDispatcher =
                sDispatchers.putIfAbsent(mDispatcherName, retval);

            // Does a dispatcher with the same name already
            // exist?
            if (existingDispatcher != null)
            {
                // Yes, and that is not allowed.
                throw (
                    new IllegalStateException(
                        "dispatcher " +
                        mDispatcherName +
                        " already exists"));
            }

            // Now start the dispatcher running - if it is
            // *not* a special dispatcher. Special
            // dispatchers are expected to be already
            // running.
            if (mDispatcherType == DispatcherType.EFS)
            {
                retval.startup();
            }
            else if (mDispatcherType == DispatcherType.EFS_PINNED)
            {
                retval.startupPinned(mPinnedAgent);
            }

            return (retval);
        } // end of build()

        /**
         * Validates the {@code EfsDispatcher} builder settings.
         * This validation is "fail slow" meaning that a single
         * validation call will determine all configuration
         * errors.
         * @throws ValidationException
         * if {@this Builder} instance contains one or more
         * invalid settings.
         */
        @SuppressWarnings ({"java:S1067", "java:S3776"})
        private void validate()
        {
            final Validator problems = new Validator();

            problems.requireTrue((mDispatcherType ==
                                      DispatcherType.SPECIAL ||
                                  mNumThreads > 0),
                                 NUM_THREADS_KEY,
                                 Validator.NOT_SET)
                    .requireTrue((mDispatcherType ==
                                      DispatcherType.SPECIAL ||
                                  mThreadType != null),
                                 THREAD_TYPE_KEY,
                                 Validator.NOT_SET)
                    .requireTrue((mDispatcherType ==
                                      DispatcherType.EFS_PINNED ||
                                  mMaxEvents > 0),
                                 MAX_EVENTS_KEY,
                                 Validator.NOT_SET)
                    .requireTrue((mDispatcherType ==
                                      DispatcherType.SPECIAL ||
                                  mEventQueueCapacity >=
                                      MIN_QUEUE_SIZE),
                                 EVENT_QUEUE_CAPACITY_KEY,
                                 Validator.NOT_SET)
                    .requireTrue((mDispatcherType !=
                                      DispatcherType.EFS ||
                                  mRunQueueCapacity > 0),
                                 RUN_QUEUE_CAPACITY_KEY,
                                 Validator.NOT_SET)
                    .requireTrue(
                        ((mThreadType != ThreadType.SPINPARK &&
                          mThreadType != ThreadType.SPINYIELD) ||
                         mSpinLimit > 0L),
                         SPIN_LIMIT_KEY,
                         "not set for spin+park or spin+yield thread type")
                    .requireTrue(
                        (mThreadType != ThreadType.SPINPARK ||
                         (mParkTime != null &&
                          mParkTime.isPositive())),
                        PARK_TIME_KEY,
                        "not set for spin+park thread type")
                    .requireNotNull(mDispatcherType,
                                    DISPATCHER_TYPE_KEY)
                    // Make sure that is dispatcher is set for
                    // a special dispatcher type.
                    .requireTrue(mDispatcherType != null &&
                                 (mDispatcherType !=
                                      DispatcherType.SPECIAL ||
                                  mSpecialDispatcher != null),
                                 DISPATCHER_TYPE_KEY,
                                 "dispatcher type is null or, " +
                                 "if SPECIAL, dispatcher lambda must be provided")
                    // EFS_PINNED dispatcher type validation.
                    // Pinned dispatcher's thread type must be
                    // spinning.
                    .requireTrue(
                        (mDispatcherType != DispatcherType.EFS_PINNED ||
                         mThreadType == ThreadType.SPINNING),
                        THREAD_TYPE_KEY,
                        "pinned efs dispatcher must use spinning thread type")
                    // Pinned dispatcher has only one thread.
                    .requireTrue(
                        (mDispatcherType != DispatcherType.EFS_PINNED ||
                         mNumThreads == 1),
                        NUM_THREADS_KEY,
                        "pinned efs dispatcher uses only one thread")
                    // Pinned dispatcher requires thread
                    // affinity.
                    .requireTrue(
                        (mDispatcherType != DispatcherType.EFS_PINNED ||
                         mAffinity != null),
                        AFFINITY_KEY,
                        "pinned efs dispatcher requires a threads affinity")
                    // Pinned dispatcher requires an agent;
                    // other dispatcher types require no agent.
                    .requireTrue(
                        ((mDispatcherType != DispatcherType.EFS_PINNED &&
                          mPinnedAgent == null) ||
                         (mDispatcherType == DispatcherType.EFS_PINNED &&
                          mPinnedAgent != null)),
                        PINNED_AGENT_KEY,
                        "pinned efs dispatcher agent is either null or  " +
                            "may not be set for other dispatcher types")
                    .requireTrue(
                        (mDispatcherType != DispatcherType.EFS_PINNED ||
                         (mPinnedAgent != null &&
                          !EfsDispatcher.isRegistered(mPinnedAgent))),
                        PINNED_AGENT_KEY,
                        "pinned efs dispather agent is already registered")
                    .throwException(EfsDispatcher.class);
        } // end of validate()

        /**
         * Returns a new agent run queue based on configured
         * thread type and number of dispatcher threads.
         * @return new agent run queue.
         */
        private Queue<EfsAgent> createRunQueue()
        {
            final Queue<EfsAgent> retval;

            // Is this a blocking dispatcher?
            if (mThreadType == ThreadType.BLOCKING)
            {
                // Yes, blocking.
                retval =
                    new LinkedBlockingQueue<>(mRunQueueCapacity);

            }
            // No, not blocking.
            // How many threads does this dispatcher have?
            else if (mNumThreads == 1)
            {
                // Only one, Then use a multi-producer,
                // single consumer queue.
                retval =
                    new MpscAtomicArrayQueue<>(
                        mRunQueueCapacity);
            }
            // Multiple threads. Use a multi-producer,
            // multi-consumer queue.
            else
            {
                retval =
                     new MpmcAtomicArrayQueue<>(
                         mRunQueueCapacity);
            }

            return (retval);
        } // end of createRunQueue()
    } // end of class Builder

    /**
     * Contains {@link DispatcherThreadStats} for each dispatcher
     * thread.
     * <p>
     * <em>Note:</em> instances are not "live" meaning this is
     * a snapshot of dispatcher's current performance statistics
     * and is not updated. A new instance must be acquired to
     * get the latest statistics.
     * </p>
     * <p>
     * <em>Note:</em> when using a
     * {@link DispatcherType#EFS_PINNED pinned dispatcher},
     * dispatcher stats will most likely be empty because a
     * pinned dispatcher has only one thread and one registered
     * agent where the dispatcher's thread spends all its time
     * {@link EfsAgentPinned#processEvents() processing agent events}.
     * Therefore there are no dispatcher, thread, or agent stats
     * to collect.
     * </p>
     */
    public final class DispatcherStats
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Performance statistics for each subordinate dispatcher
         * threads.
         */
        private final DispatcherThreadStats[] mThreadStats;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private DispatcherStats()
        {
            final int numThreads = mThreads.length;
            int numStats = 0;
            int ti;
            int si;

            // Count up number of non-null threads.
            for (ti = 0; ti < numThreads; ++ti)
            {
                if (mThreads[ti] != null)
                {
                    ++numStats;
                }
            }

            mThreadStats = new DispatcherThreadStats[numStats];

            for (ti = 0, si = 0; ti < numThreads; ++ti)
            {
                if (mThreads[ti] != null)
                {
                    mThreadStats[si] =
                        mThreads[ti].performanceStats();
                    ++si;
                }
            }
        } // end of DispatcherStats()

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Object Method Overrides.
        //

        /**
         * Returns dispatcher stats snapshot as text. Please note
         * this method is computational and memory expensive. Be
         * careful that this method is called at a time when
         * this cost is affordable.
         * @return dispatcher status snapshot as text.
         */
        @Override
        public String toString()
        {
            final StringBuilder retval = new StringBuilder();

            return (retval.append("[dispatcher=")
                          .append(mDispatcherName)
                          .append(", thread type=")
                          .append(mThreadType)
                          .append(", thread count=")
                          .append(mThreadStats.length)
                          .append(", max events=")
                          .append(mMaxEvents)
                          .append(", agent run count=")
                          .append(totalAgentRunCount())
                          .append(",\n")
                          .append(agentReadyTimeStats())
                          .append('\n')
                          .append(agentRunTimeStats())
                          .append('\n')
                          .append(agentEventStats())
                          .append(']')
                          .toString());
        } // end of toString()

        //
        // end of Object Method Overrides.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns dispatcher name.
         * @return dispatcher name.
         */
        public String dispatcherName()
        {
            return (mDispatcherName);
        } // end of dispatcherName()

        /**
         * Returns maximum events per agent call out.
         * @return maximum events.
         */
        public int maxEvents()
        {
            return (mMaxEvents);
        } // end of maxEvents()

        /**
         * Returns underlying dispatcher thread type.
         * @return dispatcher thread type.
         */
        public ThreadType threadType()
        {
            return (mThreadType);
        } // end of threadType()

        /**
         * Returns a copy of the dispatcher thread stats array.
         * The returned {@code DispatchThreadStats} are alive
         * which means the performance statistics are dynamically
         * updated by the owning {@link EfsDispatcherThread}
         * instance.
         * @return array of dispatcher threads performance
         * statistics.
         */
        public DispatcherThreadStats[] dispatcherThreadStats()
        {
            return (
                Arrays.copyOf(
                    mThreadStats, mThreadStats.length));
        } // end of dispatcherThreadStats()

        /**
         * Returns total agent run count across all dispatcher
         * threads.
         * @return total agent run count.
         */
        public int totalAgentRunCount()
        {
            final int numThreads = mThreadStats.length;
            int ti;
            int retval = 0;

            for (ti = 0; ti < numThreads; ++ti)
            {
                retval += mThreadStats[ti].agentRunCount();
            }

            return (retval);
        } // end of totalAgentRunCount()

        /**
         * Returns aggregated dispatcher thread statistics for
         * agent ready time (time spent on dispatcher ready
         * queue).
         * <p>
         * This is a snapshot view of these statistics and is
         * <em>not</em> updated after method returns. Therefore
         * getting the latest results requires calling this
         * method repeatedly. Care must be taken how frequently
         * this method is called since it is not time and space
         * optimized.
         * </p>
         * <p>
         * Be aware that this method merges all agent run-time
         * stats requiring array proportional to total data.
         * Take this into account when calling this method.
         * </p>
         * @return aggregated agent ready time statistics.
         *
         * @see #agentRunTimeStats()
         * @see #agentEventStats()
         */
        public EfsDispatcher.AgentStats agentReadyTimeStats()
        {
            return (
                mergeAgentStats(s -> s.agentReadyTimeStats()));
        } // end of agentReadyTimeStats()

        /**
         * Returns aggregated dispatcher thread statistics for
         * agent run time (time spent processing events).
         * <p>
         * This is a snapshot view of these statistics and is
         * <em>not</em> updated after method returns. Therefore
         * getting the latest results requires calling this
         * method repeatedly. Care must be taken how frequently
         * this method is called since it is not time and space
         * optimized.
         * </p>
         * <p>
         * Be aware that this method merges all agent run-time
         * stats requiring array proportional to total data.
         * Take this into account when calling this method.
         * </p>
         * @return aggregated agent run time statistics.
         *
         * @see #agentReadyTimeStats()
         * @see #agentEventStats()
         */
        public EfsDispatcher.AgentStats agentRunTimeStats()
        {
            return (mergeAgentStats(s -> s.agentRunTimeStats()));
        } // end of agentRunTimeStats()

        /**
         * Returns aggregated dispatcher thread statistics for
         * agent event count (number of events processed per
         * run).
         * <p>
         * This is a snapshot view of these statistics and is
         * <em>not</em> updated after method returns. Therefore
         * getting the latest results requires calling this
         * method repeatedly. Care must be taken how frequently
         * this method is called since it is not time and space
         * optimized.
         * </p>
         * <p>
         * Be aware that this method merges all agent run-time
         * stats requiring array proportional to total data.
         * Take this into account when calling this method.
         * </p>
         * @return aggregated agent run time statistics.
         *
         * @see #agentReadyTimeStats()
         * @see #agentRunTimeStats()
         */
        public EfsDispatcher.AgentStats agentEventStats()
        {
            return (mergeAgentStats(s -> s.agentEventStats()));
        } // end of agentEventStats()

        //
        // end of Get Methods.
        //-------------------------------------------------------

        /**
         * Returns aggregated dispatcher thread performance stats
         * into a single result. Total number of stats is equal
         * to summation of all dispatcher thread stats.
         * @param f function used to extract appropriate agent
         * stats from dispatcher thread stats.
         * @return agent run stats.
         */
        private EfsDispatcher.AgentStats mergeAgentStats(final Function<DispatcherThreadStats, EfsDispatcherThread.AgentStats> f)
        {
            final List<EfsDispatcherThread.AgentStats> stats =
                collectAgentStats(f);
            String statsName = "(no stats)";
            String unit = "";
            int agentRunCount = 0;
            long[] data = new long[0];

            if (!stats.isEmpty())
            {
                final int numStats = statsCount(stats);
                int index = 0;
                long[] agentStats;
                final EfsDispatcherThread.AgentStats firstStats =
                    stats.getFirst();

                // Take the statistics name and unit from the
                // first item.
                statsName = firstStats.statsName();
                unit = firstStats.unit();

                // Create a new array big enough to contain all
                // agent stats.
                data = new long[numStats];

                // Copy each agent stats to array.
                for (EfsDispatcherThread.AgentStats as : stats)
                {
                    agentStats = as.stats();

                    System.arraycopy(agentStats, 0,
                                     data, index,
                                     agentStats.length);
                    index += agentStats.length;

                    agentRunCount += as.agentRunCount();
                }

                // Finish up by sorting all agent stats in one
                // go.
                Arrays.sort(data);
            }

            return (new EfsDispatcher.AgentStats(statsName,
                                                 unit,
                                                 agentRunCount,
                                                 data));
        } // end of mergeAgentStats(Function)

        /**
         * Returns list of dispatcher thread agent performance
         * stats of the appropriate type.
         * @param f extracts appropriate agent stats from
         * dispatcher thread stats.
         * @return agent performance stats.
         */
        private List<EfsDispatcherThread.AgentStats> collectAgentStats(final Function<DispatcherThreadStats, EfsDispatcherThread.AgentStats> f)
        {
            final int numThreads = mThreadStats.length;
            int ti;
            final ImmutableList.Builder<EfsDispatcherThread.AgentStats> builder =
                ImmutableList.builder();

            for (ti = 0; ti < numThreads; ++ti)
            {
                builder.add(f.apply(mThreadStats[ti]));
            }

            return (builder.build());
        } // end of collectAgentStats(Supplier<>)

        /**
         * Returns sum of all listed agent stats lengths.
         * @param stats sum up each agent stats length.
         * @return total number of agent stats.
         */
        private int statsCount(final List<EfsDispatcherThread.AgentStats> stats)
        {
            int sum = 0;

            return (stats.stream()
                         .map(as -> (as.stats()).length)
                         .reduce(sum, Integer::sum));
        } // end of statsCount(List<>)
    } // end of class DispatcherStats

    /**
     * Immutable class containing aggregated
     * {@link EfsDispatcherThread.AgentStats} providing a
     * snapshot of efs dispatcher's performance. This class is
     * not updated which means that a new instance must be
     * retrieved to see the latest aggregated performance
     * statistics.
     */
    public final class AgentStats
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Unique name identifying these statistics.
         */
        private final String mStatsName;

        /**
         * Agent statistics are in these units.
         */
        private final String mUnit;

        /**
         * Number of agent stats inserted into {@link #mStats}.
         */
        private volatile int mCount;

        /**
         * Raw stats used to calculate the moving average.
         */
        private final long[] mStats;

        /**
         * Agent stats average.
         */
        private final long mAverage;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private AgentStats(final String statsName,
                           final String unit,
                           final int agentRunCount,
                           final long[] stats)
        {
            mStatsName = statsName;
            mUnit = unit;
            mCount = agentRunCount;
            mStats = stats;
            mAverage = (long) Arrays.stream(stats)
                                    .average()
                                    .orElse(0d);
        } // end of AgentStats(String, String, int, long[])

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Object Method Overrides.
        //

        @Override
        public String toString()
        {
            final String retval;

            try (final Formatter output = new Formatter())
            {
                output.format("%s %s stats:%n",
                              mDispatcherName,
                              mStatsName);

                if (mCount == 0)
                {
                    output.format(
                        "  No agent statistics available.%n");
                }
                else
                {
                    final int p50 = calculateIndex(0.5d);
                    final int p95 = calculateIndex(0.95d);
                    final int p99 = calculateIndex(0.99d);
                    final int p999 = calculateIndex(0.999d);
                    final int p9999 = calculateIndex(0.9999d);

                    output.format("    min: %,d %s%n",
                                  mStats[0],
                                  mUnit)
                         .format("    med: %,d %s%n",
                                  mStats[p50],
                                  mUnit)
                         .format("    avg: %,d %s%n",
                                  mAverage,
                                  mUnit)
                         .format("    95%%: %,d %s%n",
                                  mStats[p95],
                                  mUnit)
                         .format("    99%%: %,d %s%n",
                                  mStats[p99],
                                  mUnit)
                         .format("  99.9%%: %,d %s%n",
                                  mStats[p999],
                                  mUnit)
                         .format(" 99.99%%: %,d %s%n",
                                  mStats[p9999],
                                  mUnit)
                         .format("    max: %,d %s%n",
                                  mStats[mCount - 1],
                                  mUnit);
                }

                retval = output.toString();
            }

            return (retval);
        } // end of toString()

        //
        // end of Object Method Overrides.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns agent statistic's name.
         * @return statistic name.
         */
        public String statsName()
        {
            return (mStatsName);
        } // end of statsName()

        /**
         * Returns unit name for stored data.
         * @return data unit name.
         */
        public String unit()
        {
            return (mUnit);
        } // end of unit()

        /**
         * Returns number of agents run on this thread.
         * @return agents run o this thread.
         */
        public int agentRunCount()
        {
            return (mCount);
        } // end of agentRunCount()

        /**
         * Returns copy of the collected agent statistics
         * collected by all subordinate dispatcher threads.
         * Array is sorted from minimum value to maximum.
         * @return sorted copy of collected agent data points.
         */
        public long[] stats()
        {
            return (Arrays.copyOf(mStats, mStats.length));
        } // end of stats()

        /**
         * Returns average value for all stats.
         * @return agent stats average.
         */
        public long average()
        {
            return (mAverage);
        } // end of average()

        //
        // end of Get Methods.
        //-------------------------------------------------------

        private int calculateIndex(final double percentile)
        {
            return (
                Math.max(
                    0,
                    Math.min(
                        (mCount - 1),
                        (int) (mCount * percentile))));
        } // end of calculateIndex(double)
    } // end of class AgentStats

    /**
     * Task used to execute a user-provided {@code Runnable}.
     * Any exception thrown by the user task is caught and
     * logged. This protects the dispatcher thread against
     * exceptions flowing out of the {@code run} method and
     * terminating the thread.
     */
    private static final class RunnableTask
        implements Runnable
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * The actual task executed on the dispatcher thread.
         */
        private final Runnable mUserTask;

        /**
         * Name of parent dispatcher creating this task. Used for
         * logging purposes only.
         */
        private final String mAgentName;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates an dispatcher task encapsulating the user
         * task.
         * @param task encapsulate this user task.
         * @param agentName name of agent running this task.
         */
        private RunnableTask(@Nonnull final Runnable task,
                             final String agentName)
        {
            mUserTask = task;
            mAgentName = agentName;
        } // end of RunnableTask(Runnable, String)

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Runnable Interface Implementation.
        //

        /**
         * Execute user task, catching any event thrown by the
         * user task and logging it.
         */
        @Override
        public void run()
        {
            try
            {
                mUserTask.run();
            }
            catch (Exception jex)
            {
                sLogger.warn(
                    "{}: exception when running user task.",
                    mAgentName);
            }
        } // end of run()

        //
        // end of Runnable Interface Implementation.
        //-------------------------------------------------------
    } // end of class RunnableTask
} // end of class EfsDispatcher
