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

import java.time.Period;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code Period} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class PeriodCodec
    implements ICodec<Period>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Period} codec.
     */
    private static final PeriodCodec sCodec = new PeriodCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private PeriodCodec()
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
        return (Period.class);
    } // end of encodedClass()

    /**
     * Returns period value decoded from input buffer.
     * @param buffer contains encoded period value at current
     * offset.
     * @return decoded period value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code Period}
     * encoding.
     */
    @Override
    public Period decode(final EfsInputBuffer buffer)
    {
        final Period retval;

        try
        {
            retval = Period.of(buffer.getInt(),
                               buffer.getInt(),
                               buffer.getInt());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "Period decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes period value to given buffer returning output
     * buffer.
     * @param value period value to be encoded.
     * @param buffer encode period value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Period value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putInt(value.getYears())
                  .putInt(value.getMonths())
                  .putInt(value.getDays());
        }
        catch (Exception jex)
        {
            throw (new EncodeException("Period encode failed"));
        }

        return (buffer);
    } // end of encode(Period, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns period singleton codec.
     * @return period singleton codec.
     */
    public static PeriodCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class PeriodCodec
