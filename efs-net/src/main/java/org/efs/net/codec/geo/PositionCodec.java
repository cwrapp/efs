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

package org.efs.net.codec.geo;

import javax.annotation.concurrent.ThreadSafe;
import net.sf.eBusx.geo.Position;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.codec.number.BigDecimalCodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link Position} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class PositionCodec
    implements ICodec<Position>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid position, then a
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "position decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Position} codec.
     */
    private static final PositionCodec sCodec =
        new PositionCodec();

    /**
     * {@code BigDecimal} codec.
     */
    private static final BigDecimalCodec sBigDecimalCodec =
        BigDecimalCodec.getCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private PositionCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns position value decoded from input buffer.
     * @param buffer contains encoded position at current offset.
     * @return decoded position.
     * @throws DecodeException
     * if encoded position is invalid.
     */
    @Override
    public Position decode(final EfsInputBuffer buffer)
    {
        final Position.Builder builder = Position.builder();

        return (builder.latitude(sBigDecimalCodec.decode(buffer))
                       .longitude(sBigDecimalCodec.decode(buffer))
                       .elevation(sBigDecimalCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (Position.class);
    } // end of encodedClass()

    /**
     * Encodes position value to given buffer returning output
     * buffer.
     * @param value position value to be encoded.
     * @param buffer encoding position to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Position value,
                                  final EfsOutputBuffer buffer)
    {
        sBigDecimalCodec.encode(value.latitude, buffer);
        sBigDecimalCodec.encode(value.longitude, buffer);
        sBigDecimalCodec.encode(value.elevation, buffer);

        return (buffer);
    } // end of encode(Position, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns position codec singleton.
     * @return position codec singleton.
     */
    public static PositionCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class PositionCodec
