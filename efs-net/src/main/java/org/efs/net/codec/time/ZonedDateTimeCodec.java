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

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code ZonedDateTime} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ZonedDateTimeCodec
    implements ICodec<ZonedDateTime>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code ZonedDateTime} codec.
     */
    private static final ZonedDateTimeCodec sCodec =
       new ZonedDateTimeCodec();

    /**
     * {@code LocalDateTime} codec.
     */
    private static final LocalDateTimeCodec sLocalDateTimeCodec =
        LocalDateTimeCodec.getCodec();

    /**
     * {@code ZoneId} codec.
     */
    private static final ZoneIdCodec sZoneIdCodec =
        ZoneIdCodec.getCodec();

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
    private ZonedDateTimeCodec()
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
        return (ZonedDateTime.class);
    } // end of encodedClass()

    /**
     * Returns zoned date/time value decoded from input buffer.
     * @param buffer contains encoded zoned data/time value at
     * current offset.
     * @return decoded zoned date/time value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid
     * {@code ZonedDateTime} encoding.
     */
    @Override
    public ZonedDateTime decode(final EfsInputBuffer buffer)
    {
        final LocalDateTime datetime =
            sLocalDateTimeCodec.decode(buffer);
        final ZoneOffset zoneOffset =
            sZoneOffsetCodec.decode(buffer);
        final ZoneId zoneId = sZoneIdCodec.decode(buffer);

        return (ZonedDateTime.ofStrict(datetime,
                                       zoneOffset,
                                       zoneId));
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes zoned date/time value to given buffer returning
     * output buffer.
     * @param value zoned date/time value.
     * @param buffer encode zoned date/time value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final ZonedDateTime value,
                                  final EfsOutputBuffer buffer)
    {
        sLocalDateTimeCodec.encode(
            value.toLocalDateTime(), buffer);
        sZoneOffsetCodec.encode(value.getOffset(), buffer);
        sZoneIdCodec.encode(value.getZone(), buffer);

        return (buffer);
    } // end of encode(ZonedDateTime, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns zoned date/time singleton codec.
     * @return zoned date/time singleton codec.
     */
    public static ZonedDateTimeCodec getCodec()
    {
        return (sCodec);
    } // getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ZonedDateTimeCodec
