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

package org.efs.net.codec.time;

import java.time.ZoneOffset;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code ZoneOffset} instances.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ZoneOffsetCodec
    implements ICodec<ZoneOffset>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code ZoneOffset} condec.
     */
    private static final ZoneOffsetCodec sCodec =
        new ZoneOffsetCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private ZoneOffsetCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (ZoneOffset.class);
    } // end of encodedClass()

    /**
     * Returns zone offset value decoded from input buffer.
     * @param buffer contains encoded zone offset value at
     * current offset.
     * @return decoded zone offset.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code ZoneOffset}
     * encoding.
     */
    @Override
    public ZoneOffset decode(final EfsInputBuffer buffer)
    {
        final ZoneOffset retval;

        try
        {
            retval = ZoneOffset.ofTotalSeconds(buffer.getInt());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "ZoneOffset decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes zone offset value to given buffer.
     * @param value zone offset value to be encoded.
     * @param buffer write encoded zone offset value to this
     * buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final ZoneOffset value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putInt(value.getTotalSeconds());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(
                    "ZoneOffset encode failed"));
        }

        return (buffer);
    } // end of encode(ZoneOffset, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns zone offset singleton codec.
     * @return zone offset singleton codec.
     */
    public static ZoneOffsetCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ZoneOffsetCodec
