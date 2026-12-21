//
// Copyright 2026 Charles W. Rapp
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

package org.efs.io;

import com.google.common.annotations.VisibleForTesting;
import com.googlecode.cqengine.query.Query;
import com.googlecode.cqengine.query.QueryFactory;
import com.googlecode.cqengine.query.option.QueryOptions;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.IEfsAgent;
import org.efs.event.IEfsEvent;
import org.efs.io.EfsFile.Metrics;
import org.efs.io.event.CancelInternalEvent;
import org.efs.io.event.RetrievalCompleteEvent;
import org.efs.io.event.RetrievalCompleteEvent.CompletionType;
import org.efs.logging.AsyncLoggerFactory;
import org.slf4j.Logger;

/**
 * Represents an active or completed event retrieval
 * subscription from an {@link EfsFileConnection}.
 * <p>
 * A {@code Retrieval} encapsulates a single agent's
 * subscription to events within a specified
 * {@link EfsInterval} and matching a CQEngine {@link Query}.
 * It manages the delivery of matching historical events
 * and/or future events, along with completion notification.
 * </p>
 * <p>
 * Instances are created internally by
 * {@link EfsFileConnection#retrieve} and can not be
 * instantiated directly.
 * </p>
 * <h2>Lifecycle</h2>
 * <p>
 * A {@code Retrieval} progresses through the following
 * states:
 * </p>
 * <ul>
 *   <li>
 *     <strong>Active:</strong> Created by
 *     {@code retrieve()}, the subscription is waiting for or
 *     is receiving events. Query {@link #isCompleted()} to
 *     check if still active.
 *   </li>
 *   <li>
 *     <strong>Completed:</strong> Reached when:
 *     <ul>
 *       <li>
 *         All historical events within the interval have
 *         been delivered and the interval does not extend
 *         into the future.
 *       </li>
 *       <li>
 *         Current time moves past the interval's ending
 *         point.
 *       </li>
 *       <li>
 *         Retrieval is cancelled by the caller via
 *         {@link #close()}.
 *       </li>
 *       <li>
 *         Underlying {@link EfsFileConnection} is closed.
 *       </li>
 *       <li>
 *         Underlying {@link EfsFile} is closed.
 *       </li>
 *     </ul>
 *   </li>
 *   <li>
 *     <strong>Completion notification:</strong> Upon
 *     transition to completed, the completion callback
 *     provided to {@code retrieve()} is invoked exactly once
 *     on the agent's dispatcher thread with a
 *     {@link RetrievalCompleteEvent} specifying
 *     completion time and type (e.g.,
 *     {@link RetrievalCompleteEvent.CompletionType#RETRIEVAL_COMPLETED},
 *     {@link RetrievalCompleteEvent.CompletionType#USER_CANCEL},
 *     {@link RetrievalCompleteEvent.CompletionType#FILE_CLOSED}, or
 *     {@link RetrievalCompleteEvent.CompletionType#CONNECTION_CLOSED}).
 *   </li>
 * </ul>
 *
 * <h2>Event Delivery</h2>
 * <p>
 * Matching events are delivered in ascending row-index order
 * via the event callback provided to
 * {@link EfsFileConnection#retrieve}. All delivery occurs
 * asynchronously on the agent's dispatcher thread, not on
 * the caller's thread. The callback receives {@link EfsRow}
 * instances; access the stored event via
 * {@link EfsRow#getEvent()}, the publish timestamp via
 * {@link EfsRow#getPublishTimestamp()}, and the row index via
 * {@link EfsRow#getRowIndex()}.
 * </p>
 *
 * <h2>Cancellation</h2>
 * <p>
 * Call {@link #close()} to cancel an active retrieval. The
 * method implements {@link AutoCloseable}, enabling
 * try-with-resources usage:
 * <pre>{@code
 * try (Retrieval<MyEvent> sub = connection.retrieve(...)) {
// Subscription is active
}  // doClose() is automatically called, cancelling the subscription
}</pre>
 * <p>
 * Cancellation is idempotent: calling {@code doClose()} on an
 * already-completed retrieval has no effect. The completion
 * callback is invoked with
 * {@link RetrievalCompleteEvent.CompletionType#USER_CANCEL}
 * if cancellation succeeds.
 * </p>
 * <p style="background-color:#ffcccc;padding:5px;border: 2px solid darkred;">
 * <strong>WARNING!</strong> Because events are retrieved
 * asynchronously, placing a {@code Retrieval} instance
 * within a try-with-resources requires the current thread to
 * block until the retrieval completes (effectively turning
 * the asynchronous retrieval into synchronous). Failure to
 * do this results in the retrieval request being closed
 * before the request is processed by the event file.
 * </p>
 *
 * <h2>Status and Information</h2>
 * <ul>
 *   <li>
 *     {@link #isCompleted()}: Returns {@code true} if the
 *     retrieval has reached completion (either naturally or
 *     via cancellation).
 *   </li>
 *   <li>
 *     {@link #completionType()}: Returns the
 *     {@link RetrievalCompleteEvent.CompletionType} if
 *     completed; {@code null} if still active.
 *   </li>
 *   <li>
 *     {@link #id()}: Returns a unique JVM-wide retrieval
 *     identifier.
 *   </li>
 *   <li>
 *     {@link #agent()}: Returns the {@link IEfsAgent} owning
 *     this retrieval.
 *   </li>
 *   <li>
 *     {@link #interval()}: Returns the {@link EfsInterval}
 *     specified when the retrieval was created.
 *   </li>
 *   <li>
 *     {@link #toString()}: Returns a human-readable summary
 *     of the retrieval including ID, agent name, interval,
 *     and query.
 *   </li>
 * </ul>
 *
 * <h2>Threading Model</h2>
 * <p>
 * All {@code Retrieval} operations are thread-safe. Status
 * queries ({@link #isCompleted()},
 * {@link #completionType()}, etc.) can be called from any
 * thread and return atomic snapshots. Event delivery and
 * cancellation are coordinated by the underlying file's
 * dispatcher thread, ensuring consistent state transitions.
 * </p>
 *
 * <h2>Integration with EfsFile</h2>
 * <p>
 * Active retrievals are registered with the underlying
 * {@link EfsFile} in order to receive matching new rows as
 * they are added (if the interval extends into the future).
 * The file invokes package-private methods
 * ({@link #matches(EfsRow)}, {@link #isAtEnd(EfsRow)},
 * {@link #postRow(EfsEnvelope, Metrics)},
 * {@link #doClose(Instant, CompletionType, boolean)}) to match
 * incoming events and notify the retrieval of completion.
 * </p>
 *
 * <h2>Example: Historical Retrieval with Cancellation</h2>
 * <pre>{@code
 * // Retrieve trades from the last 30 minutes
EfsInterval interval = EfsInterval.builder()
.beginning(EfsDurationEndpoint.builder()
.timeOffset(Duration.ofMinutes(-30), Clusivity.INCLUSIVE)
.build())
.ending(EfsDurationEndpoint.builder()
.now(Clusivity.INCLUSIVE)
.build())
.build();
Query<EfsRow<TradeEvent>> query = QueryFactory.all(TradeEvent.class);
Retrieval<TradeEvent> retrieval = connection.retrieve(
interval,
query,
row -> {
System.out.println("Trade: " + row.getEvent().symbol()
+ " at row " + row.getRowIndex());
},
completion -> {
System.out.println("Retrieval complete: " + completion.completionType());
}
);
// Check status
if (!retrieval.isCompleted()) {
System.out.println("Retrieval " + retrieval.id() + " is active");
}
// Later, cancel if still active
if (!retrieval.isCompleted()) {
retrieval.doClose();
}
}</pre>
 *
 * <h3>Example: Future Subscription</h3>
 * <pre>{@code
 * // Subscribe to all future trades
EfsInterval interval = EfsInterval.builder()
.beginning(EfsDurationEndpoint.builder()
.now(Clusivity.INCLUSIVE)
.build())
.ending(EfsDurationEndpoint.builder()
.endNever()  // No end time
.build())
.build();
// Filter for high-value trades
Query<EfsRow<TradeEvent>> query = QueryFactory.greaterThan(
file.attribute("quantity"), 5000L);
try (Retrieval<TradeEvent> subscription = connection.retrieve(
interval,
query,
row -> System.out.println("Large trade: " + row.getEvent()),
completion -> System.out.println("Subscription ended")
)) {
// Subscription is active and will receive all matching future trades
Thread.sleep(60_000);  // Run for 1 minute
}  // doClose() is automatically called
}</pre>
 *
 * <h2>Error Handling</h2>
 * <ul>
 *   <li>
 *     Exceptions thrown by the event callback are logged but
 *     do not interrupt the retrieval or prevent other events
 *     from being delivered.
 *   </li>
 *   <li>
 *     Exceptions thrown by the completion callback are
 *     logged but do not prevent the retrieval from
 *     transitioning to completed.
 *   </li>
 *   <li>
 *     If {@link #close()} is called on an already-completed
 *     retrieval, it simply returns without error
 *     (idempotent).
 *   </li>
 * </ul>
 *
 * <h2>Package-Private Implementation Details</h2>
 * <p>
 * The following package-private methods are invoked by
 * {@link EfsFile} on the dispatcher thread and should not be
 * called directly:
 * </p>
 * <ul>
 *   <li>
 *     {@link #matches(EfsRow)}: Evaluates whether a newly
 *     inserted row satisfies both the interval and user
 *     query.
 *   </li>
 *   <li>
 *     {@link #isAtEnd(EfsRow)}: Checks if a row has moved
 *     past the interval's ending point.
 *   </li>
 *   <li>
 *     {@link #postRow(EfsEnvelope, Metrics)}: Dispatches a
 *     matching row to the event callback on the agent's
 *     thread, updating the efs event file metrics as a side
 *     effect.
 *   </li>
 *   <li>
 *     {@link #doClose(Instant, CompletionType, boolean)}: Marks
 *     retrieval as completed (if not already) and invokes
 *     completion callback.
 *   </li>
 *   <li>
 *     {@link #intervalQuery(Query, Query)}: Combines
 *      beginning, ending, and user queries into a final
 *      composite query used for event matching.
 *   </li>
 * </ul>
 *
 * @param <E> the event type retrieved (must implement
 * {@link IEfsEvent})
 *
 * @see EfsFileConnection
 * @see EfsFileConnection#retrieve
 * @see EfsFile
 * @see EfsInterval
 * @see RetrievalCompleteEvent
 * @see org.efs.dispatcher.EfsDispatcher
 */
public final class EfsRetrieval<E extends IEfsEvent>
    implements AutoCloseable
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * When testing user-provided query use an empty query
     * options instance.
     */
    private static final QueryOptions NO_OPTS =
        new QueryOptions();

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Logging subsystem interface.
     */
    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(EfsRetrieval.class);

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Retrieval identifier. Unique within JVM.
     */
    private final int mId;

    /**
     * Retrieval is for this event file.
     */
    @Nonnull
    private final EfsFileConnection<E> mEventFile;

    /**
     * Dispatch retrieved rows to this agent.
     */
    @Nonnull
    private final IEfsAgent mAgent;

    /**
     * Retrieve rows within this interval.
     */
    @Nonnull
    private final EfsInterval mInterval;

    /**
     * User event condition.
     */
    @Nonnull
    private final Query<EfsRow<E>> mUserQuery;

    /**
     * Used to retrieve events based on end interval point.
     * This data member is not final because it is generated
     * after the retrieval instance is created and when the
     * retrieval is performed on the dispatcher thread.
     */
    private Query<EfsRow<E>> mIntervalEndQuery;

    /**
     * Complete efs row query combining interval beginning,
     * interval ending, and user event query.
     */
    private Query<EfsRow<E>> mRowQuery;

    /**
     * Post events to this agent callback.
     */
    @Nonnull
    private final Consumer<EfsRow<E>> mEventCB;

    /**
     * Post {@link RetrievalCompleteEvent} to this callback
     * method.
     */
    @Nonnull
    private final Consumer<RetrievalCompleteEvent<E>> mCompletionCB;

    /**
     * Set to {@code true} when retrieval request reaches
     * completion. This may be due to all requested rows
     * being retrieved or user cancellation. Initialized to
     * {@code false}.
     */
    private final AtomicBoolean mCompletionFlag;

    /**
     * If {@link #mCompletionFlag} is {@code true}, then set
     * to completion reason; otherwise is {@code null}.
     */
    private final AtomicReference<RetrievalCompleteEvent.CompletionType> mCompletionType;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates an agent retrieval request.
     * @param id unique retrieval identifier.
     * @param file efs event file connection.
     * @param agent efs agent requesting retrieval.
     * @param interval event retrieval interval.
     * @param userQuery user retrieval query.
     * @param eventCB forward retrieved events to this
     * callback.
     * @param completionCB report retrieval completion on
     * this callback.
     */
    @VisibleForTesting
    public EfsRetrieval(final int id,
                        final EfsFileConnection<E> file,
                        final IEfsAgent agent,
                        final EfsInterval interval,
                        final Query<EfsRow<E>> userQuery,
                        final Consumer<EfsRow<E>> eventCB,
                        final Consumer<RetrievalCompleteEvent<E>> completionCB)
    {
        mId = id;
        mEventFile = file;
        mAgent = agent;
        mInterval = interval;
        mUserQuery = userQuery;
        mEventCB = eventCB;
        mCompletionCB = completionCB;
        mCompletionFlag = new AtomicBoolean();
        mCompletionType = new AtomicReference<>();
    } // end of Retrieval(...)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // AutoCloseable Interface Implementation.
    //

    /**
     * Reports to {@link EfsFile} that this retrieval
     * request is now canceled and should be removed from request
     * list. Does nothing if this request is marked completed.
     * @throws Exception
     * if an error occurs canceling this retrieval request.
     */
    @Override
    public void close()
        throws Exception
    {
        final CompletionType type = CompletionType.USER_CANCEL;

        // Is this file connection open?
        if (doClose(mEventFile.instant(), type, false))
        {
            final EfsFile<E> file = mEventFile.eventFile();

            // Yes, now it is closed. Inform the event file
            // of this fact so it can remove this now defunt
            // retrieval.
            EfsDispatcher.dispatch(file::onCancel,
                                   new CancelInternalEvent<>(mEventFile.instant(),
                                                             type,
                                                             this),
                                   file);
        }
    } // end of doClose()

    //
    // end of AutoCloseable Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    /**
     * Returns {@code true} if {@code o} is a non-{@code null}
     * retrieval with the same retrieval identifier;
     * {@code false} otherwise.
     * @param o comparison object.
     * @return {@code true} if {@code o} is a non-{@code null}
     * retrieval with the same retrieval identifier
     */
    @Override
    public boolean equals(final Object o)
    {
        boolean retcode = (o == this);

        if (!retcode && o instanceof EfsRetrieval)
        {
            final EfsRetrieval<?> r = (EfsRetrieval<?>) o;

            retcode = (mId == r.mId);
        }

        return (retcode);
    } // end of equals(Object)

    /**
     * Returns retrieval identifier as hash code.
     * @return retrieval identifier.
     */
    @Override
    public int hashCode()
    {
        return (mId);
    } // end of hashCode()

    @Override
    public String toString()
    {
        return String.format("[id=%d, agent=%s, status=%s, interval=%s, query=%s]",
                             mId, mAgent.name(),
                             isCompleted() ? "completed (" + mCompletionType + ")" : "active",
                             mInterval, mUserQuery);
    } // end of toString()

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code true} if retrieval request has reached
     * completion and should now be removed from request
     * list; {@code false} if request is still active.
     * @return {@code true} if retrieval request is
     * completed.
     *
     * @see #completionType()
     */
    public boolean isCompleted()
    {
        return (mCompletionFlag.get());
    } // end of isCompleted()

    /**
     * Returns retrieval's completion type. Will be
     * {@code null} if retrieval is not yet completed.
     * @return retrieval completion type.
     *
     * @see #isCompleted()
     */
    @Nullable
    public RetrievalCompleteEvent.CompletionType completionType()
    {
        return (mCompletionType.get());
    } // end of completionType()

    /**
     * Returns unique retrieval identifier. Uniqueness is
     * within JVM.
     * @return JVM-wide unique retrieval identifier.
     */
    public int id()
    {
        return (mId);
    } // end of id()

    /**
     * Returns agent retrieving rows.
     * @return retrieving agent.
     */
    public IEfsAgent agent()
    {
        return (mAgent);
    } // end of agent()

    /**
     * Returns retrieval interval.
     * @return retrieval interval.
     */
    public EfsInterval interval()
    {
        return (mInterval);
    } // end of interval()

    /**
     * Returns {@code true} if given row is beyond interval
     * ending and {@code false} if not. Returning
     * {@code true} means that the retrieval request is
     * completed.
     * @param row latest event row.
     * @return {@code true} if retrieval request has reached
     * completion.
     */
    /* package */ boolean isAtEnd(final EfsRow<E> row)
    {
        return (!mIntervalEndQuery.matches(row, NO_OPTS));
    } // end of isAtEnd(Instant, long)

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Set Methods.
    //

    /**
     * Sets interval query for a retrieval request for future
     * events, creates the overall efs row query, and returns
     * row query.
     * @param beginQuery beginning interval query.
     * @param endQuery ending interval query.
     */
    /* package */ Query<EfsRow<E>> intervalQuery(final Query<EfsRow<E>> beginQuery,
                                                 final Query<EfsRow<E>> endQuery)
    {
        mIntervalEndQuery = endQuery;
        mRowQuery =
            QueryFactory.and(beginQuery, endQuery, mUserQuery);
        return mRowQuery;
    } // end of intervalQuery(Query, Query)

    //
    // end of Set Methods.
    //-----------------------------------------------------------

    /**
     * Returns {@code true} if given row and encapsulated
     * event satisfies both the interval beginning, interval
     * ending, and user queries; otherwise returns
     * {@code false}.
     * @param row compare this efs table row against both
     * interval and user queries.
     * @return {@code true} if row and event satisfy interval
     * and user event queries.
     */
    /* package */ boolean matches(final EfsRow<E> row)
    {
        return mRowQuery.matches(row, NO_OPTS);
    } // end of matches(EfsRow)

    /**
     * Returns {@code true} if event row is successfully
     * dispatched to retrieval agent; {@code false} if dispatch
     * fails.
     * @param row postRow this row to agent.
     * @param metrics used to track event dispatch failures.
     * @return {@code true} if event row is successfully
     * dispatched to retrieval agent.
     */
    /* package */ boolean postRow(final EfsRow<E> row,
                                  final EfsFile.Metrics<E> metrics)
    {
        boolean retcode = true;

        try
        {
            EfsDispatcher.dispatch(mEventCB, row, mAgent);
        }
        catch (Exception jex)
        {
            // Row posting failure means that target agent's
            // event queue is full, therefore there is no
            // reason to continue posting rows to the agent.
            sLogger.warn(
                "{}: attempt to post row {} to agent {} failed; event queue full; retrieval terminated.",
                (mEventFile.eventFile()).topicKey(),
                row,
                mAgent.name(),
                jex);

            // Increment dispatch failure and return false to
            // let caller know that agent crashed.
            metrics.incrementDispatchFailure();

            retcode = false;
        }

        return (retcode);
    } // end of postRow(EfsRow<>, Metrics<>)

    /**
     * Returns {@code true} if this retrieval was closed and
     * {@code false} if already closed.
     * @param timestamp time retrieval reached completion.
     * @param completionType reason retrieval is being
     * closed.
     * @param isCrashed {@code true} if this close is due to an
     * agent crash.
     * @return {@code true} if retrieval was open and
     * subsequently closed.
     */
    @SuppressWarnings (value = "unchecked")
    /* package */ boolean doClose(final Instant timestamp,
                                  final CompletionType completionType,
                                  final boolean isCrashed)
    {
        final boolean retcode =
            mCompletionFlag.compareAndSet(false, true);

        // Is this retrieval request completed?
        if (retcode)
        {
            sLogger.debug("Retrieval {}: completed, {}, {} crashed",
                          mId,
                          completionType,
                          (isCrashed ? "is" : "is not"));

            // No, mark this request as completed and have
            // the event file cancel this request.
            mCompletionType.set(completionType);

            // Remove this retrieval from the agent's list.
            mEventFile.retrievalComplete(this);

            // Is this close in response to an agent crash.
            if (!isCrashed)
            {
                // No. Let agent know this retrieval is
                // completed.
                try
                {
                    sLogger.debug(
                        "Retrieval {}: posting completion event to agent {}.",
                        mId,
                        mAgent.name());

                    EfsDispatcher.dispatch(
                        mCompletionCB,
                        new RetrievalCompleteEvent(completionType,
                                                   timestamp,
                                                   this),
                        mAgent);
                }
                catch (Exception jex)
                {
                    // If unable to dispatch retrieval complete
                    // event, there is no other work to do. Ignore
                    // this.

                    sLogger.warn(
                        "Retrieval {}: failed to dispatch retrieval completion to agent {}",
                        mId,
                        mAgent.name());
                }
            }
        }

        return (retcode);
    } // end of doClose(Instant, CompletionType)
} // end of class EfsRetrieval
// end of class Retrieval