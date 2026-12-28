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
import net.sf.eBusx.geo.BoundingBox;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.codec.number.BigDecimalCodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link BoundingBox} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class BoundingBoxCodec
    implements ICodec<BoundingBox>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid bounding box
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "BoundingBox decode failure";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code BoundingBox} codec.
     */
    private static final BoundingBoxCodec sCodec =
        new BoundingBoxCodec();

    /**
     * {@code BigDecimal} codec.
     */
    private static final BigDecimalCodec sDecimalCodec =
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
    private BoundingBoxCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns bounding box value decoded from input buffer.
     * @param buffer contains encoded bounding box at current
     * offset.
     * @return decoded bounding box.
     * @throws DecodeException
     * if encoded bounding box is invalid.
     */
    @Override
    public BoundingBox decode(final EfsInputBuffer buffer)
    {
        final BoundingBox.Builder builder =
            BoundingBox.builder();

        return (builder.minLatitude(sDecimalCodec.decode(buffer))
                       .maxLatitude(sDecimalCodec.decode(buffer))
                       .minLongitude(sDecimalCodec.decode(buffer))
                       .maxLongitude(sDecimalCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (BoundingBox.class);
    } // end of encodedClass()

    /**
     * Encodes bounding box value to given buffer returning
     * output buffer.
     * @param value bounding box value to be encoded.
     * @param buffer encode bounding box value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final BoundingBox value,
                                  final EfsOutputBuffer buffer)
    {
        sDecimalCodec.encode(value.minLatitude, buffer);
        sDecimalCodec.encode(value.maxLatitude, buffer);
        sDecimalCodec.encode(value.minLongitude, buffer);
        sDecimalCodec.encode(value.maxLongitude, buffer);

        return (buffer);
    } // end of encode(BoundingBox, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns bounding box codec singleton.
     * @return bounding box codec singleton.
     */
    public static BoundingBoxCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class BoundingBoxCodec
