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

import java.time.MonthDay;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code MonthDay} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class MonthDayCodec
    implements ICodec<MonthDay>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code MonthDay} codec.
     */
    private static final MonthDayCodec sCodec =
        new MonthDayCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private MonthDayCodec()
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
        return (MonthDay.class);
    } // end of encodedClass()

    /**
     * Returns month/day value decoded from input buffer.
     * @param buffer contains encoded month/day value at current
     * offset.
     * @return decoded month/day value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code MonthDay}
     * encoding.
     */
    @Override
    public MonthDay decode(final EfsInputBuffer buffer)
    {
        final MonthDay retval;

        try
        {
            retval =
                MonthDay.of(buffer.getInt(), buffer.getInt());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "MonthDay decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes month/day value to given buffer returning output
     * buffer.
     * @param value month/day value to be encoded.
     * @param buffer write encoded month/day value to this
     * buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final MonthDay value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putInt(value.getMonthValue())
                  .putInt(value.getDayOfMonth());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("MonthDay encode failed"));
        }

        return (buffer);
    } // end of encode(MonthDay, EfsOutputBuffer)


    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns month/day singleton codec.
     * @return month/day singleton codec.
     */
    public static MonthDayCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class MonthDayCodec
