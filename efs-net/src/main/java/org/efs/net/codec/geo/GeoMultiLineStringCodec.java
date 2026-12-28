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
import net.sf.eBusx.geo.GeoMultiLineString;
import net.sf.eBusx.geo.LineString;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ArrayCodec;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link GeoMultiLineStringCodec} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoMultiLineStringCodec
    extends GeoObjectCodec
    implements ICodec<GeoMultiLineString>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid multi-line string,
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoMultiLineString decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoMultiLineString} codec.
     */
    private static final GeoMultiLineStringCodec sCodec =
        new GeoMultiLineStringCodec();

    /**
     * Array codec used to encode, decode line strings array.
     */
    private static final ArrayCodec<LineString, LineStringCodec> sLineStringsCodec =
        ArrayCodec.getCodec(LineString.class,
                            sLineStringCodec,
                            GeoPolygonCodec.MAX_LINE_STRINGS);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoMultiLineStringCodec()
    {
    } // end of GeoMultiLineStringCodec()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoMultiLineString} value decoded from
     * input buffer.
     * @param buffer contains encoded {@code GeoMultiLineString}
     * value.
     * @return decode {@code GeoMultiLineString} instance.
     * @throws DecodeException
     * if encoded {@code GeoMultiLineString} is invalid.
     */
    @Override
    public GeoMultiLineString decode(EfsInputBuffer buffer)
    {
        final GeoMultiLineString.Builder builder =
            GeoMultiLineString.builder();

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
        return (GeoMultiLineString.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoMultiLineString} value to given buffer
     * returning output buffer.
     * @param value {@code GeoMultiLineString} value to be
     * encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final GeoMultiLineString value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sLineStringsCodec.encode(value.lineStrings, buffer);

        return (buffer);
    } // end of encode(GeoMultiLineString, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoMultiLineString} codec singleton.
     * @return {@code GeoMultiLineString} codec singleton.
     */
    public static GeoMultiLineStringCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoMultiLineStringCodec
