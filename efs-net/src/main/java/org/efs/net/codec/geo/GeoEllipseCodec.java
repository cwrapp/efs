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
import net.sf.eBusx.geo.GeoEllipse;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link GeoEllipse} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoEllipseCodec
    extends GeoObjectCodec
    implements ICodec<GeoEllipse>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid {@code GeoEllipse},
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "GeoEllipse decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code GeoEllipse} codec.
     */
    private static final GeoEllipseCodec sCodec =
        new GeoEllipseCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoEllipseCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoEllipse} value decoded from input
     * buffer.
     * @param buffer contains encoded {@code GeoEllipse} value.
     * @return decode {@code GeoEllipse} instance.
     * @throws DecodeException
     * if encoded {@code GeoEllipse} is invalid.
     */
    @Override
    public GeoEllipse decode(final EfsInputBuffer buffer)
    {
        final GeoEllipse.Builder builder = GeoEllipse.builder();

        super.decode(buffer, builder);

        return (builder.center(sPositionCodec.decode(buffer))
                       .majorAxis(sDecimalCodec.decode(buffer))
                       .minorAxis(sDecimalCodec.decode(buffer))
                       .rotation(sDecimalCodec.decode(buffer))
                       .axisUnits(sUnitCodec.decode(buffer))
                       .rotationUnits(sUnitCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoEllipse.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoEllipse} value to given buffer returning
     * output buffer.
     * @param value {@code GeoEllipse} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final GeoEllipse value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sPositionCodec.encode(value.center, buffer);
        sDecimalCodec.encode(value.majorAxis, buffer);
        sDecimalCodec.encode(value.minorAxis, buffer);
        sDecimalCodec.encode(value.rotation, buffer);
        sUnitCodec.encode(value.axisUnits, buffer);
        sUnitCodec.encode(value.rotationUnits, buffer);

        return (buffer);
    } // end of encode(GeoEllipse, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Return {@code GeoEllipse} codec singleton.
     * @return {@code GeoEllipse} codec singleton.
     */
    public static GeoEllipseCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoEllipseCodec
