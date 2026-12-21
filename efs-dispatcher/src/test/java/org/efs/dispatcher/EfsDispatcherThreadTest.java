//
// Copyright 2025 Charles W. Rapp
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

import java.time.Duration;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import net.sf.eBus.util.ValidationException;
import net.openhft.affinity.AffinityLock;
import net.openhft.affinity.AffinityStrategies;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.efs.dispatcher.EfsDispatcherThreadAbstract.DispatcherThreadState;
import org.efs.dispatcher.EfsDispatcherThreadAbstract.DispatcherThreadStats;
import org.efs.dispatcher.config.ThreadAffinityConfig;
import org.efs.dispatcher.config.ThreadAffinityConfig.AffinityType;
import org.efs.dispatcher.config.ThreadType;
import org.jctools.queues.atomic.MpmcAtomicArrayQueue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Tests building dispatcher threads.
 *
 * @author charlesr
 */

public class EfsDispatcherThreadTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final String TEST_THREAD_NAME = "abc-123";
    private static final int TEST_THREAD_PRIORITY =
        Thread.MAX_PRIORITY;
    private static final int TEST_MAX_EVENTS = 8;
    private static final long TEST_SPIN_LIMIT = 2_500_000L;
    private static final Duration TEST_PARK_TIME =
        Duration.ofNanos(250L);
    private static final int TEST_RUN_QUEUE_CAPACITY = 64;

    //-----------------------------------------------------------
    // Statics.
    //

    private static Queue<EfsAgent> sBlockingQueue;
    private static Queue<EfsAgent> sNonBlockingQueue;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Initialization.
    //

    @BeforeAll
    public static void setUpClass()
    {
        sBlockingQueue =
            new LinkedBlockingQueue<>(TEST_RUN_QUEUE_CAPACITY);
        sNonBlockingQueue =
            new MpmcAtomicArrayQueue<>(TEST_RUN_QUEUE_CAPACITY);
    } // end of setUpClass()

    //
    // end of JUnit Test Methods.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // JUnit Test Methods.
    //

    @Test
    public void builderNullThreadName()
    {
        final String threadName = null;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.threadName(threadName))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_THREAD_NAME);
    } // end of builderNullThreadName()

    @Test
    public void builderEmptyThreadName()
    {
        final String threadName = "";
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.threadName(threadName))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_THREAD_NAME);
    } // end of builderEmptyThreadName()

    @Test
    public void builderBlankThreadName()
    {
        final String threadName = "\t";
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.threadName(threadName))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_THREAD_NAME);
    } // end of builderBlankThreadName()

    @Test
    public void builderNullThreadType()
    {
        final ThreadType threadType = null;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.threadType(threadType))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsDispatcher.NULL_THREAD_TYPE);
    } // end of builderNullThreadType()

    @Test
    public void builderPriorityLessThanMin()
    {
        final int priority = (Thread.MIN_PRIORITY - 1);
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.priority(priority))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_PRIORITY);
    } // end of builderPriorityLessThanMin()

    @Test
    public void builderPriorityGreaterThanMax()
    {
        final int priority = (Thread.MAX_PRIORITY + 1);
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.priority(priority))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_PRIORITY);
    } // end of builderPriorityGreaterThanMax()

    @Test
    public void builderNegativeSpinLimit()
    {
        final long spinLimit = -1L;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.spinLimit(spinLimit))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_SPIN_LIMIT);
    } // end of builderNegativeSpinLimit()

    @Test
    public void builderNullParkTime()
    {
        final Duration parkTime = null;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.parkTime(parkTime))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsDispatcher.NULL_TIME);
    } // end of builderNullParkTime()

    @Test
    public void builderNegativeParkTime()
    {
        final Duration parkTime = Duration.ofNanos(-1L);
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.parkTime(parkTime))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_TIME);
    } // end of builderNegativeParkTime()

    @Test
    public void builderZeroMaxEvents()
    {
        final int maxEvents = 0;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.maxEvents(maxEvents))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(EfsDispatcher.INVALID_MAX_EVENTS);
    } // end of builderZeroMaxEvents()

    @Test
    public void builderNullRunQueue()
    {
        final Queue<EfsAgent> runQueue = null;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.runQueue(runQueue))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsDispatcher.NULL_RUN_QUEUE);
    } // end of builderNullRunQueue()

    @Test
    public void builderThreadTypeNotSet()
    {
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(() -> builder.build())
            .isInstanceOf(ValidationException.class)
            .hasMessageContainingAll(
                "threadName: not set",
                "threadType: not set",
                "runQueue: not set",
                "runQueue: does not match thread type");
    } // end of builderThreadTypeNotSet()

    @Test
    public void builderInvalidBlockingSettings()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.BLOCKING;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(
            () -> builder.threadName(threadName)
                         .threadType(threadType)
                         .build())
            .isInstanceOf(ValidationException.class)
            .hasMessageContainingAll("runQueue: not set");
    } // end of builderInvalidBlockingSettings()

    @Test
    public void builderBlockingRunQueueMismatch()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.BLOCKING;
        final int priority = TEST_THREAD_PRIORITY;
        final int maxEvents = TEST_MAX_EVENTS;
        final Queue<EfsAgent> runQueue = new LinkedList<>();
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(
            () -> builder.threadName(threadName)
                         .threadType(threadType)
                         .priority(priority)
                         .maxEvents(maxEvents)
                         .runQueue(runQueue)
                         .build())
            .isInstanceOf(ValidationException.class)
            .hasMessageContainingAll(
                    "runQueue: does not match thread type");
    } // end of builderBlockingRunQueueMismatch()

    @Test
    public void builderInvalidSpinningSettings()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.SPINNING;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(
            () -> builder.threadName(threadName)
                         .threadType(threadType)
                         .build())
            .isInstanceOf(ValidationException.class)
            .hasMessageContainingAll("runQueue: not set");
    } // end of builderInvalidSpinningSettings()

    @Test
    public void builderInvalidSpinYieldSettings()
    {
        final String threadName = "abc-123";
        final ThreadType threadType = ThreadType.SPINYIELD;
        final int maxEvents = TEST_MAX_EVENTS;
        final Queue<EfsAgent> runQueue = sBlockingQueue;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(
            () -> builder.threadName(threadName)
                         .threadType(threadType)
                         .maxEvents(maxEvents)
                         .runQueue(runQueue)
                         .build())
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining(
                "spinLimit: not set for spin+park/spin+yield thread type");
    } // end of builderInvalidSpinYieldSettings()

    @Test
    public void builderInvalidSpinParkSettings()
    {
        final String threadName = "abc-123";
        final ThreadType threadType = ThreadType.SPINPARK;
        final int maxEvents = TEST_MAX_EVENTS;
        final long spinLimit = TEST_SPIN_LIMIT;
        final Queue<EfsAgent> runQueue = sBlockingQueue;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        assertThatThrownBy(
            () -> builder.threadName(threadName)
                         .threadType(threadType)
                         .maxEvents(maxEvents)
                         .runQueue(runQueue)
                         .spinLimit(spinLimit)
                         .build())
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining(
                "parkTime: not set for spin+park thread type");
    } // end of builderInvalidSpinParkSettings()

    @Test
    public void builderBlockingThreadSuccess()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.BLOCKING;
        final int priority = TEST_THREAD_PRIORITY;
        final int maxEvents = TEST_MAX_EVENTS;
        final Queue<EfsAgent> runQueue = sBlockingQueue;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();
        final EfsDispatcherThread dthread =
            builder.threadName(threadName)
                   .threadType(threadType)
                   .priority(priority)
                   .maxEvents(maxEvents)
                   .runQueue(runQueue)
                   .build();

        assertThat(dthread).isNotNull();
        assertThat(dthread.getName()).isEqualTo(threadName);
        assertThat(dthread.threadType()).isEqualTo(threadType);
        assertThat(dthread.getPriority()).isEqualTo(priority);
        assertThat(dthread.maxEvents()).isEqualTo(maxEvents);
        assertThat(dthread.affinity()).isNull();
        assertThat(dthread.isAlive()).isFalse();
        assertThat(dthread.isDaemon()).isTrue();
    } // end of builderBlockingThreadSuccess()

    @Test
    public void builderSpinningThreadSuccess()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.SPINNING;
        final int priority = TEST_THREAD_PRIORITY;
        final int maxEvents = TEST_MAX_EVENTS;
        final Queue<EfsAgent> runQueue = sNonBlockingQueue;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();
        final EfsDispatcherThread dthread =
            builder.threadName(threadName)
                   .threadType(threadType)
                   .priority(priority)
                   .maxEvents(maxEvents)
                   .runQueue(runQueue)
                   .build();

        assertThat(dthread).isNotNull();
        assertThat(dthread.getName()).isEqualTo(threadName);
        assertThat(dthread.threadType()).isEqualTo(threadType);
        assertThat(dthread.getPriority()).isEqualTo(priority);
        assertThat(dthread.maxEvents()).isEqualTo(maxEvents);
        assertThat(dthread.affinity()).isNull();
        assertThat(dthread.isAlive()).isFalse();
        assertThat(dthread.isDaemon()).isTrue();
    } // end of builderSpinningThreadSuccess()

    @Test
    public void builderSpinYieldThreadSuccess()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.SPINYIELD;
        final int priority = TEST_THREAD_PRIORITY;
        final int maxEvents = TEST_MAX_EVENTS;
        final long spinLimit = TEST_SPIN_LIMIT;
        final Queue<EfsAgent> runQueue = sNonBlockingQueue;
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();
        final EfsDispatcherThread dthread =
            builder.threadName(threadName)
                   .threadType(threadType)
                   .priority(priority)
                   .maxEvents(maxEvents)
                   .runQueue(runQueue)
                   .spinLimit(spinLimit)
                   .build();

        assertThat(dthread).isNotNull();
        assertThat(dthread.getName()).isEqualTo(threadName);
        assertThat(dthread.threadType()).isEqualTo(threadType);
        assertThat(dthread.getPriority()).isEqualTo(priority);
        assertThat(dthread.maxEvents()).isEqualTo(maxEvents);
        assertThat(dthread.spinLimit()).isEqualTo(spinLimit);
        assertThat(dthread.affinity()).isNull();
        assertThat(dthread.isAlive()).isFalse();
        assertThat(dthread.isDaemon()).isTrue();
    } // end of builderSpinYieldThreadSuccess()

    @Test
    public void builderSpinParkThreadSuccess()
    {
        final String threadName = TEST_THREAD_NAME;
        final ThreadType threadType = ThreadType.SPINPARK;
        final int priority = TEST_THREAD_PRIORITY;
        final int maxEvents = TEST_MAX_EVENTS;
        final long spinLimit = TEST_SPIN_LIMIT;
        final Duration parkTime = TEST_PARK_TIME;
        final Queue<EfsAgent> runQueue = sNonBlockingQueue;
        final String text =
            String.format(
                "[%s, type=%s, state=%s, spin limit=%s, park time=%d]",
                threadName,
                threadType,
                DispatcherThreadState.NOT_STARTED,
                spinLimit,
                parkTime.toNanos());
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();
        final EfsDispatcherThread dthread =
            builder.threadName(threadName)
                   .threadType(threadType)
                   .priority(priority)
                   .maxEvents(maxEvents)
                   .runQueue(runQueue)
                   .spinLimit(spinLimit)
                   .parkTime(parkTime)
                   .build();

        assertThat(dthread).isNotNull();
        assertThat(dthread.getName()).isEqualTo(threadName);
        assertThat(dthread.threadType()).isEqualTo(threadType);
        assertThat(dthread.getPriority()).isEqualTo(priority);
        assertThat(dthread.maxEvents()).isEqualTo(maxEvents);
        assertThat(dthread.spinLimit()).isEqualTo(spinLimit);
        assertThat(dthread.parkTime())
            .isEqualTo(parkTime.toNanos());
        assertThat(dthread.affinity()).isNull();
        assertThat(dthread.isAlive()).isFalse();
        assertThat(dthread.isDaemon()).isTrue();
        assertThat(dthread.toString()).isEqualTo(text);

        final DispatcherThreadStats threadStats =
            dthread.performanceStats();
        final String dispatcherText =
            """
            [thread=abc-123, start time=null, state=NOT_STARTED, agent=(idle), run count=0,
              ready time=(no agent statistics to report),
              run time=(no agent statistics to report),
              agent event=(no agent statistics to report)]""";

        assertThat(threadStats.threadName())
            .isEqualTo(threadName);
        assertThat(threadStats.agentRunCount()).isZero();
        assertThat(threadStats.agentName())
            .isEqualTo(EfsDispatcherThread.NO_EFS_AGENT);
        assertThat(threadStats.threadState())
            .isEqualTo(DispatcherThreadState.NOT_STARTED);
        assertThat(threadStats.toString())
            .isEqualTo(dispatcherText);
    } // end of builderSpinParkThreadSuccess()

    @Test
    public void cpuStrategyAffinityUsesPreviousThreadLock()
    {
        final ThreadAffinityConfig initialAffinity =
            new ThreadAffinityConfig();
        initialAffinity.setAffinityType(AffinityType.ANY_CPU);

        final ThreadAffinityConfig strategyAffinity =
            new ThreadAffinityConfig();
        strategyAffinity.setAffinityType(AffinityType.CPU_STRATEGIES);
        strategyAffinity.setStrategies(
            List.of(AffinityStrategies.ANY));

        final TestDispatcherThread initialThread =
            createAffinityTestThread("initial-affinity",
                                     initialAffinity);
        final TestDispatcherThread strategyThread =
            createAffinityTestThread("strategy-affinity",
                                     strategyAffinity);
        AffinityLock initialLock = null;
        AffinityLock strategyLock = null;

        try
        {
            initialLock = initialThread.acquireAffinityLock();
            strategyLock = strategyThread.acquireAffinityLock();

            assertThat(strategyLock).isNotNull()
                                   .isNotSameAs(initialLock);
        }
        finally
        {
            strategyThread.releaseAffinityLock(strategyLock);
            initialThread.releaseAffinityLock(initialLock);
        }
    } // end of cpuStrategyAffinityUsesPreviousThreadLock()

    @Test
    public void spinYieldThreadYieldsAfterItsSpinLimit()
        throws InterruptedException
    {
        final YieldTrackingQueue runQueue =
            new YieldTrackingQueue(TEST_RUN_QUEUE_CAPACITY, 2);
        final EfsDispatcherThread dispatcherThread =
            EfsDispatcherThread.builder()
                               .threadName(TEST_THREAD_NAME)
                               .threadType(ThreadType.SPINYIELD)
                               .priority(TEST_THREAD_PRIORITY)
                               .maxEvents(TEST_MAX_EVENTS)
                               .runQueue(runQueue)
                               .spinLimit(1L)
                               .build();

        dispatcherThread.start();
        try
        {
            assertThat(runQueue.awaitPolls(5, TimeUnit.SECONDS))
                .isTrue();
        }
        finally
        {
            dispatcherThread.shutdown();
            dispatcherThread.join(5_000L);
        }

        assertThat(dispatcherThread.isAlive()).isFalse();
    } // end of spinYieldThreadYieldsAfterItsSpinLimit()

    @Test
    public void logAgentEventProcessingException()
        throws InterruptedException
    {
        final EfsAgent agent = mock(EfsAgent.class);
        final CountDownLatch processStarted = new CountDownLatch(1);
        final Queue<EfsAgent> runQueue = new LinkedBlockingQueue<>();
        final EfsDispatcherThread dispatcherThread;

        when(agent.agentName()).thenReturn("throwing-agent");
        when(agent.getAndClearReadyTimestamp()).thenReturn(0L);
        doAnswer(
            invocation ->
            {
                processStarted.countDown();
                throw (new IllegalStateException("test failure"));
            })
            .when(agent)
            .processEvents();
        runQueue.offer(agent);

        dispatcherThread =
            EfsDispatcherThread.builder()
                               .threadName(TEST_THREAD_NAME)
                               .threadType(ThreadType.BLOCKING)
                               .priority(TEST_THREAD_PRIORITY)
                               .maxEvents(TEST_MAX_EVENTS)
                               .runQueue(runQueue)
                               .build();

        dispatcherThread.start();
        try
        {
            assertThat(processStarted.await(5, TimeUnit.SECONDS))
                .isTrue();
        }
        finally
        {
            dispatcherThread.shutdown();
            dispatcherThread.join(5_000L);
        }

        assertThat(dispatcherThread.isAlive()).isFalse();
    } // end of logAgentEventProcessingException()

    //
    // end of JUnit Test Methods.
    //-----------------------------------------------------------

    private static TestDispatcherThread createAffinityTestThread(
        final String threadName,
        final ThreadAffinityConfig affinity)
    {
        final EfsDispatcherThread.Builder builder =
            EfsDispatcherThread.builder();

        builder.threadName(threadName)
               .threadType(ThreadType.BLOCKING)
               .priority(TEST_THREAD_PRIORITY)
               .affinity(affinity);

        return (new TestDispatcherThread(builder));
    } // end of createAffinityTestThread(String, ThreadAffinityConfig)

    private static final class TestDispatcherThread
        extends EfsDispatcherThreadAbstract
    {
        private TestDispatcherThread(
            final EfsDispatcherThread.Builder builder)
        {
            super (builder);
        } // end of TestDispatcherThread(EfsDispatcherThread.Builder)

        private AffinityLock acquireAffinityLock()
        {
            return (setAffinity());
        } // end of acquireAffinityLock()

        private void releaseAffinityLock(final AffinityLock lock)
        {
            releaseAffinity(lock);
        } // end of releaseAffinityLock(AffinityLock)

        @Override
        public void run()
        {}
    } // end of class TestDispatcherThread

    private static final class YieldTrackingQueue
        extends MpmcAtomicArrayQueue<EfsAgent>
    {
        private final CountDownLatch mPollSignal;

        private YieldTrackingQueue(final int capacity,
                                   final int requiredPolls)
        {
            super (capacity);
            mPollSignal = new CountDownLatch(requiredPolls);
        } // end of YieldTrackingQueue(int, int)

        @Override
        public EfsAgent poll()
        {
            final EfsAgent retval = super.poll();

            mPollSignal.countDown();

            return (retval);
        } // end of poll()

        private boolean awaitPolls(final long timeout,
                                   final TimeUnit unit)
            throws InterruptedException
        {
            return (mPollSignal.await(timeout, unit));
        } // end of awaitPolls(long, TimeUnit)
    } // end of class YieldTrackingQueue
} // end of class EfsDispatcherThreadTest
