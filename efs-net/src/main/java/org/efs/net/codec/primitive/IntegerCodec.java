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

package org.efs.net.codec.primitive;

import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.codec.ICodec;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@code Integer} instance. This codec is used
 * if an event explicitly uses an {@code Integer} type field
 * rather than a {@code int} primitive.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class IntegerCodec
    implements ICodec<Integer>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Integer} codec.
     */
    private static final IntegerCodec sCodec =
        new IntegerCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private IntegerCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns integer object decoded from input buffer.
     * @param buffer contains encoded {@code Integer} at current
     * offset.
     * @return decoded {@code Integer} value.
     * @throws DecodeException
     * if encoded integer is invalid.
     */
    @Override
    public Integer decode(final EfsInputBuffer buffer)
    {
        return (buffer.getInt());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (Integer.class);
    } // end of encodedClass()

    /**
     * Encodes {@code Integer} value to buffer returning output
     * buffer.
     * @param value integer value to be encoded.
     * @param buffer encode integer value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Integer value,
                                  final EfsOutputBuffer buffer)
    {
        return (buffer.putInt(value));
    } // end of encode(Integer, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code Integer} codec singleton.
     * @return {@code Integer} codec singleton.
     */
    public static IntegerCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class IntegerCodec
