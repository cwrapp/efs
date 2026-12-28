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
import net.sf.eBusx.geo.GeoMultiPolygon;
import net.sf.eBusx.geo.GeoPolygon;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ArrayCodec;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link GeoMultiPolygon} instances.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoMultiPolygonCodec
    extends GeoObjectCodec
    implements ICodec<GeoMultiPolygon>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Maximum number of polygons allowed in a multi-polygon is
     * {@value}.
     */
    public static final int MAX_POLYGONS = 2_048;

    /**
     * If an input buffer contains an invalid multi-polygon,
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoMultiPolygon decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoMultiPolygon} codec.
     */
    private static final GeoMultiPolygonCodec sCodec =
        new GeoMultiPolygonCodec();

    /**
     * Array codec used to encode, decode polygons.
     */
    private static final ArrayCodec<GeoPolygon, GeoPolygonCodec> sPolygonsCodec =
        ArrayCodec.getCodec(GeoPolygon.class,
                            GeoPolygonCodec.getCodec(),
                            MAX_POLYGONS);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoMultiPolygonCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoMultiPolygon} value decoded from
     * input buffer.
     * @param buffer contains encoded {@code GeoMultiPolygon}
     * value.
     * @return decode {@code GeoMultiPolygon} instance.
     * @throws DecodeException
     * if encoded {@code GeoMultiPolygon} is invalid.
     */
    @Override
    public GeoMultiPolygon decode(final EfsInputBuffer buffer)
    {
        final GeoMultiPolygon.Builder builder =
            GeoMultiPolygon.builder();

        super.decode(buffer, builder);

        return (builder.addAll(sPolygonsCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoMultiPolygon.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoMultiPolygon} value to given buffer
     * returning output buffer.
     * @param value {@code GeoMultiPolygon} value to be
     * encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final GeoMultiPolygon value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sPolygonsCodec.encode(value.polygons, buffer);

        return (buffer);
    } // end of encode(GeoMultiPolygon, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoMultiPolygon} codec singleton.
     * @return {@code GeoMultiPolygon} codec singleton.
     */
    public static GeoMultiPolygonCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoMultiPolygonCodec
