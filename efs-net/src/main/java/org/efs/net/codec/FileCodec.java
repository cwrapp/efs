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

import java.io.File;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import javax.annotation.concurrent.ThreadSafe;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.EncodeException;

/**
 * Encodes, decodes {@code File} instance.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ThreadSafe
public final class FileCodec
    implements ICodec<File>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    /**
     * Encode file names in ASCII.
     */
    private static final Charset FILE_CHARSET =
        StandardCharsets.UTF_8;

    /**
     * ASCII-encoded file name may not exceed {@value} bytes.
     */
    private static final int MAX_FILE_NAME_SIZE = 1_025;

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Singleton file codec.
     */
    private static final FileCodec sCodec = new FileCodec();

    /**
     * {@code String} codec used to encode, decode file path.
     */
    private static final StringCodec sStringCodec =
        StringCodec.getCodec(FILE_CHARSET, MAX_FILE_NAME_SIZE);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Private constructor used to create singleton instance.
     */
    private FileCodec()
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
        return (File.class);
    } // end of encodedClass()

    /**
     * Returns file value decoded from input buffer.
     * @param buffer contains encoded file path at current
     * offset.
     * @return decoded file value.
     */
    @Override
    public File decode(final EfsInputBuffer buffer)
    {
        final String path = sStringCodec.decode(buffer);

        return (new File(path));
    } // end of decode(EfsInputBuffer)

    /**
     * Encodes file path to given buffer returning output
     * buffer.
     * @param value file value to be encoded.
     * @param buffer encode file path to this buffer.
     * @return {@code buffer}.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    @Override
    public EfsOutputBuffer encode(final File value,
                                  final EfsOutputBuffer buffer)
    {
        return (sStringCodec.encode(value.getPath(), buffer));
    } // end of encode(File, EfsOutputBuffer)

    //
    // end of ICodec Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns file codec singleton.
     * @return singleton file codec.
     */
    public static FileCodec getCodec()
    {
        return (sCodec);
    } // end of getCodec()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class FileCodec
