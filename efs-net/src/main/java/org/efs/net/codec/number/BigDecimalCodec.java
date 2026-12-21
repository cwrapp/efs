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

package org.efs.net.codec.number;

import java.math.BigDecimal;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Responsible for encoding, decoding {@code BigDecimal}
 * instances. Uses {@link BigIntegerCodec} to encode
 * {@link BigDecimal#unscaledValue()}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class BigDecimalCodec
    implements ICodec<BigDecimal>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code BigDecimal} codec.
     */
    private static final BigDecimalCodec sCodec =
        new BigDecimalCodec();

    /**
     * {@link BigIntegerCodec} instance used to encode/decode
     * unscaled value.
     */
    private static final BigIntegerCodec sBigIntegerCodec =
        BigIntegerCodec.getCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private BigDecimalCodec()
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
        return (BigDecimal.class);
    } // end of encodedClass()

    /**
     * {@inheritDoc}
     */
    @Override
    public BigDecimal decode(final EfsInputBuffer buffer)
    {
        final BigDecimal retval;

        try
        {
            retval =
                new BigDecimal(sBigIntegerCodec.decode(buffer),
                    buffer.getInt());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException("invalid BigDecimal", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public EfsOutputBuffer encode(final BigDecimal value,
                                  final EfsOutputBuffer buffer)
    {
        sBigIntegerCodec.encode(value.unscaledValue(), buffer);

        try
        {
            buffer.putInt(value.scale());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(
                    "BigDecimal encoding failed"));
        }

        return (buffer);
    } // end of encode(BigDecimal, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code BigDecimal} singleton codec.
     * @return {@code BigDecimal} singleton codec.
     */
    public static BigDecimalCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class BigDecimalCodec
