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
import java.time.LocalDateTime;
import java.time.LocalTime;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code LocalDateTime} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class LocalDateTimeCodec
    implements ICodec<LocalDateTime>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code LocalDateTime} codec.
     */
    private static final LocalDateTimeCodec sCodec =
        new LocalDateTimeCodec();

    /**
     * {@code LocalDate} codec.
     */
    private static final LocalDateCodec sLocalDateCodec =
        LocalDateCodec.getCodec();

    /**
     * {@code LocalTime} codec.
     */
    private static final LocalTimeCodec sLocalTimeCodec =
        LocalTimeCodec.getCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private LocalDateTimeCodec()
    {
    } // end of LocalDateTimeCodec()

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
        return (LocalDateTime.class);
    } // end of encodedClass()

    /**
     * Returns local date/time value decoded from input buffer.
     * @param buffer contains encoded local date/time value at
     * current offset.
     * @return decoded local date/time value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid
     * {@code LocalDateTime} encoding.
     */
    @Override
    public LocalDateTime decode(final EfsInputBuffer buffer)
    {
        final LocalDate date = sLocalDateCodec.decode(buffer);
        final LocalTime time = sLocalTimeCodec.decode(buffer);

        return (LocalDateTime.of(date, time));
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes local date/time value to given buffer.
     * @param value local date/time value to be encoded.
     * @param buffer write encoded local date/time value to this
     * buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final LocalDateTime value,
                                  final EfsOutputBuffer buffer)
    {
        sLocalDateCodec.encode(value.toLocalDate(), buffer);
        sLocalTimeCodec.encode(value.toLocalTime(), buffer);

        return (buffer);
    } // end of encode(LocalDateTime, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code LocalDateTime} singleton codec.
     * @return {@code LocalDateTime} singleton codec.
     */
    public static LocalDateTimeCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class LocalDateTimeCodec
