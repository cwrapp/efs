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
import org.agrona.DirectBuffer;
import org.efs.net.exception.DecodeException;

/**
 * Reads primitive values and byte arrays from an Aeron
 * {@link DirectBuffer}. The wrapper maintains a current offset
 * that advances as values are read, allowing sequential decoding
 * of data encoded in the same buffer.
 * <p>
 * Instances are created with
 * {@link #wrap(int, int, DirectBuffer)}. They are read-only;
 * attempting to write through this wrapper is not supported.
 * </p>
 * <p>
 * <strong>Note:</strong> this {@code EfsInputBuffer} does
 * <em>not</em> perform bounds checking when extracting values
 * from an {@code DirectBuffer}. Rather, it depends on
 * bounds checking provided by Aeron {@code DirectBuffer}.
 * </p>
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsInputBuffer
    extends EfsBuffer
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Extract values from this aeron read-only
     * {@code DirectBuffer}.
     */
    private final DirectBuffer mBuffer;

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
     * @param length buffer contains this many readable bytes.
     * @param buffer wrap this aeron read-only buffer.
     */
    private EfsInputBuffer(final int offset,
                           final int length,
                           final DirectBuffer buffer)
    {
        super (offset, length);

        mBuffer = buffer;
    } // end of EfsInputBuffer()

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
    public DirectBuffer buffer()
    {
        return (mBuffer);
    } // end of buffer()

    //
    // end of Abstract Method Implementations.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code boolean} value at current offset, advancing
     * offset by one byte.
     * @return boolean value read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public boolean getBoolean()
    {
        validateOffset(Byte.BYTES);

        return (getByte() == ENCODED_TRUE);
    } // end of getBoolean()

    /**
     * Returns {@code byte} value at current offset, advancing
     * offset by one byte.
     * @return byte read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public byte getByte()
    {
        final byte retval;

        validateOffset(Byte.BYTES);

        retval = mBuffer.getByte(mOffset);
        mOffset += Byte.BYTES;

        return (retval);
    } // end of getByte()

    /**
     * Reads in bytes from buffer to given {@code byte} array
     * using array offset of zero and array length as number of
     * read bytes.
     * @param dst place read bytes into this array.
     * @return {@code this EfsBuffer} instance to allow for
     * method chaining.
     * @throws NullPointerException
     * if {@code dst} is {@code null}.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public EfsBuffer getBytes(final byte[] dst)
    {
        final int length;

        Objects.requireNonNull(dst, NULL_ARRAY);

        length = dst.length;
        validateOffset(length);

        return (getBytes(dst, 0, length));
    } // end of getBytes(byte[])

    /**
     * Reads in bytes from buffer to given {@code byte} array
     * using given array offset and length.
     * @param dst read bytes into this array.
     * @param offset offset into given byte array.
     * @param length read this many bytes.
     * @return {@code this EfsBuffer} instance to allow for
     * method chaining.
     * @throws NullPointerException
     * if {@code dst} is {@code null}.
     * @throws IllegalArgumentException
     * if:
     * <ul>
     *   <li>
     *     {@code offset} &lt; zero,
     *   </li>
     *   <li>
     *     {@code offset} &ge; {@code dst.length},
     *   </li>
     *   <li>
     *     {@code length} &lt; zero, or
     *   </li>
     *   <li>
     *     {@code offset + length} &gt; {@code dst.length}.
     *   </li>
     * </ul>
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public EfsBuffer getBytes(final byte[] dst,
                              final int offset,
                              final int length)
    {
        Objects.requireNonNull(dst, NULL_ARRAY);

        if (offset < 0)
        {
            throw (
                new IllegalArgumentException(NEGATIVE_OFFSET));
        }

        if (offset > dst.length)
        {
            throw (
                new IllegalArgumentException(OFFSET_TOO_LARGE));
        }

        if (length < 0)
        {
            throw (
                new IllegalArgumentException(NEGATIVE_LENGTH));
        }

        if ((offset + length) > dst.length)
        {
            throw (
                new IllegalArgumentException(LENGTH_TOO_LARGE));
        }

        validateOffset(length);

        mBuffer.getBytes(mOffset, dst, offset, length);
        mOffset += length;

        return (this);
    } // end of getByte(byte[], int, int)

    /**
     * Returns {@code char} value at current offset, advancing
     * offset by char length in bytes.
     * @return {@code char} read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public char getChar()
    {
        final char retval;

        validateOffset(Character.BYTES);

        retval = mBuffer.getChar(mOffset);
        mOffset += Character.BYTES;

        return (retval);
    } // end of getChar()

    /**
     * Returns {@code double} value at current offset, advancing
     * offset by double length in bytes.
     * @return {@code double} read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public double getDouble()
    {
        final double retval;

        validateOffset(Double.BYTES);

        retval = mBuffer.getDouble(mOffset);
        mOffset += Double.BYTES;

        return (retval);
    } // end of getDouble()

    /**
     * Returns {@code float} value at current offset, advancing
     * offset by float length in bytes.
     * @return {@code double} read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public float getFloat()
    {
        final float retval;

        validateOffset(Float.BYTES);

        retval = mBuffer.getFloat(mOffset);
        mOffset += Float.BYTES;

        return (retval);
    } // end of getFloat()

    /**
     * Returns {@code int} value at current offset, advancing
     * offset by integer length in bytes.
     * @return {@code double} read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public int getInt()
    {
        final int retval;

        validateOffset(Integer.BYTES);

        retval = mBuffer.getInt(mOffset);
        mOffset += Integer.BYTES;

        return (retval);
    } // end of getInt()

    /**
     * Returns {@code long} value at current offset, advancing
     * offset by long length in bytes.
     * @return {@code double} read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public long getLong()
    {
        final long retval;

        validateOffset(Long.BYTES);

        retval = mBuffer.getLong(mOffset);
        mOffset += Long.BYTES;

        return (retval);
    } // end of getLong()

    /**
     * Returns {@code short} value at current offset, advancing
     * offset by short length in bytes.
     * @return {@code double} read from buffer.
     * @throws DecodeException
     * if extract would result in exceeding buffer maximum
     * allowed offset.
     */
    public short getShort()
    {
        final short retval;

        validateOffset(Short.BYTES);

        retval = mBuffer.getShort(mOffset);
        mOffset += Short.BYTES;

        return (retval);
    } // end of getShort()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Validates that request extract length does not cause the
     * offset to go past the maximum offset. If so, a
     * {@link DecodeException.ExtractOutOfBounds} exception
     * is thrown. This method is called-for-effect only.
     * @param extractLength extract request length in bytes.
     * @throws DecodeException
     * if {@code extractLength + mOffset} &gt;
     * {@code mMaxOffset}.
     */
    private void validateOffset(final int extractLength)
    {
        final int finalOffset = (mOffset + extractLength);

        if (finalOffset > (mMaxOffset + 1))
        {
            throw (
                new DecodeException.ExtractOutOfBounds(
                    mOffset, extractLength, mMaxOffset));
        }
    } // end of validateOffset(int)

    /**
     * Returns a new {@code EfsInputBuffer} wrapping given aeron
     * read-only buffer and specified offset.
     * @param offset initial offset into buffer.
     * @param length buffer contains this many readable bytes.
     * @param buffer wrap this aeron read-only buffer.
     * @return new {@code EfsInputBuffer} wrapping
     * {@code buffer}.
     * @throws NullPointerException
     * if {@code buffer} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code offset} or {@code length} &lt; zero.
     */
    public static EfsInputBuffer wrap(final int offset,
                                      final int length,
                                      final DirectBuffer buffer)
    {
        Objects.requireNonNull(buffer, NULL_BUFFER);

        if (offset < 0)
        {
            throw (new IllegalArgumentException(NEGATIVE_OFFSET));
        }

        if (length < 0)
        {
            throw (
                new IllegalArgumentException(NEGATIVE_LENGTH));
        }

        return (new EfsInputBuffer(offset, length, buffer));
    } // end of wrap(int, int, DirectBuffer)
} // end of class EfsInputBuffer
