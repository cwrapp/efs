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

import org.efs.net.exception.EncodeException;
import org.efs.net.exception.DecodeException;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsEventHeader;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;

/**
 * {@link EfsEventHeader} encoder/decoder. Total encoded size
 * is 16 bytes: 8 byte event identifier and 8 byte event version.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class EfsEventHeaderCodec
    implements ICodec<EfsEventHeader>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton event header codec.
     */
    private static final EfsEventHeaderCodec sCodec =
        new EfsEventHeaderCodec();

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private EfsEventHeaderCodec()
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
        return (EfsEventHeader.class);
    } // end of encodedClass()

    /**
     * Returns an efs event header decoded from the given input
     * buffer.
     * @param buffer contains encoded event header.
     * @throws DecodeException
     * if event header decode fails.
     */
    @Override
    public EfsEventHeader decode(final EfsInputBuffer buffer)
    {
        final EfsEventHeader retval;

        try
        {
            retval = new EfsEventHeader(buffer.getLong(),
                buffer.getLong());
        }
        catch (Exception jex)
        {
            throw (
                new DecodeException(
                    "event header decode failed", jex));
        }

        return (retval);
    } // end of decode(EfsInputBuffer)

    /**
     * {@inheritDoc}
     */
    @Override
    public EfsOutputBuffer encode(final EfsEventHeader header,
                                  final EfsOutputBuffer buffer)
    {
        try
        {
            buffer.putLong(header.getEventId())
                  .putLong(header.getEventVersion());
        }
        catch (Exception jex)
        {
            throw (
                new EncodeException(
                    "event header encode failed"));
        }

        return (buffer);
    } // end of encode(EfsEventHeader, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns efs event header singleton codec.
     * @return efs event header singleton codec.
     */
    public static EfsEventHeaderCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class EfsEventHeaderCodec
