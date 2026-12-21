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

package org.efs.net.exception;

import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.IEncoder;

/**
 * Thrown when attempt to
 * {@link IEncoder#encode(Object, EfsOutputBuffer) encode an object}
 * to an {@link EfsOutputBuffer output buffer} fails.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class EncodeException
    extends RuntimeException
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Serialization version identifier.
     */
    private static final long serialVersionUID = 0x00010000L;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new instance of {@code EncodeException} without
     * detail message.
     */
    public EncodeException()
    {}

    /**
     * Constructs an instance of {@code EncodeException} with the
     * specified detail message.
     * @param msg the detail message.
     */
    public EncodeException(final String msg)
    {
        super (msg);
    } // end of EncodeException(String)

    /**
     * Constructs an instance of {@code EncodeException} with the
     * specified detail message and cause.
     * @param msg the detail message.
     * @param cause this exception's underlying cause (which is
     * saved for later retrieval by the
     * {@code Throwable.getCause()} method). A {@code null}
     * value is permitted, and indicates that the cause is
     * nonexistent or unknown.
     */
    public EncodeException(final String msg,
                           final Throwable cause)
    {
        super (msg, cause);
    } // end of EncodeException(String, Throwable)

    //
    // end of Constructors.
    //-----------------------------------------------------------

//---------------------------------------------------------------
// Inner classes.
//

    /**
     * This exception is thrown when there is no encoder found
     * for a given Java class.
     */
    public static final class NoEncoderFound
        extends EncodeException
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Constants.
        //

        /**
         * Serialization version identifier.
         */
        private static final long serialVersionUID = 1L;

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * {@link IEncoder} not found for this class.
         */
        private final Class<?> mClass;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates an "no encoder found" exception with given
         * class.
         * @param clazz Java class missing an encoder.
         */
        public NoEncoderFound(final Class<?> clazz)
        {
            super (String.format("no encoder found for class %s",
                                 clazz.getName()));

            mClass = clazz;
        } // end of NoEncoderFound()

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns class missing an {@link IEncoder}.
         * @return class without a matching encoder.
         */
        public Class<?> targetClass()
        {
            return (mClass);
        } // end of targetClass()

        //
        // end of Get Methods.
        //-------------------------------------------------------
    } // end of class NoEncoderFound

    /**
     * This exception is thrown when attempting to encode a
     * {@code null} value which is expected to be
     * non-{@code null}.
     */
    public static final class Null
        extends EncodeException
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Constants.
        //

        /**
         * Serialization version identifier.
         */
        private static final long serialVersionUID = 1L;

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Class containing {@code null} value.
         */
        private final Class<?> mClass;

        /**
         * Name of field containing {@code null} value.
         */
        private final String mField;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates a {@code EncodeException.Null} instance for
         * given efs event class and class {@code get} method
         * name.
         * @param clazz efs event class.
         * @param field event class {@code get} method name.
         */
        public Null(final Class<?> clazz,
                    final String field)
        {
            super (String.format("%s.%s is null",
                                 clazz.getName(),
                                 field));

            mClass = clazz;
            mField = field;
        } // end of Null(Class, String)

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns class containing {@code null} field.
         * @return class containing {@code null} field.
         */
        public Class<?> targetClass()
        {
            return (mClass);
        } // end of targetClass()

        /**
         * Returns field containing {@code null} value.
         * @return field containing {@code null} value.
         */
        public String field()
        {
            return (mField);
        } // end of field()

        //
        // end of Get Methods.
        //-------------------------------------------------------
    } // end of class Null
} // end of EncodeException
