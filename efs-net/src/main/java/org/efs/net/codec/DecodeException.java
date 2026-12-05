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

import org.efs.net.EfsInputBuffer;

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
} // end of DecodeException
