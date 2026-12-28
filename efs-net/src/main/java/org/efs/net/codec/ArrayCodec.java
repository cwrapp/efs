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

package org.efs.net.codec;

import java.lang.reflect.Array;
import java.util.Objects;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes array containing {@code T} type elements.
 * Unlike other codecs,
 * {@link ArrayCodec#getCodec(Class, ICodec)} and
 * {@link ArrayCodec#getCodec(Class, ICodec, int)} return a new
 * {@code ArrayCodec} instance for array subtype, subtype codec,
 * and maximum allowed array size.
 * <p>
 * This codec only supports an homogenous array. That is, all
 * elements are the same subtype and these elements may be
 * encoded using the subtype codec. An array of type
 * {@code Object[]} is discouraged as it is difficult to
 * implement and error-prone.
 * </p>
 *
 * @param <T> array subtype.
 * @param <C> subtype codec.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ArrayCodec<T, C extends ICodec<T>>
    implements ICodec<T[]>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Array size is limited to {@value} by default.
     */
    public static final int DEFAULT_MAX_ARRAY_SIZE = 1_024;

    //
    // Exception messages.
    //

    /**
     * If a null subtype argument is passed, then a
     * {@code NullPointerException} is thrown with message
     * {@value}.
     */
    public static final String NULL_SUBTYPE = "subtype is null";

    /**
     * If a null subtype codec argument is passed, then a
     * {@code NullPointerException} is thrown with message
     * {@value}.
     */
    public static final String NULL_SUBTYPE_CODEC =
        "subtypeCodec is null";

    /**
     * If {@code info} argument is {@code null}, then a
     * {@code NullPointerException} is thrown with message
     * {@value}.
     */
    public static final String NULL_INFO = "info is null";

    /**
     * If a maximum allowed array size argument is &le; zero,
     * then a {@code IllegalArgumentException} is thrown with
     * message {@value}.
     */
    public static final String INVALID_MAX_ARRAY_SIZE =
        "maxArraySize <= zero";

    /**
     * If decoded array size is &lt; zero, then an
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String NEGATIVE_SIZE =
       "decoded size < zero";

    /**
     * If array length is &gt; maximum allowed size, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String ARRAY_TOO_BIG =
        "array size > %,d";

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Array consists of this data type.
     */
    private final Class<T> mSubType;

    /**
     * Codec used to encode, decode subtype.
     */
    private final C mSubTypeCodec;

    /**
     * This codec handle arrays that contains at most this many
     * elements.
     */
    private final int mMaxArraySize;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new array codec instance for given subtype, its
     * codec, and maximum allowed array size.
     * @param subType array contains elements of this type.
     * @param subTypeCodec codec used to encode, decode array
     * elements.
     * @param maxArraySize codec accepts arrays that are at
     * most this many elements.
     */
    private ArrayCodec(final Class<T> subType,
                       final C subTypeCodec,
                       final int maxArraySize)
    {
        mSubType = subType;
        mSubTypeCodec = subTypeCodec;
        mMaxArraySize = maxArraySize;
    } // end of ArrayCodec(Class, C, int)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns an array of configured type from given buffer.
     * @param buffer contains encoded array.
     * @return array extracted from {@code buffer}.
     * @throws DecodeException
     * if encoded array size is either &lt; zero, exceeds
     * maximum allowed array size, or an array element decode
     * fails.
     */
    @SuppressWarnings (value = "unchecked")
    @Override
    public T[] decode(final EfsInputBuffer buffer)
    {
        final int size;
        int index;
        final T[] retval;

        try
        {
            size = buffer.getInt();
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException("Array decode failed", jex));
        }

        if (size < 0)
        {
            throw (new DecodeException(NEGATIVE_SIZE));
        }

        if (size > mMaxArraySize)
        {
            throw (
                new DecodeException(
                    String.format(
                        "encoded array size %,d > %,d",
                        size,
                        mMaxArraySize)));
        }

        retval = (T[]) Array.newInstance(mSubType, size);

        for (index = 0; index < size; ++index)
        {
            Array.set(retval,
                      index,
                      mSubTypeCodec.decode(buffer));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (mSubType.arrayType());
    } // end of encodedClass()

    /**
     * Encodes array elements to given buffer, returning
     * {@code buffer}.
     * @param value encode this array.
     * @param buffer encode to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if {@code value.length} &gt; maximum allowed array size,
     * array exceeds {@code buffer} capacity, or an element
     * encode fails.
     */
    @Override
    public EfsOutputBuffer encode(final T[] value,
                                  final EfsOutputBuffer buffer)
    {
        final int size = value.length;
        int index;

        if (size > mMaxArraySize)
        {
            throw (
                new EncodeException(
                    String.format(
                        ARRAY_TOO_BIG, mMaxArraySize)));
        }

        try
        {
            buffer.putInt(size);
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(
                    "array size encode failed", jex));
        }

        for (index = 0; index < size; ++index)
        {
            mSubTypeCodec.encode(value[index], buffer);
        }

        return (buffer);
    } // end of encode(T[], EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns new array codec for given array subtype, subtype
     * codec, and
     * {@link #DEFAULT_MAX_ARRAY_SIZE default maximum array size}.
     * @param <T> array elements are of this type.
     * @param <C> codec used to encode, decode elements.
     * @param subtype array element class.
     * @param subtypeCodec array element codec.
     * @return new array codec for given subtype and codec.
     * @throws NullPointerException
     * if either {@code subtype} or {@code subtypeCodec} is
     * {@code null}.
     */
    @SuppressWarnings ("unchecked")
    public static <T, C extends ICodec<T>> ArrayCodec<T, C> getCodec(final Class<T> subtype,
                                                                     final C subtypeCodec)
    {
        return (getCodec(subtype,
                         subtypeCodec,
                         DEFAULT_MAX_ARRAY_SIZE));
    } // end of getCodec(Class, C)

    /**
     * Returns new array codec for given array subtype, subtype
     * codec, and maximum allowed array size.
     * @param <T> array elements are of this type.
     * @param <C> codec used to encode, decode elements.
     * @param subtype array element class.
     * @param subtypeCodec array element codec.
     * @param maxArraySize maximum allowed array size.
     * @return new array codec for given subtype, codec, and
     * maximum allowed size.
     * @throws NullPointerException
     * if either {@code subtype} or {@code subtypeCodec} is
     * {@code null}.
     * @throws IllegalArgumentException
     * if {@code maxArraySize} &le; zero.
     */
    public static <T, C extends ICodec<T>> ArrayCodec<T, C> getCodec(final Class<T> subtype,
                                                                     final C subtypeCodec,
                                                                     final int maxArraySize)
    {
        Objects.requireNonNull(subtype, NULL_SUBTYPE);
        Objects.requireNonNull(subtypeCodec, NULL_SUBTYPE_CODEC);

        if (maxArraySize <= 0)
        {
            throw (
                new IllegalArgumentException(
                    INVALID_MAX_ARRAY_SIZE));
        }

        return (
            new ArrayCodec<>(
                subtype, subtypeCodec, maxArraySize));
    } // end of getCodec(Class, C, int)

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ArrayCodec
