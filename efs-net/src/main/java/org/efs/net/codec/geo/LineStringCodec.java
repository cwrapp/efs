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
import net.sf.eBusx.geo.LineString;
import net.sf.eBusx.geo.Position;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ArrayCodec;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@link LineString} instance. Supports line
 * strings with up to {@link #MAX_POSITIONS}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class LineStringCodec
    implements ICodec<LineString>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * If an input buffer contains an invalid line string,
     * then a {@code DecodeException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_GEOOBJECT =
        "LineString decode failure";

    /**
     * Maximum number of positions allowed in a line string is
     * {@value}.
     */
    public static final int MAX_POSITIONS = 65_536;

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code LineString} codec.
     */
    private static final LineStringCodec sCodec =
        new LineStringCodec();

    /**
     * Array codec used to encode, decode line string positions.
     */
    private static final ArrayCodec<Position, PositionCodec> sPositionsCodec =
        ArrayCodec.getCodec(Position.class,
                            PositionCodec.getCodec(),
                            MAX_POSITIONS);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private LineStringCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns line string value decoded from input buffer.
     * @param buffer contains encoded line string at current
     * offset.
     * @return decoded bounding box.
     * @throws DecodeException
     * if encoded bounding box is invalid.
     */
    @Override
    public LineString decode(final EfsInputBuffer buffer)
    {
        final LineString.Builder builder = LineString.builder();

        return (builder.addAll(sPositionsCodec.decode(buffer))
                       .build());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (LineString.class);
    } // end of encodedClass()

    /**
     * Encodes line string value to given buffer returning output
     * buffer.
     * @param value line string value to be encoded.
     * @param buffer encode line string value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final LineString value,
                                  final EfsOutputBuffer buffer)
    {
        return (sPositionsCodec.encode(value.positions, buffer));
    } // end of encode(LineString, EfsOutputBuffer)`

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns line string codec singleton.
     * @return line string codec singleton.
     */
    public static LineStringCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class LineStringCodec
