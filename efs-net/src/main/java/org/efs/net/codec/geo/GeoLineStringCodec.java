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
import net.sf.eBusx.geo.GeoLineString;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link GeoLineString} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoLineStringCodec
    extends GeoObjectCodec
    implements ICodec<GeoLineString>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid
     * {@code GeoLineString}, then a {@code DecodeException} is
     * thrown with message {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoLineString decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoLineString} codec.
     */
    private static final GeoLineStringCodec sCodec =
        new GeoLineStringCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoLineStringCodec()
    {
    } // end of GeoLineStringCodec()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoLineString} value decoded from input
     * buffer.
     * @param buffer contains encoded {@code GeoLineString}
     * value.
     * @return decode {@code GeoLineString} instance.
     * @throws DecodeException
     * if encoded {@code GeoLineString} is invalid.
     */
    @Override
    public GeoLineString decode(final EfsInputBuffer buffer)
    {
        final GeoLineString.Builder builder =
            GeoLineString.builder();

        super.decode(buffer, builder);

        return (builder.lineString(sLineStringCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoLineString.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoLineString} value to given buffer
     * returning output buffer.
     * @param value {@code GeoLineString} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final GeoLineString value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sLineStringCodec.encode(value.lineString, buffer);

        return (buffer);
    } // end of encode(GeoLineString, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoLineString} codec singleton.
     * @return {@code GeoLineString} codec singleton.
     */
    public static GeoLineStringCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoLineStringCodec
