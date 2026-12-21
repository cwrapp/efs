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

import java.time.Duration;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Used to encode, decode a {@code Duration} value.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class DurationCodec
    implements ICodec<Duration>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton duration codec.
     */
    private static final DurationCodec sCodec =
        new DurationCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private DurationCodec()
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
        return (Duration.class);
    } // end of encodedClass()

    /**
     * Returns duration value decoded from input buffer.
     * {@code Duration} is encoded as seconds with nanosecond
     * adjustment. Both values are encoded as {@code long}s.
     * @param buffer contains encoded duration value at current
     * offset.
     * @return decoded duration value.
     * @throws DecodeException
     * if attempt to decode duration fails.
     */
    @Override
    public Duration decode(final EfsInputBuffer buffer)
    {
        final Duration retval;

        try
        {
            retval = Duration.ofSeconds(buffer.getLong(),
                                        buffer.getLong());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "duration decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes duration value to given buffer. {@code Duration}
     * is encoded as seconds with nanosecond adjustment. Both
     * values are encoded as {@code long}s.
     * @param value duration value to be encoded.
     * @param buffer write encoded duration value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Duration value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(value.getSeconds())
                  .putLong(value.getNano());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("Duration encode failed"));
        }

        return (buffer);
    } // end of encode(Duration, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns duration singleton codec.
     * @return duration singleton codec.
     */
    public static DurationCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class DurationCodec
