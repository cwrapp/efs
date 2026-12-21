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

import com.google.common.collect.ImmutableMap;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Responsible for encoding, decoding {@code Class} instances.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ClassCodec
    implements ICodec<Class<?>>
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

    /**
     * Bit 1 is used to signify that this "class" is a
     * primitive type if set to one. If zero, then this is an
     * object class.
     */
    private static final int PRIMITIVE_MASK = 0x1;

    /**
     * Bit 2 is used to signify that this is an array class if
     * set to one. If zero, this is not an array.
     */
    private static final int ARRAY_MASK = 0x2;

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

    /**
     * When a {@code null} class load is passed to
     * {@link #getCodec(ClassLoader)}, a
     * {@code NullPointerException} is thrown with message
     * {@value}.
     */
    public static final String NULL_CLASS_LOADER =
        "loader is null";

    //-----------------------------------------------------------
    // Statics.
    //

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

    /**
     * Maps primitive class name to its class instance. This
     * is an immutable map.
     */
    private static final Map<String, Class<?>> sPrimitiveClasses;

    // Class static initialization.
    static
    {
        final ImmutableMap.Builder<String, Class<?>> builder =
            ImmutableMap.builder();
        Class<?> primitiveClass;

        primitiveClass = boolean.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = byte.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = char.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = double.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = float.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = int.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = long.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        primitiveClass = short.class;
        builder.put(primitiveClass.getName(), primitiveClass);

        sPrimitiveClasses = builder.build();
    } // end of class static initialization.

    //-----------------------------------------------------------
    // Local.
    //

    /**
     * Class loader used in this class codec.
     */
    private final ClassLoader mLoader;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor since class codec may only be
     * created by {@code getCodec} methods.
     * @param loader class loader used when decoding class names.
     */
    private ClassCodec(final ClassLoader loader)
    {
        mLoader = loader;
    } // end of ClassCodec(ClassLoader)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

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
    public Class<?> decode(final EfsInputBuffer buffer)
    {
        final int classMask = buffer.getInt();
        final String className = sStringCodec.decode(buffer);
        final Class<?> retval;

        if (className.isEmpty() || className.isBlank())
        {
            throw (new DecodeException(MISSING_CLASS_NAME));
        }

        try
        {
            // Retrieve class instance *without* performing
            // class initialization.
            retval = decodeClass(classMask, className);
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
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (Class.class);
    } // end of encodedClass()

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
    public EfsOutputBuffer encode(final Class<?> value,
                                  final EfsOutputBuffer buffer)
    {
        final String className = encodedClassName(value);

        try
        {
            buffer.putInt(generateClassMask(value));
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(
                    "class bit mask encode failed", jex));
        }

        return (sStringCodec.encode(className, buffer));
    } // end of encode(Class, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code Class} codec instance based on default
     * system class loader.
     * @return {@code Class} codec instance.
     */
    @SuppressWarnings ("unchecked")
    public static ClassCodec getCodec()
    {
        return (getCodec(sSystemLoader));
    } // end of getCodec();

    /**
     * Returns {@code Class} codec instance based on given class
     * loader.
     * @param loader used to load decoded class name.
     * @return {@code Class} codec instance.
     * @throws NullPointerException
     * if {@code loader} is {@code null}.
     */
    public static ClassCodec getCodec(final ClassLoader loader)
    {
        Objects.requireNonNull(loader, NULL_CLASS_LOADER);

        return (new ClassCodec(loader));
    } // end of getCodec(ClassLoader)

    /**
     * Returns class loader used by this {@code Class} codec
     * used to decode class names back to {@code Class}
     * instance.
     * @return class loader encapsulated in this class codec.
     */
    public ClassLoader classLoader()
    {
        return (mLoader);
    } // end of classLoader()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Returns bit mask for given class instance, turning on
     * primitive and array bits as necessary.
     * @param value generate mask for this class.
     * @return encoded bit mask.
     */
    private int generateClassMask(final Class<?> value)
    {
        Class<?> encodedClass = value;
        int retval = 0;

        if (encodedClass.isArray())
        {
            retval = ARRAY_MASK;

            // Replace the array class with its component class.
            encodedClass = encodedClass.getComponentType();
        }

        if (encodedClass.isPrimitive())
        {
            retval |= PRIMITIVE_MASK;
        }

        return (retval);
    } // end of generateClassMask(Class)

    /**
     * Returns encoded class name value. If this is an array
     * type class, then encodes the array type name.
     * @param value generate encoded class name for this class
     * instance.
     * @return encoded class name.
     */
    private String encodedClassName(final Class<?> value)
    {
        final Class<?> encodedClass =
            (value.isArray() ? value.getComponentType(): value);

        return (encodedClass.getName());
    } // end of encodedClassName(Class)

    /**
     * Returns {@code Class} instance for given class name. If
     * class name is appended with {@link #ARRAY_SUFFIX}, then
     * removes array brackets, retrieves component class and
     * converts that into an array class. If class name is a
     * primitive, then converts to class using internal
     * primitive name-to-class mapping.
     * <p>
     * Uses class loader provided in
     * {@link #getCodec(ClassLoader)} to retrieve {@code Class}
     * instance for given name.
     * </p>
     * @param classMask bit mask specify class type.
     * @param className convert this to {@code Class} instance.
     * @return decoded {@code Class} instance.
     * @throws ClassNotFoundException
     * if class loader cannot convert {@code className} to a
     * {@code Class} instance.
     */
    @SuppressWarnings ("unchecked")
    private Class<?> decodeClass(final int classMask,
                                 final String className)
        throws ClassNotFoundException
    {
        Class<?> retval;

        // Is this a primitive class?
        if ((classMask & PRIMITIVE_MASK) != 0)
        {
            // Yes. Get the "primitive" class.
            retval = sPrimitiveClasses.get(className);
        }
        // No. Get the object class.
        else
        {
            retval = mLoader.loadClass(className);
        }

        // Is this an array class?
        if ((classMask & ARRAY_MASK) != 0)
        {
            // Yes. Translate retval into an array type class.
            retval = retval.arrayType();
        }

        return (retval);
    } // end of decodeClass(String)
} // end of class ClassCodec
