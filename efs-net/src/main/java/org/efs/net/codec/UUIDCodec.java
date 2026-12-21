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

package org.efs.net.codec;

import org.efs.net.exception.EncodeException;
import org.efs.net.exception.DecodeException;
import java.util.UUID;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;

/**
 * Encodes, decodes {@code UUID} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class UUIDCodec
    implements ICodec<UUID>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code UUID} codec.
     */
    private static final UUIDCodec sCodec = new UUIDCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private UUIDCodec()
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
        return (UUID.class);
    } // end of encodedClass()

    /**
     * Returns UUID value decoded from input buffer.
     * @param buffer contains encoded UUID value at current
     * offset.
     * @return decode UUID.
     * @throws DecodeException
     * if {@code buffer} contains an invalid UUID.
     */
    @Override
    public UUID decode(final EfsInputBuffer buffer)
    {
        final UUID retval;

        try
        {
            retval =
                new UUID(buffer.getLong(), buffer.getLong());
        }
        catch (Exception jex)
        {
            throw (new DecodeException("invalid UUID", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes UUID most significant and least significant bits
     * to given buffer returning output buffer.
     * @param value UUID value to be encoded.
     * @param buffer encode UUID value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final UUID value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(value.getMostSignificantBits())
                  .putLong(value.getLeastSignificantBits());
        }
        catch (Exception jex)
        {
            throw (new EncodeException("UUID encode failed"));
        }

        return (buffer);
    } // end of encode(UUID, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns UUID codec singleton.
     * @return UUID codec singleton.
     */
    public static UUIDCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class UUIDCodec
