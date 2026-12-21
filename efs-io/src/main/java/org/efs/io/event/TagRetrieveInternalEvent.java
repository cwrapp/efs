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

package org.efs.io.event;

import jakarta.annotation.Nonnull;
import java.time.Instant;
import java.util.function.Consumer;
import javax.annotation.concurrent.Immutable;
import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.IEfsAgent;
import org.efs.event.EfsTopicKey;
import org.efs.event.IEfsEvent;
import org.efs.io.EfsFile;
import org.efs.io.EfsRow;
import org.efs.io.event.RetrievalCompleteEvent.CompletionType;
import org.efs.logging.AsyncLoggerFactory;
import org.slf4j.Logger;

/**
 * Internal event used to pass a retrieval-by-tag request to
 * {@code EfsFile.onRetrieve}.
 *
 * @param <E> efs event type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Immutable
public final class TagRetrieveInternalEvent<E extends IEfsEvent>
    implements IEfsEvent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Logging subsystem interface. Uses {@code EfsFile} because
     * this event works on behalf of that class.
     */
    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(EfsFile.class);

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Retrieve event rows with this user-defined event tag.
     */
    private final int mTag;

    /**
     * Event file topic key.
     */
    private final EfsTopicKey<E> mTopicKey;

    /**
     * Dispatch retrieved rows to this agent.
     */
    @Nonnull
    private final IEfsAgent mAgent;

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

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new tag retrieval request.
     * @param tag retrieve efs event rows with this tag.
     * @param topicKey efs event file topic key.
     * @param agent efs agent requesting retrieval.
     * @param eventCB forward retrieved events to this callback.
     * @param completionCB report retrieval completion on this
     * callback.
     */
    public TagRetrieveInternalEvent(final int tag,
                                    final EfsTopicKey<E> topicKey,
                                    final IEfsAgent agent,
                                    final Consumer<EfsRow<E>> eventCB,
                                    final Consumer<RetrievalCompleteEvent<E>> completionCB)
    {
        mTag = tag;
        mTopicKey = topicKey;
        mAgent = agent;
        mEventCB = eventCB;
        mCompletionCB = completionCB;
    } // end of TagRetrieveInternalEvent(...)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns user-defined event tag.
     * @return user-defined event tag.
     */
    public int tag()
    {
        return (mTag);
    } // end of tag()

    /**
     * Returns efs event file topic key.
     * @return efs event file topic key.
     */
    public EfsTopicKey<E> topicKey()
    {
        return (mTopicKey);
    } // end of topicKey()

    /**
     * Returns agent retrieving rows.
     * @return retrieving agent.
     */
    public IEfsAgent agent()
    {
        return (mAgent);
    } // end of agent()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Returns {@code true} if row is successfully posted to
     * agent, {@code false} otherwise.
     * @param row dispatch this event row to agent.
     * @return {@code true} if row successfully posted to
     * agent.
     */
    public boolean postRow(final EfsRow<E> row)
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
                mTopicKey,
                row,
                mAgent.name(),
                jex);

            retcode = false;
        }

        return (retcode);
    } // end of postRow(EfsRow)

    /**
     * Posts retrieval completion to agent using completion
     * callback. Logs a warning if attempt to dispatch event
     * fails.
     * @param timestamp retrieval completion timestamp.
     * @param completionType retrieval completion type.
     */
    public void postCompletion(final Instant timestamp,
                               final CompletionType completionType)
    {
        try
        {
            EfsDispatcher.dispatch(
                mCompletionCB,
                new RetrievalCompleteEvent<>(
                    completionType, timestamp, null),
                mAgent);
        }
        catch (Exception jex)
        {
            sLogger.warn(
                "Failed to dispatch retrieval completion to agent {}",
                mAgent.name());
        }
    } // end of postCompletion(Instant, CompletionType)
} // end of class TagRetrieveInternalEvent
