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
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code OffsetDateTime} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class OffsetDateTimeCodec
    implements ICodec<OffsetDateTime>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code OffsetDateTime} codec.
     */
    private static final OffsetDateTimeCodec sCodec =
        new OffsetDateTimeCodec();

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

    /**
     * {@code ZoneOffset} codec.
     */
    private static final ZoneOffsetCodec sZoneOffsetCodec =
        ZoneOffsetCodec.getCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private OffsetDateTimeCodec()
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
        return (OffsetDateTime.class);
    } // end of encodedClass()

    /**
     * Returns offset date/time value decoded from input buffer.
     * @param buffer contains encoded offset date/time value at
     * current offset.
     * @return decode offset date/time value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid
     * {@code OffsetDateTime} encoding.
     */
    @Override
    public OffsetDateTime decode(final EfsInputBuffer buffer)
    {
        final LocalDate date = sLocalDateCodec.decode(buffer);
        final LocalTime time = sLocalTimeCodec.decode(buffer);
        final ZoneOffset offset =
            sZoneOffsetCodec.decode(buffer);

        return (OffsetDateTime.of(date, time, offset));
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes offset date/time value to given buffer returning
     * output buffer.
     * @param value offset date/time value to be encoded.
     * @param buffer encode date/time value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final OffsetDateTime value,
                                  final EfsOutputBuffer buffer)
    {
        sLocalDateCodec.encode(value.toLocalDate(), buffer);
        sLocalTimeCodec.encode(value.toLocalTime(), buffer);
        sZoneOffsetCodec.encode(value.getOffset(), buffer);

        return (buffer);
    } // end of encode(OffsetDateTime, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns offset date/time codec.
     * @return offset date/time codec.
     */
    public static OffsetDateTimeCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class OffsetDateTimeCodec
