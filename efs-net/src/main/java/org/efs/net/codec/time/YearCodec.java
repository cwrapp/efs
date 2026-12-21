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

import java.time.Year;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes, decodes {@code Year} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class YearCodec
    implements ICodec<Year>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Year} codec.
     */
    private static final YearCodec sCodec = new YearCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private YearCodec()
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
        return (Year.class);
    } // end of encodedClass()

    /**
     * Returns year value decoded from input buffer.
     * @param buffer contains encoded year value at current
     * offset.
     * @return decoded year value.
     * @throws DecodeException
     * if {@code buffer} contains an invalid {@code Year}
     * encoding.
     */
    @Override
    public Year decode(final EfsInputBuffer buffer)
    {
        final Year retval;

        try
        {
            retval = Year.of(buffer.getInt());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException("Year decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes year value to given buffer returning output
     * buffer.
     * @param value year value to be encoded.
     * @param buffer encode year value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Year value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putInt(value.getValue());
        }
        catch (Exception jex)
        {
            throw (new EncodeException("Year encode failed"));
        }

        return (buffer);
    } // end of encode(Year, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns year singleton codec.
     * @return year singleton codec.
     */
    public static YearCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class YearCodec
