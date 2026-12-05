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

/**
 * Encodes, decodes array contain T type elements. Unlike other
 * codecs, {@link ArrayCodec#getCodec(Class, ICodec)} returns
 * a new {@code ArrayCodec} instance for array subtype and
 * subtype codec.
 *
 * @param <T> array subtype.
 * @param <C> subtype codec.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public class ArrayCodec<T, C extends ICodec<T>>
    implements ICodec<T[]>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Array size is limited to {@value}.
     */
    public static final int MAX_ARRAY_SIZE = 1_024;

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
     * If decoded array size is &lt; zero, then an
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String NEGATIVE_SIZE =
       "decoded size < zero";

    /**
     * If array length is &gt; {@link #MAX_ARRAY_SIZE}, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String ARRAY_TOO_BIG =
        "array size > " + MAX_ARRAY_SIZE;

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * The list consists of this data type.
     */
    private final Class<T> mSubType;

    /**
     * Codec used to encode, decode subtype.
     */
    private final C mSubTypeCodec;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new array codec instance for given subtype and
     * its codec.
     */
    private ArrayCodec(final Class<T> subType,
                       final C subTypeCodec)
    {
        mSubType = subType;
        mSubTypeCodec = subTypeCodec;
    } // end of ArrayCodec(Class, C)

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
        return (mSubType.arrayType());
    } // end of encodedClass()

    /**
     * Returns an array of configured type from given buffer.
     * @param buffer contains encoded array.
     * @return array extracted from {@code buffer}.
     * @throws DecodeException
     * if encode array size exceeds {@link #MAX_ARRAY_SIZE}.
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

        if (size > MAX_ARRAY_SIZE)
        {
            throw (
                new DecodeException(
                    String.format(
                        "encoded array size %,d > %,d",
                        size,
                        MAX_ARRAY_SIZE)));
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
     * Encodes array elements to given buffer, returning
     * {@code buffer}.
     * @param value encode this array.
     * @param buffer encode to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if {@code value.length} &gt; {@link #MAX_ARRAY_SIZE} or
     * array exceeds {@code buffer} capacity.
     */
    @Override
    public EfsOutputBuffer encode(final T[] value,
                                  final EfsOutputBuffer buffer)
    {
        final int size = value.length;
        int index;

        if (size > MAX_ARRAY_SIZE)
        {
            throw (new EncodeException(ARRAY_TOO_BIG));
        }

        try
        {
            buffer.putInt(size);
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("Array encode failed", jex));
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
     * Returns new array codec for given array subtype and
     * subtype codec.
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
        Objects.requireNonNull(subtype, NULL_SUBTYPE);
        Objects.requireNonNull(subtypeCodec, NULL_SUBTYPE_CODEC);

        return (new ArrayCodec<>(subtype, subtypeCodec));
    } // end of getCodec(Class, C)

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ArrayCodec
