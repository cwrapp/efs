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

import org.agrona.DirectBuffer;

/**
 * Base class for efs input and output buffers.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public abstract class EfsBuffer
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * {@code false} values are encoded as {@value}.
     */
    protected static final byte ENCODED_FALSE = (byte) 0;

    /**
     * {@code true} values are encoded as {@value}.
     */
    protected static final byte ENCODED_TRUE = (byte) 1;

    //
    // Exception messages.
    //

    /**
     * An offset &lt; zero results in an
     * {@code IllegalArgumentException} with message {@value}.
     */
    public static final String NEGATIVE_OFFSET = "offset < zero";

    /**
     * A {@code null} buffer results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_BUFFER = "buffer is null";

    /**
     * Attempting to read from a buffer that is unreadable
     * results in an {@code IllegalStateException} with message
     * {@value}.
     */
    public static final String NOT_READABLE =
        "buffer is not readable";

    /**
     * Attempting to read from a buffer that is read-only
     * results in an {@code IllegalStateException} with message
     * {@value}.
     */
    public static final String NOT_WRITEABLE =
        "buffer is not writeable";

    /**
     * Passing in a {@code null} array results in a
     * {@code NullPointerException} with reason {@value}.
     */
    public static final String NULL_ARRAY = "array is null";

    /**
     * Passing in an array offset &lt; zero results in an
     * {@code IllegalArgumentException} with reason {@value}.
     */
    public static final String INVALID_OFFSET =
        "offset %,d outside range [%,d, %,d]";

    /**
     * Passing in an array offset &ge; array length results in an
     * {@code IllegalArgumentException} with reason {@value}.
     */
    public static final String OFFSET_TOO_LARGE =
        "offset >= length";

    /**
     * Passing in an orray length &lt; zero results in an
     * {@code IllegalArgumentException} with reason {@value}.
     */
    public static final String NEGATIVE_LENGTH = "length < 0";

    /**
     * Passing in an array offset and length &gt; array length
     * results in an {@code IllegalArgumentException} with reason
     * {@value}.
     */
    public static final String LENGTH_TOO_LARGE =
        "length > array length";

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Initial offset is considered the minimum offset.
     */
    protected final int mMinOffset;

    /**
     * Total number of bytes available in buffer.
     */
    protected final int mLength;

    /**
     * Maximum allowed offset equal to
     * {@code (initial offset + length) - 1)};
     */
    protected final int mMaxOffset;

    /**
     * Current offset into buffer.
     */
    protected int mOffset;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new wrapper around given buffer with initial
     * offset.
     * @param offset initial offset into buffer.
     * @param length number of available bytes in buffer.
     */
    protected EfsBuffer(final int offset,
                        final int length)
    {
        mMinOffset = offset;
        mLength = length;

        final int maxOffset = ((offset + length) - 1);
        mMaxOffset = (maxOffset < 0 ? 0 : maxOffset);

        mOffset = offset;
    } // end of EfsBuffer(int, int)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Abstract Method Declarations.
    //

    /**
     * Returns encapsulated Aeron buffer.
     * @return encapsulated Aeron buffer.
     */
    public abstract DirectBuffer buffer();

    //
    // end of Abstract Method Declarations.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns wrapped buffer's capacity in bytes.
     * @return wrapped buffer capacity.
     */
    public final int bufferCapacity()
    {
        return (mLength);
    } // end of bufferCapacity()

    /**
     * Returns current offset into aeron buffer.
     * @return aeron buffer offset.
     */
    public final int offset()
    {
        return (mOffset);
    } // end of offset()

    /**
     * Returns minimum allowed offset. Calls to
     * {@link #offset(int)} must pass in a value &ge; this
     * minimum offset. This is also the initial buffer offset.
     * @return minimum allowed offset.
     */
    public final int minOffset()
    {
        return (mMinOffset);
    } // end of minOffset()

    /**
     * Returns maximum allowed offset. Calls to
     * {@link #offset(int)} must pass in a value &le; this
     * maximum offset. This value is
     * {@code ((initial offset + length) - 1)}.
     * @return maximum allowed offset.
     */
    public final int maxOffset()
    {
        return (mMaxOffset);
    } // end of maxOffset()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Set Methods.
    //

    /**
     * Sets offset into underlying buffer to given value,
     * returning the current offset.
     * @param offset buffer offset set to this value.
     * @return buffer offset prior to update.
     * @throws IllegalArgumentException
     * if {@code offset} is either &lt; {@link #minOffset()} or
     * &gt; {@link #maxOffset()}.
     */
    public final int offset(final int offset)
    {
        final int retval;

        if (offset < mMinOffset || offset > mMaxOffset)
        {
            throw (
                new IllegalArgumentException(
                    String.format(
                        INVALID_OFFSET,
                        offset,
                        mMinOffset,
                        mMaxOffset)));
        }

        retval = mOffset;
        mOffset = offset;

        return (retval);
    } // end of offset(int)

    //
    // end of Set Methods.
    //-----------------------------------------------------------
} // end of class EfsBuffer
