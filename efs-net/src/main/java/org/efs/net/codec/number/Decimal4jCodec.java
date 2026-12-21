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

import javax.annotation.concurrent.ThreadSafe;
import org.decimal4j.api.Decimal;
import org.decimal4j.factory.DecimalFactory;
import org.decimal4j.factory.Factories;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.ICodec;

/**
 * Encodes and decodes {@code decimal4j} values as an unscaled
 * {@code long} and their scale. Decoding selects the decimal
 * type using the encoded scale.
 *
 * @param <D> {@code decimal4j} decimal type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class Decimal4jCodec<D extends Decimal<?>>
    implements ICodec<D>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton decimal codec.
     */
    private static final Decimal4jCodec<?> sCodec =
        new Decimal4jCodec<>();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private Decimal4jCodec()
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
        return (Decimal.class);
    } // end of encodedClass()

    /**
     * Returns decimal value decoded from input buffer.
     * @param buffer contains encoded decimal value at current
     * offset.
     * @return decoded decimal value.
     * @throws DecodeException
     * if attempt to decode decimal instance failed.
     */
    @Override
    @SuppressWarnings ("unchecked")
    public D decode(final EfsInputBuffer buffer)
    {
        final D retval;

        try
        {
            final long unscaledValue = buffer.getLong();
            final int scale = buffer.getInt();
            final DecimalFactory<?> factory =
                Factories.getDecimalFactory(scale);

            retval = (D) factory.valueOfUnscaled(unscaledValue);
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "decimal decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes decimal value to given buffer returning output
     * buffer.
     * @param value decimal value to be encoded.
     * @param buffer encode decimal value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final D value,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(value.unscaledValue())
                  .putInt(value.getScale());
        }
        catch (Exception jex)
        {
            throw (new EncodeException("decimal encode failed"));
        }

        return (buffer);
    } // end of encode(D, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns decimal singleton codec.
     * @return decimal singleton codec.
     */
    public static Decimal4jCodec<? extends Decimal<?>> getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class Decimal4jCodec
