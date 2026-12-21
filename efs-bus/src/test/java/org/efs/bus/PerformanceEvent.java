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

package org.efs.bus;

import jakarta.annotation.Nullable;
import javax.annotation.concurrent.Immutable;
import org.efs.dispatcher.EfsDispatchTarget;
import org.efs.event.IEfsEvent;
import org.efs.event.annotation.EfsEventInfo;

/**
 * Used to measure event dispatch and processing delta within a
 * JVM.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Immutable
@EfsEventInfo(eventId = 2345, eventVersion = 0x000801)
public final class PerformanceEvent
    implements IEfsEvent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Performance event mIndex.
     */
    private final int mIndex;

    /**
     * When event was posted to dispatcher.
     */
    private final long mNanotime;

    /**
     * Used by reply ponger.
     */
    @Nullable private final EfsDispatchTarget<EfsEnvelope<PerformanceEvent>> mReply;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    public PerformanceEvent(final int index,
                            final long nanotime,
                            @Nullable final EfsDispatchTarget<EfsEnvelope<PerformanceEvent>> reply)
    {
        mIndex = index;
        mNanotime = nanotime;
        mReply = reply;
    } // end of PerformanceEvent(int, long, EfsDispatchTarget<>)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    @Override
    public String toString()
    {
        return (String.format("[index=%,d, nanotime=%,d]",
                              mIndex,
                              mNanotime));
    } // end of toString()

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    public int getIndex()
    {
        return (mIndex);
    } // end of getIndex()

    public long getNanotime()
    {
        return (mNanotime);
    } // end of getNanotime()

    @Nullable
    public EfsDispatchTarget<EfsEnvelope<PerformanceEvent>> getReply()
    {
        return (mReply);
    } // end of getReply()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class PerformanceEvent
