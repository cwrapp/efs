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
import net.sf.eBusx.geo.GeoPoint;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link GeoPoint} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class GeoPointCodec
    extends GeoObjectCodec
    implements ICodec<GeoPoint>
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
     * Singleton {@code GeoPoint} codec.
     */
    private static final GeoPointCodec sCodec =
        new GeoPointCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private GeoPointCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns {@code GeoPoint} value decoded from input buffer.
     * @param buffer contains encoded {@code GeoPoint} value.
     * @return decode {@code GeoPoint} instance.
     * @throws DecodeException
     * if encoded {@code GeoPoint} is invalid.
     */
    @Override
    public GeoPoint decode(final EfsInputBuffer buffer)
    {
        final GeoPoint.Builder builder = GeoPoint.builder();

        super.decode(buffer, builder);

        return (builder.position(sPositionCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (GeoPoint.class);
    } // end of encodedClass()

    /**
     * Encodes {@code GeoPoint} value to given buffer returning
     * output buffer.
     * @param value {@code GeoPoint} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final GeoPoint value,
                                  final EfsOutputBuffer buffer)
    {
        super.encode(value, buffer);

        sPositionCodec.encode(value.position, buffer);

        return (buffer);
    } // end of encode(GeoPoint, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code GeoPoint} codec singleton.
     * @return {@code GeoPoint} codec singleton.
     */
    public static GeoPointCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class GeoPointCodec
