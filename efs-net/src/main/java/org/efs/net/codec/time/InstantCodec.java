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

import java.time.Instant;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code Instant} values.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class InstantCodec
    implements ICodec<Instant>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton instant codec.
     */
    private static final InstantCodec sCodec =
        new InstantCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private InstantCodec()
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
        return (Instant.class);
    } // end of encodedClass()

    /**
     * Returns instance value decoded from input buffer.
     * @param buffer contains encoded instant value at current
     * offset.
     * @return decoded instant value.
     * @throws DecodeException
     * if attempt to decode instant value fails.
     */
    @Override
    public Instant decode(final EfsInputBuffer buffer)
    {
        final Instant retval;

        try
        {
            retval = Instant.ofEpochSecond(buffer.getLong(),
                                           buffer.getLong());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "Instant decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes instant value to given buffer as epoch second and
     * nanosecond remainder.
     * @param value instant value to be encoded.
     * @param buffer write encoded instant value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Instant value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(value.getEpochSecond())
                  .putLong(value.getNano());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("Instant encode failed", jex));
        }

        return (buffer);
    } // end of encode(Instant, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns instant singleton codec.
     * @return instant singleton codec.
     */
    public static InstantCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class InstantCodec
