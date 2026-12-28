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
import net.sf.eBusx.geo.GeoCircle;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;


/**
 * Encodes, decodes {@link GeoCircle} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoCircleCodec
    extends GeoObjectCodec
    implements ICodec<GeoCircle>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid {@code GeoCircle},
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoCircle decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoCircle} codec.
     */
    private static final GeoCircleCodec sCodec =
        new GeoCircleCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoCircleCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoCircle} value decoded from input buffer.
     * @param buffer contains encoded {@code GeoCircle} value.
     * @return decoded {@code GeoCircle} instance.
     * @throws DecodeException
     * if encoded {@code GeoCircle} is invalid.
     */
    @Override
    public GeoCircle decode(final EfsInputBuffer buffer)
    {
        final GeoCircle.Builder builder = GeoCircle.builder();

        super.decode(buffer, builder);

        return (builder.center(sPositionCodec.decode(buffer))
                       .radius(sDecimalCodec.decode(buffer))
                       .radiusUnits(sUnitCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoCircle.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoCircle} value to given buffer returning
     * output buffer.
     * @param value {@code GeoCircle} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(GeoCircle value,
                                  EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sPositionCodec.encode(value.center, buffer);
        sDecimalCodec.encode(value.radius, buffer);
        sUnitCodec.encode(value.radiusUnits, buffer);

        return (buffer);
    } // end of encode(GeoCircle, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoCircle} codec singleton.
     * @return {@code GeoCircle} codec singleton.
     */
    public static GeoCircleCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoCircleCodec
