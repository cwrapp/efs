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
import org.agrona.MutableDirectBuffer;

/**
 * Writes primitive values and byte arrays to an Aeron
 * {@link MutableDirectBuffer}. The wrapper maintains a current
 * offset that advances as values are written, allowing
 * sequential encoding of data into the same buffer.
 * <p>
 * Instances are created with
 * {@link #wrap(int, MutableDirectBuffer)}. They are write-only;
 * attempting to read through this wrapper is not supported.
 * </p>
 * <p>
 * <strong>Note:</strong> this {@code EfsOutputBuffer} does
 * <em>not</em> perform bounds checking when extracting values
 * from an {@code MutableDirectBuffer}. Rather, it depends on
 * bounds checking provided by Aeron {@code MutableDirectBuffer}.
 * </p>
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsOutputBuffer
    extends EfsBuffer
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Extract values from this aeron writeable
     * {@code MutableDirectBuffer}.
     */
    private final MutableDirectBuffer mBuffer;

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
     * @param buffer wrap this aeron writeable buffer.
     */
    private EfsOutputBuffer(final int offset,
                            final MutableDirectBuffer buffer)
    {
        super (offset, (buffer.capacity() - offset));

        mBuffer = buffer;
    } // end of EfsOutputBuffer(int, MutableDirectBuffer)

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
    // Put Methods.
    //

    /**
     * Writes {@code boolean} value to current offset, advancing
     * offset by one byte.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putBoolean(final boolean value)
    {
        return (putByte(value ? ENCODED_TRUE : ENCODED_FALSE));
    } // end of putBoolean(final boolean value)

    /**
     * Writes {@code byte} value to current offset, advancing
     * offset by one byte.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putByte(final byte value)
    {
        mBuffer.putByte(mOffset, value);
        mOffset += Byte.BYTES;

        return (this);
    } // end of putByte(byte)

    /**
     * Writes entire {@code byte} array to underlying buffer at
     * current offset, advancing offset by {@code src.length}.
     * @param src place these bytes into underlying buffer
     * starting at array offset of zero through
     * {@code src.length}.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     * @throws NullPointerException
     * if {@code src} is {@code null}.
     */
    public EfsOutputBuffer putBytes(final byte[] src)
    {
        Objects.requireNonNull(src, NULL_ARRAY);

        return (putBytes(src, 0, src.length));
    } // end of putBytes(byte[])

    /**
     * Writes {@code byte} array to underlying buffer at current
     * offset, advancing offset by {@code length}.
     * @param src place these bytes into underlying buffer
     * starting at array offset through {@code length}.
     * @param offset offset into {@code src} array.
     * @param length write this many bytes.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     * @throws NullPointerException
     * if {@code src} is {@code null}.
     * @throws IllegalArgumentException
     * if:
     * <ul>
     *   <li>
     *     {@code offset} &lt; zero,
     *   </li>
     *   <li>
     *     {@code offset} &ge; {@code src.length},
     *   </li>
     *   <li>
     *     {@code length} &lt; zero, or
     *   </li>
     *   <li>
     *     {@code offset + length} &gt; {@code src.length}.
     *   </li>
     * </ul>
     */
    public EfsOutputBuffer putBytes(final byte[] src,
                              final int offset,
                              final int length)
    {
        Objects.requireNonNull(src, NULL_ARRAY);

        if (offset < 0)
        {
            throw (
                new IllegalArgumentException(NEGATIVE_OFFSET));
        }

        if (offset > src.length)
        {
            throw (
                new IllegalArgumentException(OFFSET_TOO_LARGE));
        }

        if (length < 0)
        {
            throw (
                new IllegalArgumentException(NEGATIVE_LENGTH));
        }

        if ((offset + length) > src.length)
        {
            throw (
                new IllegalArgumentException(LENGTH_TOO_LARGE));
        }

        mBuffer.putBytes(mOffset, src, offset, length);
        mOffset += length;

        return (this);
    } // end of putBytes(byte[], int, int)

    /**
     * Writes {@code char} value to current offset, advancing
     * offset by char length in bytes.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putChar(final char value)
    {
        mBuffer.putChar(mOffset, value);
        mOffset += Character.BYTES;

        return (this);
    } // end of putChar(char)

    /**
     * Writes {@code double} value to current offset, advancing
     * offset by double length in bytes.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putDouble(final double value)
    {
        mBuffer.putDouble(mOffset, value);
        mOffset += Double.BYTES;

        return (this);
    } // end of putDouble(double)

    /**
     * Writes {@code float} value to current offset, advancing
     * offset by float length in bytes.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putFloat(final float value)
    {
        mBuffer.putFloat(mOffset, value);
        mOffset += Float.BYTES;

        return (this);
    } // end of putFloat(float)

    /**
     * Writes {@code int} value to current offset, advancing
     * offset by integer length in bytes.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putInt(final int value)
    {
        mBuffer.putInt(mOffset, value);
        mOffset += Integer.BYTES;

        return (this);
    } // end of putInt(int)

    /**
     * Writes {@code long} value to current offset, advancing
     * offset by long length in bytes.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putLong(final long value)
    {
        mBuffer.putLong(mOffset, value);
        mOffset += Long.BYTES;

        return (this);
    } // end of putLong(long)

    /**
     * Writes {@code short} value to current offset, advancing
     * offset by short length in bytes.
     * @param value write this value to buffer.
     * @return {@code this EfsOutputBuffer} instance to allow for
     * method chaining.
     */
    public EfsOutputBuffer putShort(final short value)
    {
        mBuffer.putShort(mOffset, value);
        mOffset += Short.BYTES;

        return (this);
    } // end of putShort(short)

    //
    // end of Put Methods.
    //-----------------------------------------------------------

    /**
     * Returns a new {@code EfsOutputBuffer} wrapping given aeron
     * writeable buffer and specified offset.
     * @param offset initial offset into buffer.
     * @param buffer wrap this aeron writeable buffer.
     * @return new {@code EfsOutputBuffer} wrapping
     * {@code buffer}.
     * @throws NullPointerException
     * if {@code buffer} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code offset} &lt; zero.
     */
    public static EfsOutputBuffer wrap(final int offset,
                                       final MutableDirectBuffer buffer)
    {
        Objects.requireNonNull(buffer, NULL_BUFFER);

        if (offset < 0)
        {
            throw (new IllegalArgumentException(NEGATIVE_OFFSET));
        }

        if (offset >= buffer.capacity())
        {
            throw (
                new IllegalArgumentException(OFFSET_TOO_LARGE));
        }

        return (new EfsOutputBuffer(offset, buffer));
    } // end of wrap(int, MutableDirectBuffer)
} // end of class EfsOutputBuffer
