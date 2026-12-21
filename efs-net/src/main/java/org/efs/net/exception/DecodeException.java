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

import org.efs.net.EfsInputBuffer;
import org.efs.net.codec.IDecoder;

/**
 * Used to report a failure when
 * {@link IDecoder#decode(EfsInputBuffer) decoding} an object
 * contained in an {@link EfsInputBuffer input buffer}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class DecodeException
    extends RuntimeException
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If extract request would result in offset exceeding
     * offset limit, then a
     * {@code DecodeException.ExtractOutOfBounds} is preferred.
     */
    public static final String EXTRACT_OOB =
        "data extract exceeds buffer length (%,d > %,d)";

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
     * Creates a new instance of {@code DecodeException} without
     * detail message.
     */
    public DecodeException()
    {}

    /**
     * Constructs an instance of {@code DecodeException} with the
     * specified detail message.
     * @param msg the detail message.
     */
    public DecodeException(final String msg)
    {
        super (msg);
    } // end of DecodeException(String)

    /**
     * Constructs an instance of {@code DecodeException} with the
     * specified detail message and cause.
     * @param msg the detail message.
     * @param cause this exception's underlying cause (which is
     * saved for later retrieval by the
     * {@code Throwable.getCause()} method). A {@code null}
     * value is permitted, and indicates that the cause is
     * nonexistent or unknown.
     */
    public DecodeException(final String msg,
                           final Throwable cause)
    {
        super (msg, cause);
    } // end of DecodeException(String, Throwable)

    //
    // end of Constructors.
    //-----------------------------------------------------------

//---------------------------------------------------------------
// Inner classes.
//

    /**
     * This exception is thrown when an attempt to extract data
     * exceeds the input buffer length. Contains the current
     * offset, requested input size, and offset limit.
     */
    public static final class ExtractOutOfBounds
        extends DecodeException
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
         * Current offset into Aeron buffer at time of requested
         * data extraction.
         */
        private final int mInitialOffset;

        /**
         * Byte count requested for extraction.
         */
        private final int mExtractLength;

        /**
         * Maximum offset allowed in Aeron buffer.
         */
        private final int mOffsetLimit;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates an "out-of-bounds extraction" exception with
         * given offset and extraction length.
         * @param initialOffset buffer offset at start of
         * extraction request.
         * @param extractLength attempted to extract this many
         * bytes.
         * @param offsetLimit buffer offset limit.
         */
        public ExtractOutOfBounds(final int initialOffset,
                                  final int extractLength,
                                  final int offsetLimit)
        {
            super (String.format(EXTRACT_OOB,
                                 (initialOffset + extractLength),
                                 offsetLimit));

            mInitialOffset = initialOffset;
            mExtractLength = extractLength;
            mOffsetLimit = offsetLimit;
        } // end of ExtractOutOfBounds(int, int, int)

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns buffer offset at time of extraction request.
         * @return buffer offset at time of extraction request.
         */
        public int initialOffset()
        {
            return (mInitialOffset);
        } // end of initialOffset()

        /**
         * Extract request byte length.
         * @return extract request byte length.
         */
        public int extractLength()
        {
            return (mExtractLength);
        } // end of extractLength()

        /**
         * Returns Aeron buffer offset limit. Extract requests
         * may not go beyond this limit.
         * @return Aeron buffer offset limit.
         */
        public int offsetLimit()
        {
            return (mOffsetLimit);
        } // end of offsetLimit()

        //
        // end of Get Methods.
        //-------------------------------------------------------
    } // end of class ExtractOutOfBounds
} // end of DecodeException
