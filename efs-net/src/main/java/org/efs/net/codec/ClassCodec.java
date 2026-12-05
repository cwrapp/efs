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
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;

/**
 * Responsible for encoding, decoding {@code Class} instances.
 *
 * @param <T> codec type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ClassCodec<T>
    implements ICodec<Class<T>>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Encode class names in ASCII.
     */
    private static final Charset CLASS_CHARSET =
        StandardCharsets.UTF_8;

    /**
     * ASCII-encoded class name may not exceed {@value} bytes.
     */
    private static final int MAX_CLASS_NAME_SIZE = 512;

    //
    // Exception messages.
    //

    /**
     * When decoding class, if buffer does not contain a class
     * name, then an {@code IllegalStateException} is thrown
     * with message {@value}.
     */
    public static final String MISSING_CLASS_NAME =
        "no class name in buffer";

    /**
     * When decoding class, if class name is unknown, then an
     * {@code IllegalStateException} is thrown with message
     * {@value} containing unknown class name.
     */
    public static final String UNKNOWN_CLASS =
        "unknown class \"%s\"";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Class} codec.
     */
    private static final ClassCodec<?> sCodec =
        new ClassCodec<>();

    /**
     * {@code String} codec used to encode, decode class name.
     */
    private static final StringCodec sStringCodec =
        StringCodec.getCodec(CLASS_CHARSET, MAX_CLASS_NAME_SIZE);

    /**
     * Default system class loader. Needed to load class from
     * class name.
     */
    private static final ClassLoader sSystemLoader =
        ClassLoader.getSystemClassLoader();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private ClassCodec()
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
        return (Class.class);
    } // end of encodedClass()

    /**
     * Returns a {@code Class} instance with the decoded class
     * name.
     * @param buffer contains encoded class name.
     * @return decoded class instance.
     * @throws DecodeException
     * if decoded class name is either an empty string, blanks,
     * or is an unknown class name.
     */
    @Override
    @SuppressWarnings (value = "unchecked")
    public Class<T> decode(final EfsInputBuffer buffer)
    {
        final String className = sStringCodec.decode(buffer);
        final Class<T> retval;

        if (className.isEmpty() || className.isBlank())
        {
            throw (new DecodeException(MISSING_CLASS_NAME));
        }

        try
        {
            // Retrieve class instance *without* performing
            // class initialization.
            retval =
            (Class<T>) sSystemLoader.loadClass(className);
        }
        catch (ClassNotFoundException classex)
        {
            throw (
                new DecodeException(
                    String.format(UNKNOWN_CLASS, className),
                    classex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes class name to given buffer.
     * @param value encode class name.
     * @param buffer encode value to this buffer.
     * @return {@code buffer} for method chaining.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Class<T> value,
                                  final EfsOutputBuffer buffer)
    {
        return (sStringCodec.encode(value.getName(),
                                    buffer));
    } // end of encode(Class, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code Class} code instance.
     * @param <T> class type.
     * @return {@code Class} code instance.
     */
    @SuppressWarnings ("unchecked")
    public static <T> ClassCodec<T> getCodec()
    {
        return ((ClassCodec<T>) sCodec);
    } // end of getCodec();

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ClassCodec
