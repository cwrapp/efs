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

package org.efs.net;

import java.util.Objects;
import net.sf.eBus.util.MultiKey2;

/**
 * An encoded header precedes all encoded efs events and contains
 * the unique event identifier and version.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsEventHeader
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    //
    // Exception messages.
    //

    /**
     * If event identifier is &le; zero, this result in an
     * {@code IllegalArgumentException} with message {@value}.
     */
    public static final String INVALID_EVENT_ID =
        "eventId <= zero";

    /**
     * If event version is &le; zero, this result in an
     * {@code IllegalArgumentException} with message {@value}.
     */
    public static final String INVALID_EVENT_VERSION =
        "eventVersion <= zero";

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Event identifier for event object in message body.
     */
    private final long mEventId;

    /**
     * Event version for event object in message body.
     */
    private final long mEventVersion;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new efs header for given event identifier and
     * version.
     * @param eventId event identifier.
     * @param eventVersion event version.
     * @throws IllegalArgumentException
     * if either {@code eventId} or {@code eventVersion} is &le;
     * zero.
     */
    public EfsEventHeader(final long eventId,
                          final long eventVersion)
    {
        if (eventId <= 0L)
        {
            throw (
                new IllegalArgumentException(INVALID_EVENT_ID));
        }

        if (eventVersion <= 0L)
        {
            throw (
                new IllegalArgumentException(
                    INVALID_EVENT_VERSION));
        }

        mEventId = eventId;
        mEventVersion = eventVersion;
    } // end of EfsEventHeader(long, long)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    @Override
    public boolean equals(final Object o)
    {
        boolean retcode = (this == o);

        if (!retcode && o instanceof EfsEventHeader)
        {
            final EfsEventHeader header = (EfsEventHeader) o;

            retcode = (mEventId == header.mEventId &&
                       mEventVersion == header.mEventVersion);
        }

        return (retcode);
    } // end of equals(Object)

    @Override
    public int hashCode()
    {
        return (Objects.hash(mEventId, mEventVersion));
    } // end of hashCode()

    @Override
    public String toString()
    {
        return (
            String.format(
                "[id=%d, version=0x%x]", mEventId, mEventVersion));
    } // end of toString

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns event identifier.
     * @return event identifier.
     */
    public long getEventId()
    {
        return (mEventId);
    } // end of getEventId()

    /**
     * Returns event version.
     * @return event version.
     */
    public long getEventVersion()
    {
        return (mEventVersion);
    } // end of getEventVersion()

    /**
     * Returns codec key based on event identifier and version.
     * @return event identifier and version key.
     */
    public MultiKey2<Long, Long> codecKey()
    {
        return (new MultiKey2<>(mEventId, mEventVersion));
    } // end of eventKey()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class EfsEventHeader
