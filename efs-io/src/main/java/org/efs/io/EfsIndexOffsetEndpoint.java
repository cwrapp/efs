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

package org.efs.io;

import java.time.Instant;
import java.util.Objects;
import javax.annotation.concurrent.Immutable;
import net.sf.eBus.util.Validator;

/**
 * An interval endpoint based on relative event index offset.
 * This offset is applied when {@link EfsFile} processes the
 * associated subscription, using the latest row index to
 * determine the actual index values used.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Immutable
public final class EfsIndexOffsetEndpoint
    extends EfsIntervalEndpoint
    implements Comparable<EfsIndexOffsetEndpoint>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Offset into event store. May be &lt;, equal to, or &gt;
     * zero.
     */
    private final long mIndexOffset;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new relative efs event index endpoint based on
     * builder settings.
     * @param builder contains validated index offset.
     */
    private EfsIndexOffsetEndpoint(final Builder builder)
    {
        super (builder);

        mIndexOffset = builder.mIndexOffset;
    } // end of EfsIndexOffsetEndpoint(Builder)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Abstract Method Implementations.
    //

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isFuture(final long nextIndex,
                            final Instant now)
    {
        return (mIndexOffset > 0);
    } // end of isFuture(long, Instant)

    //
    // end of Abstract Method Implementations.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Comparable Interface Implementation.
    //

    /**
     * Returns integer value &lt;, equal to, or &gt; zero if
     * {@code this EfsIndexOffsetEndpoint} is &lt;, equal to, or &gt;
     * given time endpoint argument. Comparison is based on
     * {@link #location() location} first,
     * {@link #indexOffset() ()} second, and {@link #clusivity()}
     * third.
     * @param ep comparison index endpoint.
     * @return integer value &lt;, equal to, or &gt; zero.
     */
    @Override
    public int compareTo(final EfsIndexOffsetEndpoint ep)
    {
        int retval =
            IntervalLocation.compare(mLocation, ep.mLocation);

        if (retval == 0)
        {
            retval = Long.compare(mIndexOffset, ep.mIndexOffset);
        }

        return (retval);
    } // end of compareTo(EfsIndexOffsetEndpoint)

    //
    // end of Comparable Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    /**
     * Returns index offset only as text.
     * @return index offset as text.
     */
    @Override
    public String toString()
    {
        return (String.format("%,d", mIndexOffset));
    } // end of toString()

    /**
     * Returns {@code true} if {@code o} is an
     * {@code EfsIndexOffsetEndpoint} instance with the same index
     * offset, clusivity, and interval location as
     * {@code this EfsIndexOffsetEndpoint} instance.
     * @param o comparison object.
     * @return {@code true} if {@code o} equals
     * {@code this EfsIndexOffsetEndpoint}.
     */
    @Override
    public boolean equals(final Object o)
    {
        boolean retcode = (this == o);

        if (!retcode && o instanceof EfsIndexOffsetEndpoint)
        {
            final EfsIndexOffsetEndpoint ep =
                (EfsIndexOffsetEndpoint) o;

            retcode = (super.equals(ep) &&
                       mIndexOffset == ep.mIndexOffset);
        }

        return (retcode);
    } // end of equals(Object)

    /**
     * Returns a hash value based on endpoint offset, clusivity,
     * and interval location.
     * @return efs index offset endpoint hash code.
     */
    @Override
    public int hashCode()
    {
        return (Objects.hash(super.hashCode(), mIndexOffset));
    } // end of hashCode()

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns relative event row index offset.
     * @return relative index offset.
     */
    public long indexOffset()
    {
        return (mIndexOffset);
    } // end of indexOffset()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Returns a new {@code EfsIndexOffsetEndpoint} builder instance
     * used to create an {@code EfsIndexOffsetEndpoint} object. It is
     * recommended that a new builder be used for each new
     * {@code EfsIndexOffsetEndpoint} instance and not re-use the same
     * {@code Builder} instance to create multiple intervals.
     * @return interval builder instance.
     */
    public static Builder builder()
    {
        return (new Builder());
    } // end of builder()

//---------------------------------------------------------------
// Inner classes.
//

    /**
     * Builder class for {@link EfsIndexOffsetEndpoint}.
     */
    public static final class Builder
        extends EfsIntervalEndpoint.EndpointBuilder<EfsIndexOffsetEndpoint>
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Event row index offset.
         */
        private long mIndexOffset;

        /**
         * Set to {@code true} when index offset to set.
         */
        private boolean mSetFlag;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private Builder()
        {
            super (EndpointType.INDEX_OFFSET);

            mSetFlag = false;
        } // end of Builder()

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Abstract Method Implementations.
        //

        /**
         * Returns a new {@code EfsIndexOffsetEndpoint} instance based
         * on this builder's settings.
         * @return new {@code EfsIndexOffsetEndpoint} instance.
         */
        @Override
        protected EfsIndexOffsetEndpoint buildImpl()
        {
            return (new EfsIndexOffsetEndpoint(this));
        } // end of buildImpl()

        //
        // end of Abstract Method Implementations.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Set Methods.
        //

        /**
         * Sets index offset to given value and clusivity. Offset
         * may be &lt;, equal to, or &gt; zero. Returns
         * {@code this Builder} instance so that builder method
         * calls can be chained.
         * @param offset event store index offset.
         * @param clusivity index offset clusivity.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code clusivity} is {@code null}.
         */
        public Builder indexOffset(final long offset,
                                   final Clusivity clusivity)
        {
            Objects.requireNonNull(clusivity, CLUSIVITY_NULL);

            mIndexOffset = offset;
            mClusivity = clusivity;

            if (offset < 0L)
            {
                mLocation = IntervalLocation.PAST;
            }
            else if (offset == 0L)
            {
                mLocation = IntervalLocation.NOW;
            }
            else
            {
                mLocation = IntervalLocation.FUTURE;
            }

            mSetFlag = true;

            return (this);
        } // end of indexOffset(long, Clusivity)

        /**
         * Sets index offset to zero with given clusivity.
         * @param clusivity endpoint clusivity.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code clusivity} is {@code null}.
         */
        public Builder now(final Clusivity clusivity)
        {
            Objects.requireNonNull(clusivity, CLUSIVITY_NULL);

            mIndexOffset = 0L;
            mClusivity = clusivity;
            mLocation = IntervalLocation.NOW;

            mSetFlag = true;

            return (this);
        } // end of now(Clusivity)

        /**
         * Sets index offset to {@link Integer#MAX_VALUE},
         * interval location to {@link IntervalLocation#FUTURE},
         * and clusivity to {@link Clusivity#EXCLUSIVE}. This
         * setting can only be used as an ending endpoint since
         * it is always &gt; any other endpoint.
         * @return {@code this Builder} instance so that builder
         * method calls can be chained.
         */
        public Builder endNever()
        {
            mIndexOffset = Long.MAX_VALUE;
            mClusivity = Clusivity.EXCLUSIVE;
            mLocation =  IntervalLocation.FUTURE;

            mSetFlag = true;

            return (this);
        } // end of endNever()

        //
        // end of Set Methods.
        //-------------------------------------------------------

        /**
         * Verifies that index offset is set.
         * @param problems append invalid setting messages to
         * this list.
         * @return {@code problems}.
         */
        @Override
        protected Validator validate(final Validator problems)
        {
            return (super.validate(problems)
                         .requireTrue(mSetFlag,
                                      "indexOffset",
                                      Validator.NOT_SET));
        } // end of validate(Validator)
    } // end of class Builder
} // end of class EfsIndexOffsetEndpoint
