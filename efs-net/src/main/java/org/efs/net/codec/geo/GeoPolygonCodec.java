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
import net.sf.eBusx.geo.GeoPolygon;
import net.sf.eBusx.geo.LineString;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ArrayCodec;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link GeoPolygon} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoPolygonCodec
    extends GeoObjectCodec
    implements ICodec<GeoPolygon>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Maximum number of line strings allowed in a polygon is
     * {@value}.
     */
    public static final int MAX_LINE_STRINGS = 8_192;

    /**
     * If an input buffer contains an invalid polygon, then a
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoPolygon decode failed";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoPolygo} codec.
     */
    private static final GeoPolygonCodec sCodec =
        new GeoPolygonCodec();

    /**
     * Array codec used to encode, decode line strings.
     */
    private static final ArrayCodec<LineString, LineStringCodec> sLineStringsCodec =
        ArrayCodec.getCodec(LineString.class,
                            sLineStringCodec,
                            MAX_LINE_STRINGS);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoPolygonCodec()
    {
    } // end of GeoPolygonCodec()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoPolygon} value decoded from input buffer.
     * @param buffer contains encoded {@code GeoPolygon} value.
     * @return decode {@code GeoPolygon} instance.
     * @throws DecodeException
     * if encoded {@code GeoPolygon} is invalid.
     */
    @Override
    public GeoPolygon decode(final EfsInputBuffer buffer)
    {
        final GeoPolygon.Builder builder = GeoPolygon.builder();

        super.decode(buffer, builder);

        return (builder.addAll(sLineStringsCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoPolygon.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoPolygon} value to given buffer returning
     * output buffer.
     * @param value {@code GeoPolygon} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final GeoPolygon value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        return (sLineStringsCodec.encode(value.linearRings,
                                         buffer));
    } // end of encode(GeoPolygon, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoPolygon} codec singleton.
     * @return {@code GeoPolygon} codec singleton.
     */
    public static GeoPolygonCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoPolygonCodec
