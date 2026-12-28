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

package org.efs.net.codec;

import java.net.URI;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@code URI} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class URICodec
    implements ICodec<URI>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * UTF-8-encoded URI name may not exceed {@value} bytes.
     */
    public static final int MAX_URI_SIZE = 2_048;

    //
    // Exception messages.
    //

    /**
     * If encoded URI is invalid, then a
     * {@code DecodeException} is thrown with message {@value}.
     */
    public static final String INVALID_URI =
        "invalid URI \"%s\"";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton {@code URI} codec.
     */
    private static final URICodec sCodec = new URICodec();

    /**
     * {@code String} codec used to encode, decode URI.
     */
    private static final StringCodec sStringCodec =
        StringCodec.getCodec(
            StringCodec.DEFAULT_CHARSET, MAX_URI_SIZE);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private URICodec()
    {}

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // ICodec Interface Implementation.
    //

    /**
     * Returns URI value decoded from input buffer.
     * @param buffer contains encoded URI at current offset.
     * @return decoded URI value.
     * @throws DecodeException
     * if encoded URI string is invalid.
     */
    @Override
    public URI decode(final EfsInputBuffer buffer)
    {
        final String value = sStringCodec.decode(buffer);
        final URI retval;

        try
        {
            retval = URI.create(value);
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    String.format(INVALID_URI, value), jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public Class<?> encodedClass()
    {
        return (URI.class);
    } // end of encodedClass()

    /**
     * Encodes URI value to given buffer returning output buffer.
     * @param value URI value to be encoded.
     * @param buffer encode URI value to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final URI value,
                                  final EfsOutputBuffer buffer)
    {
        return (sStringCodec.encode(value.toString(), buffer));
    } // end of encode(URI, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns URI codec singleton.
     * @return URI codec singleton.
     */
    public static URICodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class URICodec
