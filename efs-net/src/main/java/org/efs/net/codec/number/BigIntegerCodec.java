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

package org.efs.net.codec.number;

import java.math.BigInteger;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.DecodeException;
import org.efs.net.codec.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Responsible for encoding, decoding {@code BigInteger}
 * instances.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class BigIntegerCodec
    implements ICodec<BigInteger>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * A {@code BigInteger byte[]} size is limited to {@value}.
     */
    public static final int MAX_VALUE_SIZE = 1_024;

    //
    // Exception messages.
    //

    /**
     * If decoded byte array size is &lt; zero, then an
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String NEGATIVE_SIZE =
       "decoded size < zero";

    /**
     * If {@code BigInteger byte[]} length is &gt;
     * {@link #MAX_VALUE_SIZE}, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String SIZE_TOO_BIG =
        "BigInteger value byte array size %,d exceeds maximum allowed size %,d";

    /**
     * If a buffer underflow occurs, then a
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String DECODE_FAILED =
        "BigInteger decode failed";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code BigInteger} codec.
     */
    private static final BigIntegerCodec sCodec =
        new BigIntegerCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private BigIntegerCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (BigInteger.class);
    } // end of encodedClass()

    /**
     * Returns a {@code BigInteger} instance decoded from buffer.
     * @param buffer contains encoded {@code BigInteger}
     * instance.
     * @return decoded {@code BigInteger} instance.
     * @throws DecodeException
     * if encode {@code BigInteger} size exceeds maximum allowed
     * {@link #MAX_VALUE_SIZE}.
     */
    @Override
    public BigInteger decode(final EfsInputBuffer buffer)
    {
        final int size;
        final BigInteger retval;

        try
        {
            size = buffer.getInt();
        }
        catch (Exception jex)
        {
            throw (new DecodeException(DECODE_FAILED, jex));
        }

        if (size < 0)
        {
            throw (new DecodeException(NEGATIVE_SIZE));
        }

        if (size > MAX_VALUE_SIZE)
        {
            throw (
                new DecodeException(
                    String.format(SIZE_TOO_BIG,
                            size,
                            MAX_VALUE_SIZE)));
        }

        try
        {
            final byte[] dst = new byte[size];

            buffer.getBytes(dst);
            retval = new BigInteger(dst);
        }
        catch (Exception jex)
        {
            throw (new DecodeException(DECODE_FAILED, jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes given {@code BigInteger} value to buffer.
     * @param value encode this value.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}
     * @throws EncodeException
     * if {@link BigInteger#toByteArray()} returns an array with
     * a length &gt; {@link #MAX_VALUE_SIZE} or encoding
     * exceeds {@code buffer} capacity.
     */
    @Override
    public EfsOutputBuffer encode(final BigInteger value,
                                  final EfsOutputBuffer buffer)
    {
        final byte[] src = value.toByteArray();

        if (src.length > MAX_VALUE_SIZE)
        {
            throw (
                new EncodeException(
                    String.format(SIZE_TOO_BIG,
                                  src.length,
                                  MAX_VALUE_SIZE)));
        }

        try
        {
            buffer.putInt(src.length).putBytes(src);
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("BigInteger encode failed"));
        }

        return (buffer);
    } // end of encode(BigInteger, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code BigInteger} singleton codec.
     * @return {@code BigInteger} singleton codec.
     */
    public static BigIntegerCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class BigIntegerCodec
