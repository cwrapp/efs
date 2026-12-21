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

import java.util.concurrent.CountDownLatch;
import org.efs.event.IEfsEvent;

/**
 * Event used to close an {@code EfsFile} on dispatcher thread.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class CloseInternalEvent
    implements IEfsEvent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Decrement this signal when efs file close completes
     * (successfully or not).
     */
    private final CountDownLatch mDoneSignal;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new internal close event.
     * @param doneSignal count down latch used to signal when
     * file closure is complete.
     */
    @SuppressWarnings({"java:S1186"})
    public CloseInternalEvent(final CountDownLatch doneSignal)
    {
        mDoneSignal = doneSignal;
    } // end of CloseInternalEvent(CountDownLatch)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns file close completed signal.
     * @return file close completed signal.
     */
    public CountDownLatch doneSignal()
    {
        return (mDoneSignal);
    } // end of doneSignal()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class CloseInternalEvent
