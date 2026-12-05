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

import com.google.errorprone.annotations.Immutable;
import java.time.Instant;
import org.efs.event.IEfsEvent;
import org.efs.io.EfsRetrieval;
import org.efs.io.event.RetrievalCompleteEvent.CompletionType;

/**
 * Internal retrieval cancellation event.
 *
 * @param <E> efs event type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Immutable
public final class CancelInternalEvent<E extends IEfsEvent>
    implements IEfsEvent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Request cancellation timestamp.
     */
    private final Instant mCancelTimestamp;

    /**
     * Reason for retrieval completion.
     */
    private final CompletionType mCompletionType;

    /**
     * Canceled event retrieval request.
     */
    private final EfsRetrieval<E> mRequest;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new retrieval cancellation event
     * @param timestamp cancellation timestamp.
     * @param completionType reason for retrieval completion.
     * @param request canceled event retrieval request.
     */
    public CancelInternalEvent(final Instant timestamp,
                               final CompletionType completionType,
                               final EfsRetrieval<E> request)
    {
        mCancelTimestamp = timestamp;
        mCompletionType = completionType;
        mRequest = request;
    } // end of CancelInternalEvent(...)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    @Override
    public String toString()
    {
        return (
            String.format(
                "[timestamp=%s, reason=%s, request=%s]",
                mCancelTimestamp,
                mCompletionType,
                mRequest));
    } // end of toString()

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns event retrieval cancellation timestamp.
     * @return cancellation timestamp.
     */
    public Instant cancelTimestamp()
    {
        return (mCancelTimestamp);
    } // end of cancelTimestamp()

    /**
     * Returns reason for retrieval completion.
     * @return retrieval completion reason.
     */
    public CompletionType completionType()
    {
        return (mCompletionType);
    } // end of completionType()

    /**
     * Returns canceled retrieval request.
     * @return canceled retrieval request.
     */
    public EfsRetrieval<E> request()
    {
        return (mRequest);
    } // end of request()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class CancelInternalEvent
