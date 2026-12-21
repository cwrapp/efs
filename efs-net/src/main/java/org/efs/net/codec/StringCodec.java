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

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.concurrent.ThreadSafe;
import net.sf.eBus.util.MultiKey2;
import org.efs.event.annotation.EfsStringInfo;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes/decodes a {@link String} object using a defined
 * character set. If no character set is specified, then defaults
 * to {@link #DEFAULT_CHARSET}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class StringCodec
    implements ICodec<String>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Default character set used for encoding is
     * {@link StandardCharsets#UTF_8}.
     */
    public static final Charset DEFAULT_CHARSET =
        StandardCharsets.UTF_8;

    /**
     * Default maximum allowed Encoded strings size is {@value}.
     */
    public static final int DEFAULT_MAX_ALLOWED_SIZE = 1_024;

    /**
     * If decoded string size is zero, then this value is
     * returned.
     */
    public static final String EMPTY_STRING = "";

    //
    // Exception messages.
    //

    /**
     * If {@code charset} argument is {@code null}, then a
     * {@code NullPointerException} is thrown with message
     * {@value}.
     */
    public static final String NULL_CHARSET = "charset is null";

    /**
     * If {@code EfsStringInfo.charset()} returns a value which
     * cannot be translated into a {@code Charset}, than an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_CHARSET =
        "%s is not a valid character set";

    /**
     * If {@code maxSize} argument is &le; zero, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_MAX_SIZE =
        "maxSize <= zero";

    /**
     * If decoded string size is &lt; zero, then an
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String NEGATIVE_SIZE =
       "decoded size < zero";

    /**
     * If {@code info} argument is {@code null}, then a
     * {@code NullPointerException} is thrown with message
     * {@value}.
     */
    public static final String NULL_INFO = "info is null";

    /**
     * If a {@code String value.length()} is &gt; maximum allowed
     * length, then a {@code DecodeException} is thrown with
     * message {@value}.
     */
    public static final String STRING_TOO_BIG =
        "encoded size %,d exceeds allowed maximum %,d";

    /**
     * If a string decode failed for any other reason, then a
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String DECODE_FAILED =
        "String decode failed";

    /**
     * If a string decode failed for any other reason, then an
     * {@code EncodeException} is thrown with message {@value}.
     */
    public static final String ENCODE_FAILED =
        "String encode failed";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Maps encoding character set and maximum allowed encoded
     * size to the {@code StringCodec} for that pair.
     */
    private static final Map<MultiKey2<Charset, Integer>, StringCodec> sCodecs =
        new ConcurrentHashMap<>();

    // Class static initialization.
    static
    {
        final MultiKey2<Charset, Integer> key =
            new MultiKey2<>(
                DEFAULT_CHARSET, DEFAULT_MAX_ALLOWED_SIZE);
        final StringCodec codec =
            new StringCodec(
        DEFAULT_CHARSET, DEFAULT_MAX_ALLOWED_SIZE);

        // Create string codec with default settings and place
        // into map.
        sCodecs.put(key, codec);
    } // end of class static initialization.

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Character set used to encode string instance.
     */
    private final Charset mCharset;

    /**
     * Maximum allowed <em>encoded</em> string size allowed.
     * Note that the encoded size may be &gt;
     * {@link String#length()}.
     */
    private final int mMaxAllowedSize;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (String.class);
    } // end of encodedClass()

    /**
     * Private constructor used to create singleton class codec.
     * @param charset character set used to end string instance.
     * @param maxSize
     */
    private StringCodec(final Charset charset,
                        final int maxSize)
    {
        mCharset = charset;
        mMaxAllowedSize = maxSize;
    } // end of String(Charset, int)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // IEfsCode Interface Implementation.
    //

    /**
     * Returns string decoded from buffer contents based on
     * {@link #DEFAULT_CHARSET} character set..
     * @param buffer extract string from this contents.
     * @return string decoded from buffer contents.
     * @throws DecodeException
     * if attempt to decode string instance fails.
     */
    @Override
    public String decode(final EfsInputBuffer buffer)
    {
        final int size = buffer.getInt();
        final String retval;

        if (size < 0)
        {
            throw (new DecodeException(NEGATIVE_SIZE));
        }

        if (size > mMaxAllowedSize)
        {
            throw (
                new DecodeException(
                    String.format(
                        STRING_TOO_BIG, size, mMaxAllowedSize)));
        }

        if (size == 0)
        {
            retval = EMPTY_STRING;
        }
        else
        {
            final byte[] b = new byte[size];

            try
            {
                buffer.getBytes(b, 0, size);
            }
            catch (DecodeException decodex)
            {
                // Re-throw decode exception.
                throw (decodex);
            }

            retval = new String(b, mCharset);
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes given string to the buffer using
     * {@link #DEFAULT_CHARSET} character set to extract bytes.
     * @param value encode this string to {@code buffer}.
     * @param buffer encode string to this buffer.
     * @throws EncodeException
     * if {@code value} length exceeds maximum allowed string
     * length or {@code buffer} capacity.
     */
    @Override
    public EfsOutputBuffer encode(final String value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            // Is this an empty string?
            if (value.isEmpty())
            {
                // Yes. Write zero string length only.
                buffer.putInt(0);
            }
            else
            {
                final byte[] b = value.getBytes(mCharset);
                final int size = b.length;

                if (size > mMaxAllowedSize)
                {
                    throw (
                        new EncodeException(
                            String.format(STRING_TOO_BIG,
                                          size,
                                          mMaxAllowedSize)));
                }

                buffer.putInt(size)
                      .putBytes(b, 0, size);

            }
        }
        // Catch encode exception generated above and re-throw
        // it.
        catch (EncodeException encodex)
        {
            throw (encodex);
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(ENCODE_FAILED));
        }

        return (buffer);
    } // end of encode(String, EfsOutputBuffer)

    //
    // end of IEfsCode Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code String} codec instance for given character
     * set and maximum allowed encoded string length.
     * @param charset character set used to encode string
     * instances.
     * @param maxSize maximum allowed <em>encoded</em> string
     * size in bytes.
     * @return {@code StringCodec} instance.
     */
    public static StringCodec getCodec(final Charset charset,
                                       final int maxSize)
    {
        final MultiKey2<Charset, Integer> key;

        Objects.requireNonNull(charset, NULL_CHARSET);

        if (maxSize <= 0)
        {
            throw (
                new IllegalArgumentException(INVALID_MAX_SIZE));
        }

        key = new MultiKey2<>(charset, maxSize);

        return (
            sCodecs.computeIfAbsent(
                key, t -> new StringCodec(charset, maxSize)));
    } // end of getCodec()

    /**
     * Returns {@code String} codec instance for character set
     * and maximum allowed encoded string length based on values
     * provided by {@code EfsStringInfo} annotation settings.
     * @param info annotation contains character set
     * <em>name</em> and maximum allowed encoded string size.
     * @return {@code StringCodec} instance.
     */
    public static StringCodec getCodec(final EfsStringInfo info)
    {
        final String charsetName;
        final Charset charset;

        Objects.requireNonNull(info, NULL_INFO);

        charsetName = info.charset();

        try
        {
            charset = Charset.forName(info.charset());
        }
        catch (Exception jex)
        {
            throw (
                new IllegalArgumentException(
                    String.format(INVALID_CHARSET, charsetName),
                    jex));
        }

        return (getCodec(charset, info.maximumSize()));
    } // end of getCodec(EfsStringInfo)

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class StringCodec
