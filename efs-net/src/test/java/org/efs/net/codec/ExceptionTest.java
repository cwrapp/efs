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

import static org.assertj.core.api.Assertions.assertThat;
import org.efs.net.exception.DecodeException;
import org.efs.net.exception.EncodeException;
import org.junit.jupiter.api.Test;

/**
 * Exercises {@code DecodeException} and {@code EncodeException}
 * classes.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class ExceptionTest
{
//---------------------------------------------------------------
// Member data.
//

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Test
    public void decodeExceptionNoArgCtorTest()
    {
        final DecodeException decodex = new DecodeException();

        assertThat(decodex).isNotNull();
    } // end of decodeExceptionNoArgCtorTest()

    @Test
    public void encodeExceptionNoArgCtorTest()
    {
        final EncodeException encodex = new EncodeException();

        assertThat(encodex).isNotNull();
    } // end of encodeExceptionNoArgCtorTest()

    @Test
    public void noEncoderFoundExceptionTest()
    {
        final Class<Boolean> clazz = Boolean.class;
        final EncodeException.NoEncoderFound noex =
            new EncodeException.NoEncoderFound(clazz);
        final String text =
            String.format("no encoder found for class %s",
                          clazz.getName());

        assertThat(noex).isNotNull();
        assertThat(noex.targetClass()).isSameAs(clazz);
        assertThat(noex).hasMessage(text);
    } // end of noEncoderFoundExceptionTest()

    @Test
    public void nullFieldExceptionTest()
    {
        final Class<Boolean> clazz = Boolean.class;
        final String field = "getValue";
        final EncodeException.Null nullex =
            new EncodeException.Null(clazz, field);
        final String text =
            String.format("%s.%s is null",
                          clazz.getName(),
                          field);

        assertThat(nullex).isNotNull();
        assertThat(nullex.targetClass()).isSameAs(clazz);
        assertThat(nullex.field()).isSameAs(field);
        assertThat(nullex).hasMessage(text);
    } // end of nullFieldExceptionTest()

    @Test
    public void extractOutOfBoundsTest()
    {
        final int initialOffset = 24;
        final int extractLength = 32;
        final int offsetLimit = 48;
        final DecodeException.ExtractOutOfBounds decodex =
            new DecodeException.ExtractOutOfBounds(
                initialOffset, extractLength, offsetLimit);

        assertThat(decodex.initialOffset())
            .isEqualTo(initialOffset);
        assertThat(decodex.extractLength())
            .isEqualTo(extractLength);
        assertThat(decodex.offsetLimit())
            .isEqualTo(offsetLimit);
        assertThat(decodex)
            .hasMessage(DecodeException.EXTRACT_OOB,
                        (initialOffset + extractLength),
                        offsetLimit);
    } // end of extractOutOfBoundsTest()

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------
} // end of class ExceptionTest