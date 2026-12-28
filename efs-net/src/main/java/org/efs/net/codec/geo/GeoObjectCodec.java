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

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import javax.annotation.concurrent.ThreadSafe;
import net.sf.eBusx.geo.GeoObject;
import net.sf.eBusx.geo.GeoObject.GeoBuilder;
import net.sf.eBusx.geo.GeoObject.GeoType;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.EnumCodec;
import org.efs.net.codec.StringCodec;
import org.efs.net.codec.number.BigDecimalCodec;
import org.efs.net.exception.EncodeException;

/**
 * Base class codec used to encode, decode {@link GeoObject}
 * fields.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public abstract class GeoObjectCodec
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Use character set {@code UTF_8} to encode unit name.
     */
    protected static final Charset UNIT_CHARSET =
        StandardCharsets.UTF_8;

    /**
     * Unit name is at most {@value} bytes encoded.
     */
    protected static final int UNIT_MAX_SIZE = 16;

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * {@code Position} codec.
     */
    protected static final PositionCodec sPositionCodec =
        PositionCodec.getCodec();

    /**
     * {@code BigDecimal} codec.
     */
    protected static final BigDecimalCodec sDecimalCodec =
        BigDecimalCodec.getCodec();

    /**
     * {@code LineStgring} codec.
     */
    protected static final LineStringCodec sLineStringCodec =
        LineStringCodec.getCodec();

    /**
     * {@code String} codec using specified character set and
     * maximum allowed size.
     */
    protected static final StringCodec sUnitCodec =
        StringCodec.getCodec(UNIT_CHARSET,
                             UNIT_MAX_SIZE);

    /**
     * Enum codec used for {@code GeoType} field.
     */
    private static final EnumCodec<GeoType> sGeoTypeCodec =
        EnumCodec.getCodec(GeoType.class);

    /**
     * Bounding box codec.
     */
    private static final BoundingBoxCodec sBoxCodec =
        BoundingBoxCodec.getCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Geo object codec base class constructor. Does nothing
     * since this class has no member data.
     */
    protected GeoObjectCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    /**
     * Decodes {@code GeoObject} fields, placing decoded values
     * into {@code GeoObject.GeoBuilder}.
     * @param buffer contains encoded {@code GeoType} and
     * {@code BoundingBox} values.
     * @param builder place decoded values into this builder.
     */
    protected void decode(final EfsInputBuffer buffer,
                          final GeoBuilder<?, ?> builder)
    {
        builder.type(sGeoTypeCodec.decode(buffer))
               .boundingBox(sBoxCodec.decode(buffer));
    } // end of decode(EfsInputBuffer, GeoBuilder)

    /**
     * Encodes {@code GeoType} and {@code BoundingBox} values to
     * given buffer.
     * @param value {@code GeoObject} value to be encoded.
     * @param buffer encode value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    protected EfsOutputBuffer encode(final GeoObject value,
                                     final EfsOutputBuffer buffer)
    {
        sGeoTypeCodec.encode(value.type, buffer);
        sBoxCodec.encode(value.boundingBox, buffer);

        return (buffer);
    } // end of encode(GeoObject, EfsOutputBuffer)
} // end of class GeoObjectCodec
