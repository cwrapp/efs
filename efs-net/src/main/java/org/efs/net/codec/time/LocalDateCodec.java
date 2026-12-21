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

package org.efs.net.codec.time;

import java.time.LocalDate;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encode, decode {@code LocalDate} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class LocalDateCodec
    implements ICodec<LocalDate>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code LocalDate} codec.
     */
    private static final LocalDateCodec sCodec =
        new LocalDateCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private LocalDateCodec()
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
        return (LocalDate.class);
    } // end of encodedClass()

    /**
     * Returns local date decoded from input buffer.
     * @param buffer contains encoded local date value at current
     * offset.
     * @return decoded local date value.
     * @throws DecodeException
     * if attempt to decode {@code LocalDate} instance fails.
     */
    @Override
    public LocalDate decode(final EfsInputBuffer buffer)
    {
        final LocalDate retval;

        try
        {
            retval = LocalDate.ofEpochDay(buffer.getLong());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "LocalDate decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encode local date to given buffer.
     * @param value local date to be encoded.
     * @param buffer write encoded local date value to this
     * buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final LocalDate value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(value.toEpochDay());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("LocalDate encode failed"));
        }

        return (buffer);
    } // end of encode(value, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code LocalDate} singleton codec.
     * @return {@code LocalDate} singleton codec.
     */
    public static LocalDateCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class LocalDateCodec
