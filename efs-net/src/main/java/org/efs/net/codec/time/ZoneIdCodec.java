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

import java.time.ZoneId;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;
import org.efs.net.codec.StringCodec;

/**
 * Encodes, decodes {@code ZoneIdCodec} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class ZoneIdCodec
    implements ICodec<ZoneId>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Maximum allowed zone ID length is {@value} bytes/
     */
    private static final int MAX_ZONE_ID_SIZE = 64;

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code ZoneId} codec.
     */
    private static final ZoneIdCodec sCodec = new ZoneIdCodec();

    /**
     * {@code String} codec.
     */
    private static final StringCodec sStringCodec =
        StringCodec.getCodec(
            StringCodec.DEFAULT_CHARSET, MAX_ZONE_ID_SIZE);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private ZoneIdCodec()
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
        return (ZoneId.class);
    } // end of encodedClass()

    /**
     * Returns zone identifier value decoded from input buffer.
     * @param buffer contains encoded zone identifier value at
     * current offset.
     * @return zone identifier value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code ZoneId}
     * encoding.
     */
    @Override
    public ZoneId decode(final EfsInputBuffer buffer)
    {
        final String text = sStringCodec.decode(buffer);
        final ZoneId retval;

        try
        {
            retval = ZoneId.of(text);
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "ZoneId decode failure", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes zone identifier value to given buffer returning
     * output buffer.
     * @param value zone identifier to be encoded.
     * @param buffer encoded zone identifier value to this
     * buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final ZoneId value,
                                  final EfsOutputBuffer buffer)
    {
        return (sStringCodec.encode(value.getId(), buffer));
    } // end of encode(ZoneId, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns zone identifier singleton codec.
     * @return zone identifier singleton codec.
     */
    public static ZoneIdCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class ZoneIdCodec
