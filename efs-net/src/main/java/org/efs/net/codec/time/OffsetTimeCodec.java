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

import java.time.LocalTime;
import java.time.OffsetTime;
import java.time.ZoneOffset;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes/decodes {@code OffsetTime} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class OffsetTimeCodec
    implements ICodec<OffsetTime>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton offset time codec.
     */
    private static final OffsetTimeCodec sCodec =
        new OffsetTimeCodec();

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
    private OffsetTimeCodec()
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
        return (OffsetTime.class);
    } // end of encodedClass()

    /**
     * Returns offset time value decoded from input buffer.
     * @param buffer contains encoded offset time value at
     * current offset.
     * @return decoded offset time value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code OffsetTime}
     * encoding.
     */
    @Override
    public OffsetTime decode(final EfsInputBuffer buffer)
    {
        final LocalTime time = sLocalTimeCodec.decode(buffer);
        final ZoneOffset offset =
            sZoneOffsetCodec.decode(buffer);

        return (OffsetTime.of(time, offset));
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes offset time to given buffer returning output
     * buffer.
     * @param value offset time value to be encoded.
     * @param buffer encode offset time value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final OffsetTime value,
                                  final EfsOutputBuffer buffer)
    {
        sLocalTimeCodec.encode(value.toLocalTime(), buffer);
        sZoneOffsetCodec.encode(value.getOffset(), buffer);

        return (buffer);
    } // end of encode(OffsetTime, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns offset time singleton codec.
     * @return offset time singleton codec.
     */
    public static OffsetTimeCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class OffsetTimeCodec
