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

import java.time.LocalTime;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code LocalTime} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class LocalTimeCodec
    implements ICodec<LocalTime>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code LocalTime} codec.
     */
    private static final LocalTimeCodec sCodec =
        new LocalTimeCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private LocalTimeCodec()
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
        return (LocalTime.class);
    } // end of encodedClass()

    /**
     * Returns {@code LocalTime} value decoded from input buffer.
     * @param buffer contains encoded local time value at
     * current offset.
     * @return decoded {@code LocalTime} value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code LocalTime}
     * encoding.
     */
    @Override
    public LocalTime decode(final EfsInputBuffer buffer)
    {
        final LocalTime retval;

        try
        {
            retval = LocalTime.ofNanoOfDay(buffer.getLong());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "DateTime decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encode local time to given buffer as
     * {@code LocalTime.toNanoOfDay()}.
     * @param value local time value to be encoded.
     * @param buffer write encoded local time value to this
     * buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final LocalTime value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(value.toNanoOfDay());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("LocalTime encode failed"));
        }

        return (buffer);
    } // end of encode(LocalTime, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * REturns {@code LocalTime} singleton codec.
     * @return {@code LocalTime} singleton codec.
     */
    public static LocalTimeCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class LocalTimeCodec
