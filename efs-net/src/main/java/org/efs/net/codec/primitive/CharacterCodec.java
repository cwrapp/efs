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
 * Encodes, decodes {@code Character} instance. This codec is
 * used if an event explicitly uses a {@code Character} type
 * field rather than a {@code char} primitive.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class CharacterCodec
    implements ICodec<Character>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code Character} codec.
     */
    private static final CharacterCodec sCodec =
        new CharacterCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private CharacterCodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns character object decoded from input buffer.
     * @param buffer contains encoded {@code Character} at
     * current offset.
     * @return decoded {@code Character} value.
     * @throws DecodeException
     * if encoded character is invalid.
     */
    @Override
    public Character decode(final EfsInputBuffer buffer)
    {
        return (buffer.getChar());
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (Character.class);
    } // end of encodedClass()

    /**
     * Encodes {@code Character} value to buffer returning output
     * buffer.
     * @param value character value to be encoded.
     * @param buffer encode character value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final Character value,
                                  final EfsOutputBuffer buffer)
    {
        return (buffer.putChar(value));
    } // end of encode(Character, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code Character} codec singleton.
     * @return {@code Character} codec singleton.
     */
    public static CharacterCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class CharacterCodec
