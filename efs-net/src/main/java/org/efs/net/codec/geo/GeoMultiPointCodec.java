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
import net.sf.eBusx.geo.GeoMultiPoint;
import net.sf.eBusx.geo.Position;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ArrayCodec;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;

/**
 * Encodes, decodes {@link GeoMultiPoint} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoMultiPointCodec
    extends GeoObjectCodec
    implements ICodec<GeoMultiPoint>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid multi-point,
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoMultiPoint decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoMultiPoint} codec.
     */
    private static final GeoMultiPointCodec sCodec =
        new GeoMultiPointCodec();

    /**
     * Array codec used to encode, decodes positions.
     */
    private static final ArrayCodec<Position, PositionCodec> sPointsCodec =
        ArrayCodec.getCodec(Position.class,
                            sPositionCodec,
                            LineStringCodec.MAX_POSITIONS);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton intance.
     */
    private GeoMultiPointCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoMultiPoint} value decoded from input
     * buffer.
     * @param buffer contains encoded {@code GeoMultiPoint}
     * value.
     * @return decoded {@code GeoMultiPoint} instance.
     * @throws DecodeException
     * if encoded {@code GeoMultiPoint} is invalid.
     */
    @Override
    public GeoMultiPoint decode(final EfsInputBuffer buffer)
    {
        final GeoMultiPoint.Builder builder =
            GeoMultiPoint.builder();

        super.decode(buffer, builder);

        return (builder.addAll(sPointsCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoMultiPoint.class);
    } // end of encodedClass()

    @Override
    public EfsOutputBuffer encode(final GeoMultiPoint value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sPointsCodec.encode(value.positions, buffer);

        return (buffer);
    } // end of encode(GeoMultiPoint, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoMultiPoint} codec singleton.
     * @return {@code GeoMultiPoint} codec singleton.
     */
    public static GeoMultiPointCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoMultiPointCodec
