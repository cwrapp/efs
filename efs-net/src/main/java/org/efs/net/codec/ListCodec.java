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

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Objects;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes list containing {@code T} type elements.
 * Unlike other codecs,
 * {@link ListCodec#getCodec(ICodec)} and
 * {@link ListCodec#getCodec(ICodec, int)} return a new
 * {@code ListCodec} instance for subtype codec and maximum
 * allowed list size.
 * <p>
 * This codec only supports an homogenous list. That is, all
 * elements are the same subtype and these elements may be
 * encoded using the subtype codec. An list of type
 * {@code List<Object>} is discouraged as it is difficult to
 * implement and error-prone.
 * </p>
 *
 * @param <T> list subtype.
 * @param <C> subtype codec.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ListCodec<T, C extends ICodec<T>>
    implements ICodec<List<T>>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * List size is limited to {@value} by default.
     */
    public static final int DEFAULT_MAX_LIST_SIZE = 1_024;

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
     * If a maximum allowed list size argument is &le; zero,
     * then a {@code IllegalArgumentException} is thrown with
     * message {@value}.
     */
    public static final String INVALID_MAX_LIST_SIZE =
        "maxArraySize <= zero";

    /**
     * If decoded list size is &lt; zero, then an
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String NEGATIVE_SIZE =
       "decoded size < zero";

    /**
     * If list length is &gt; maximum allowed size, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String LIST_TOO_BIG =
        "list size > %,d";

    //-----------------------------------------------------------
    // Statics.
    //

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Codec used to encode, decode subtype.
     */
    private final C mSubTypeCodec;

    /**
     * This codec handle lists that contains at most this many
     * elements.
     */
    private final int mMaxListSize;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new list codec instance for given subtype, its
     * codec, and maximum allowed list size.
     * @param subTypeCodec codec used to encode, decode list
     * elements.
     * @param maxListSize codes accepts lists that are at
     * most this many elements.
     */
    private ListCodec(final C subTypeCodec,
                      final int maxListSize)
    {
        mSubTypeCodec = subTypeCodec;
        mMaxListSize = maxListSize;
    } // end of ListCodec(C, int)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Return an <em>immutable</em> list containing elements
     * of the configured type decoded from given buffer.
     * @param buffer contains encode list.
     * @return list extracted from {@code buffer}.
     * @throws DecodeException
     * if encoded list size is either &lt; zero, exceeds maximum
     * allowed list size, or a list element decode fails.
     */
    @Override
    public List<T> decode(final EfsInputBuffer buffer)
    {
        final int size;
        int index;
        final ImmutableList.Builder<T> builder;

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

        if (size > mMaxListSize)
        {
            throw (
                new DecodeException(
                    String.format(
                        "encoded list size %,d > %,d",
                        size,
                        mMaxListSize)));
        }

        builder = ImmutableList.builder();

        for (index = 0; index < size; ++index)
        {
            builder.add(mSubTypeCodec.decode(buffer));
        }

        return (builder.build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (List.class);
    } // end of encodedClass()

    /**
     * Encode list elements to given buffer, returning
     * {@code buffer}.
     * @param value encode this list.
     * @param buffer encode to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if {@code value.size()} &gt; maximum allowed list size,
     * list exceeds {@code buffer} capacity, or an element
     * encode fails.
     */
    @Override
    public EfsOutputBuffer encode(final List<T> value,
                                  final EfsOutputBuffer buffer)
    {
        final int size = value.size();

        if (size > mMaxListSize)
        {
            throw (
                new EncodeException(
                    String.format(LIST_TOO_BIG, mMaxListSize)));
        }

        try
        {
            buffer.putInt(size);
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(
                    "list size encode failed", jex));
        }

        value.forEach(t -> mSubTypeCodec.encode(t, buffer));

        return (buffer);
    } // end of encode(List, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns new list codec for given array subtype, subtype
     * codec, and
     * {@link #DEFAULT_MAX_LIST_SIZE default maximum list size}.
     * @param <T> list elements are of this type.
     * @param <C> codec used to encode, decode elements.
     * @param subtypeCodec list element codec.
     * @return new list codec for given subtype and codec.
     * @throws NullPointerException
     * if either {@code subtype} or {@code subtypeCodec} is
     * {@code null}.
     */
    @SuppressWarnings ("unchecked")
    public static <T, C extends ICodec<T>> ListCodec<T, C> getCodec(final C subtypeCodec)
    {
        return (getCodec(subtypeCodec, DEFAULT_MAX_LIST_SIZE));
    } // end of getCodec(C)

    /**
     * Returns new list codec for given array subtype, subtype
     * codec, and maximum allowed list size.
     * @param <T> array elements are of this type.
     * @param <C> codec used to encode, decode elements.
     * @param subtypeCodec array element codec.
     * @param maxListSize maximum allowed list size.
     * @return new list codec for given subtype, codec, and
     * maximum allowed size.
     * @throws NullPointerException
     * if {@code subtypeCodec} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code maxListSize} &le; zero.
     */
    public static <T, C extends ICodec<T>> ListCodec<T, C> getCodec(final C subtypeCodec,
                                                                    final int maxListSize)
    {
        Objects.requireNonNull(subtypeCodec, NULL_SUBTYPE_CODEC);

        if (maxListSize <= 0)
        {
            throw (
                new IllegalArgumentException(
                    INVALID_MAX_LIST_SIZE));
        }

        return (new ListCodec<>(subtypeCodec, maxListSize));
    } // end of getCodec(C, int)

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ListCodec
