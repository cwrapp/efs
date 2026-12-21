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

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes and decodes enum constants using their ordinal values.
 * A codec is cached for each enum class and can be retrieved
 * with {@link #getCodec(Class)}. Decoding an ordinal outside
 * the enum's constants results in an {@link IllegalStateException}.
 *
 * @param <E> encoded, decoded enum type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class EnumCodec<E extends Enum<?>>
    implements ICodec<E>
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
     * When creating an enum codec, a {@code null} enum class
     * results in a {@code NullPointerException} being thrown
     * with message {@value}.
     */
    public static final String NULL_ENUM_CLASS =
        "null enum class";

    /**
     * When decoding an enum value, if ordinal value is either
     * &lt; zero or &gt; maximum ordinal value, then an
     * {@code IllegalStateException} is thrown with message
     * {@value} containing enum name and invalid ordinal value.
     */
    public static final String INVALID_ORDINAL =
        "invalid %s ordinal %,d";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Maps enum class canonical name to its matching codec
     * instance.
     */
    private static final Map<String, EnumCodec<?>> sCodecs =
        new ConcurrentHashMap<>();

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Encoder is for this enum class.
     */
    private final Class<E> mEnumClass;

    /**
     * Enum class name.
     */
    private final String mEnumName;

    /**
     * Enum constant values.
     */
    private final E[] mValues;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton codec.
     * @param enumClass encoder is for this enum class.
     */
    private EnumCodec(final Class<E> enumClass)
    {
        mEnumClass = enumClass;
        mEnumName = enumClass.getName();
        mValues = enumClass.getEnumConstants();
    } // end of EnumCodec(Class)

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
    public E decode(final EfsInputBuffer buffer)
    {
        final int ordinal;

        try
        {
            ordinal = buffer.getInt();
        }
        catch (DecodeException decodex)
        {
            // Catch and re-throw decode exceptions.
            throw (decodex);
        }

        if (ordinal < 0 || ordinal >= mValues.length)
        {
            throw (
                new DecodeException(
                    String.format(
                        INVALID_ORDINAL,
                        mEnumName,
                        ordinal)));
        }

        return (mValues[ordinal]);
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (mEnumClass);
    } // end of encodedClass()

    /**
     * {@inheritDoc}
     */
    @Override
    public EfsOutputBuffer encode(final E value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putInt(value.ordinal());
        }
        catch (Exception jex)
        {
            throw (new EncodeException("enum encode failed"));
        }

        return (buffer);
    } // end of encode(E, EfsBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code EnumCodec} instance for given enum class.
     * @param <E> enum type
     * @param enumClass enum class.
     * @return enum codec for given class.
     * @throws NullPointerException
     * if {@code clazz} is {@code null}.
     */
    @SuppressWarnings ("unchecked")
    public static <E extends Enum<?>> EnumCodec<E> getCodec(final Class<E> enumClass)
    {
        Objects.requireNonNull(enumClass, NULL_ENUM_CLASS);

        final String className = enumClass.getCanonicalName();

        return (
            (EnumCodec<E>) sCodecs.computeIfAbsent(
                className, t -> new EnumCodec<>(enumClass)));
    } // end of getCodec(Class)

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class EnumCodec
