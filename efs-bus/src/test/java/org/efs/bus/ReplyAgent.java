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

package org.efs.bus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.efs.dispatcher.EfsDispatchTarget;
import org.efs.event.EfsTopicKey;
import org.efs.logging.AsyncLoggerFactory;
import org.slf4j.Logger;

/**
 * This pong agent replies to ping agent events using a
 * {@code EfsDispatchTarget}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class ReplyAgent
    extends PongAgent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(ReplyAgent.class);

    //-----------------------------------------------------------
    // Locals.
    //

    private Clock mWallClock;
    private long mLogicalClock;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    public ReplyAgent(final String agentName,
                      final EfsEventBus bus,
                      final int totalEventCount,
                      final EfsTopicKey<PerformanceEvent> pingKey,
                      final EfsTopicKey<PerformanceEvent> pongKey,
                      final Clock wallClock)
    {
        super (agentName,
               bus,
               totalEventCount,
               pingKey,
               pongKey);

        mWallClock = wallClock;
        mLogicalClock = 0L;
    } // end of ReplyAgent()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Event Methods.
    //

    @Override
    protected void onEvent(final EfsEnvelope<PerformanceEvent> event)
    {
        final long timestamp = System.nanoTime();
        final PerformanceEvent pEvent = event.event();
        final int eventIndex = pEvent.getIndex();
        final EfsDispatchTarget<EfsEnvelope<PerformanceEvent>> reply =
            pEvent.getReply();
        final long delta = (timestamp - pEvent.getNanotime());
        final int deltaCount = mLatencyTracker.addDelta(delta);

        // Is the subscription still open?
        if (!mSubscription.isOpen())
        {
            // No. Ignore this event
        }
        else
        {
            sLogger.debug(
                "{}: received performance event {}, max {}.",
                mAgentName,
                deltaCount,
                mTotalEventCount);

            // Has total event count reached?
            // Is pong topic up?
            if (deltaCount >= mTotalEventCount || !mPongFlag)
            {
                // Either reached the limit or the subscription
                // is down. Either way, drop the subscription.
                sLogger.info(
                    "{}: {} event limit reached, closing {} subscription.",
                    mAgentName,
                    mTotalEventCount,
                    mSubscription.topicKey());

                try
                {
                    mSubscription.close();
                }
                catch (Exception jex)
                {
                    sLogger.warn(
                        "{}: {} subscription close failure.",
                        mAgentName,
                        mSubscription.topicKey(),
                        jex);
                }
            }
            else
            {
                final PerformanceEvent pong =
                    new PerformanceEvent(
                        eventIndex, System.nanoTime(), null);
                final Instant pubTime =
                    (mWallClock.instant()).plusNanos(delta);

                sLogger.debug("{}: echoing performance event {}.",
                              mAgentName,
                              eventIndex);

                reply.dispatch(
                    new EfsEnvelope<>(mBus.busName(),
                                      pubTime,
                                      this,
                                      mLogicalClock++,
                                      pong));

                mWallClock =
                    Clock.offset(
                        mWallClock, Duration.ofNanos(delta));
            }
        }
    } // end of onEvent(PerformanceEvent)

    //
    // end of Event Methods.
    //-----------------------------------------------------------
} // end of class ReplyAgent
