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

import java.time.YearMonth;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code YearMonth} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class YearMonthCodec
    implements ICodec<YearMonth>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code YearMonth} codec.
     */
    private static final YearMonthCodec sCodec =
        new YearMonthCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private YearMonthCodec()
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
        return (YearMonth.class);
    } // end of encodedClass()

    /**
     * Returns year/month value decoded from input buffer.
     * @param buffer contains encoded year/month value at current
     * offset.
     * @return decoded year/month value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code YearMonth}
     * encoding.
     */
    @Override
    public YearMonth decode(final EfsInputBuffer buffer)
    {
        final YearMonth retval;

        try
        {
            retval =
                YearMonth.of(buffer.getInt(), buffer.getInt());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "YearMonth decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes year/month value to given buffer returning output
     * buffer.
     * @param value year/month value to be encoded.
     * @param buffer encode year/month to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final YearMonth value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putInt(value.getYear())
                  .putInt(value.getMonthValue());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException("YearMonth encode failed"));
        }

        return (buffer);
    } // end of encode(YearMonth, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns year/month singleton codec.
     * @return year/month singleton codec.
     */
    public static YearMonthCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class YearMonthCodec
