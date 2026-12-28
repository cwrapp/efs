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
 * Encodes, decodes {@code Boolean} instance. This codec is used
 * if an event explicitly uses a {@code Boolean} type field
 * rather than a {@code boolean} primitive.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class BooleanCodec
    implements ICodec<Boolean>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Boolean} codec.
     */
    private static final BooleanCodec sCodec =
        new BooleanCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private BooleanCodec()
    {
    } // end of BooleanCodec()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns boolean object decoded from input buffer.
     * @param buffer contains encoded {@code Boolean} at current
     * offset.
     * @return decoded {@code Boolean} value.
     * @throws DecodeException
     * if encoded boolean is invalid.
     */
    @Override
    public Boolean decode(final EfsInputBuffer buffer)
    {
        return (buffer.getBoolean());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (Boolean.class);
    } // end of encodedClass()

    /**
     * Encodes {@code Boolean} value to buffer returning output
     * buffer.
     * @param value boolean value to be encoded.
     * @param buffer encode boolean value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Boolean value,
                                  final EfsOutputBuffer buffer)
    {
        return (buffer.putBoolean(value));
    } // end of encode(Boolean, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code Boolean} codec singleton.
     * @return {@code Boolean} codec singleton.
     */
    public static BooleanCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class BooleanCodec
