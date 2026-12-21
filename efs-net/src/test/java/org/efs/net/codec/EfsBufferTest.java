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

import java.nio.ByteBuffer;
import org.agrona.concurrent.UnsafeBuffer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.efs.net.EfsBuffer;
import org.efs.net.EfsInputBuffer;
import org.efs.net.EfsOutputBuffer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests {@code EfsInputBuffer} and {@code EfsOutputBuffer}
 * classes and their common base class {@code EfsBuffer}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class EfsBufferTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final int BUFFER_SIZE = 1_024; // bytes
    private static final byte[] BYTE_ARRAY =
        new byte[] {
            (byte) 10,
            (byte) 11,
            (byte) 12,
            (byte) 13,
            (byte) 14,
            (byte) 15
        };

    //-----------------------------------------------------------
    // Locals.
    //

    private UnsafeBuffer mBuffer;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Initialization.
    //

    @BeforeAll
    public static void setUpClass()
    {
    }

    @BeforeEach
    public void setUp()
    {
        final ByteBuffer bbuffer =
            ByteBuffer.allocate(BUFFER_SIZE);

        mBuffer = new UnsafeBuffer(bbuffer);
    } // end of setUp()

    //
    // end of JUnit Initialization.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Nested
    @DisplayName("Read-only buffer tests")
    public final class ReadOnlyBufferTests
    {
        @Test
        public void wrapNullBuffer()
        {
            final UnsafeBuffer buffer = null;
            final int offset = 0;
            final int length = 10;

            assertThatThrownBy(
                () -> EfsInputBuffer.wrap(offset, length, buffer))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EfsBuffer.NULL_BUFFER);
        } // end of wrapNullBuffer()

        @Test
        public void wrapNegativeOffset()
        {
            final UnsafeBuffer buffer = mBuffer;
            final int offset = -1;
            final int length = 10;

            assertThatThrownBy(
                () -> EfsInputBuffer.wrap(offset, length, buffer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_OFFSET);
        } // end of wrapNegativeOffset()

        @Test
        public void wrapNegativeLength()
        {
            final UnsafeBuffer buffer = mBuffer;
            final int offset = 10;
            final int length = -1;

            assertThatThrownBy(
                () -> EfsInputBuffer.wrap(offset, length, buffer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_LENGTH);
        } // end of wrapNegativeLength()

        @Test
        public void wrapSuccess()
        {
            final UnsafeBuffer buffer = mBuffer;
            final int offset = 0;
            final int length = 10;
            final EfsInputBuffer efsBuffer =
                EfsInputBuffer.wrap(offset, length, buffer);

            assertThat(efsBuffer).isNotNull();
            assertThat(efsBuffer.offset()).isEqualTo(offset);
            assertThat(efsBuffer.buffer()).isSameAs(buffer);
            assertThat(efsBuffer.minOffset()).isEqualTo(offset);
            assertThat(efsBuffer.maxOffset())
                .isEqualTo((offset + length) - 1);
        } // end of wrapSuccess()
    } // end of class ReadOnlyBufferTests

    @Nested
    @DisplayName("Writeable buffer tests")
    public final class WriteableBufferTests
    {
        @Test
        public void wrapNullBuffer()
        {
            final UnsafeBuffer buffer = null;
            final int offset = 0;

            assertThatThrownBy(
                () -> EfsOutputBuffer.wrap(offset, buffer))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EfsBuffer.NULL_BUFFER);
        } // end of wrapNullBuffer()

        @Test
        public void wrapNegativeOffset()
        {
            final UnsafeBuffer buffer = mBuffer;
            final int offset = -1;

            assertThatThrownBy(
                () -> EfsOutputBuffer.wrap(offset, buffer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_OFFSET);
        } // end of wrapNegativeOffset()

        @Test
        public void wrapOffsetTooBig()
        {
            final UnsafeBuffer buffer = mBuffer;
            final int offset = BUFFER_SIZE;

            assertThatThrownBy(
                () -> EfsOutputBuffer.wrap(offset, buffer))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.OFFSET_TOO_LARGE);
        } // end of wrapOffsetTooBig()

        @Test
        public void wrapSuccess()
        {
            final UnsafeBuffer buffer = mBuffer;
            final int offset = 0;
            final EfsOutputBuffer efsBuffer =
                EfsOutputBuffer.wrap(offset, buffer);

            assertThat(efsBuffer).isNotNull();
            assertThat(efsBuffer.offset()).isEqualTo(offset);
            assertThat(efsBuffer.buffer()).isSameAs(buffer);
        } // end of wrapSuccess()
    } // end of class WriteableBufferTests

    @Nested
    @DisplayName("Encode, decode object tests")
    public final class EncodeDecodeTests
    {
        @Test
        public void encodeDecode()
        {
            final boolean boolIn = true;
            final byte bIn = (byte) 123;
            final char cIn = 'z';
            final double dIn = 1234.4321d;
            final float fIn = 4321.1234f;
            final int iIn = 6420;
            final long lIn = 1234567890L;
            final short sIn = 12345;
            final byte[] aIn = BYTE_ARRAY;
            final int offsetIn;
            final boolean boolOut;
            final byte bOut;
            final char cOut;
            final double dOut;
            final float fOut;
            final int iOut;
            final long lOut;
            final short sOut;
            final byte[] aOut = new byte[aIn.length];
            final int offsetOut;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);
            final EfsInputBuffer readBuffer;

            writeBuffer.putBoolean(boolIn)
                       .putByte(bIn)
                       .putChar(cIn)
                       .putDouble(dIn)
                       .putFloat(fIn)
                       .putInt(iIn)
                       .putLong(lIn)
                       .putShort(sIn)
                       .putBytes(aIn);
            offsetIn = writeBuffer.offset();

            readBuffer =
                EfsInputBuffer.wrap(0, (offsetIn + 1), mBuffer);
            boolOut = readBuffer.getBoolean();
            bOut = readBuffer.getByte();
            cOut = readBuffer.getChar();
            dOut = readBuffer.getDouble();
            fOut = readBuffer.getFloat();
            iOut = readBuffer.getInt();
            lOut = readBuffer.getLong();
            sOut = readBuffer.getShort();
            readBuffer.getBytes(aOut);
            offsetOut = readBuffer.offset();

            assertThat(boolOut).isEqualTo(boolIn);
            assertThat(bOut).isEqualTo(bIn);
            assertThat(cOut).isEqualTo(cIn);
            assertThat(dOut).isEqualTo(dIn);
            assertThat(fOut).isEqualTo(fIn);
            assertThat(iOut).isEqualTo(iIn);
            assertThat(lOut).isEqualTo(lIn);
            assertThat(sOut).isEqualTo(sIn);
            assertThat(aOut).isEqualTo(aIn);
            assertThat(offsetOut).isEqualTo(offsetIn);
        } // end of encodeDecode()

        @Test
        public void encodeDecodeByteArray()
        {
            final byte[] aIn = BYTE_ARRAY;
            final int aOffset = 1;
            final int aLength = 3;
            final int offsetIn;
            final byte[] aOut = new byte[aLength];
            final int offsetOut;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);
            final EfsInputBuffer readBuffer;

            writeBuffer.putBytes(aIn, aOffset, aLength);
            offsetIn = writeBuffer.offset();

            readBuffer =
                EfsInputBuffer.wrap(0, (offsetIn + 1), mBuffer);
            readBuffer.getBytes(aOut);
            offsetOut = readBuffer.offset();

            for (int iIn = aOffset, iOut = 0;
                 iOut < aLength;
                 ++iIn, ++iOut)
            {
                assertThat(aOut[iOut]).isEqualTo(aIn[iIn]);
            }
            assertThat(offsetOut).isEqualTo(offsetIn);
        } // end of encodeDecodeByteArray()
    } // end of class EncodeDecodeTests

    @Nested
    @DisplayName("Encode, decode object tests")
    public final class ByteArrayTests
    {
        @Test
        public void decodeByteArrayNull()
        {
            final byte[] aOut = null;
            final EfsInputBuffer readBuffer =
                EfsInputBuffer.wrap(0, 4, mBuffer);

            assertThatThrownBy(() -> readBuffer.getBytes(aOut))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EfsBuffer.NULL_ARRAY);
        } // end of decodeByteArrayNull()

        @Test
        public void decodeByteArrayNull2()
        {
            final byte[] aOut = null;
            final int aOffset = 1;
            final int aLength = 3;
            final EfsInputBuffer readBuffer =
                EfsInputBuffer.wrap(0, 4, mBuffer);

            assertThatThrownBy(
                () -> readBuffer.getBytes(aOut, aOffset, aLength))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EfsBuffer.NULL_ARRAY);
        } // end of decodeByteArrayNull2()

        @Test
        public void decodeByteArrayOffsetNegative()
        {
            final byte[] aOut = BYTE_ARRAY;
            final int aOffset = -1;
            final int aLength = 3;
            final EfsInputBuffer readBuffer =
                EfsInputBuffer.wrap(0, 4, mBuffer);

            assertThatThrownBy(
                () -> readBuffer.getBytes(aOut, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_OFFSET);
        } // end of decodeByteArrayOffsetNegative()

        @Test
        public void decodeByteArrayOffsetTooLarge()
        {
            final byte[] aOut = BYTE_ARRAY;
            final int aOffset = (aOut.length + 1);
            final int aLength = 3;
            final EfsInputBuffer readBuffer =
                EfsInputBuffer.wrap(0, 4, mBuffer);

            assertThatThrownBy(
                () -> readBuffer.getBytes(aOut, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.OFFSET_TOO_LARGE);
        } // end of decodeByteArrayOffsetTooLarge()

        @Test
        public void decodeByteArrayLengthNegative()
        {
            final byte[] aOut = BYTE_ARRAY;
            final int aOffset = 1;
            final int aLength = -1;
            final EfsInputBuffer readBuffer =
                EfsInputBuffer.wrap(0, 4, mBuffer);

            assertThatThrownBy(
                () -> readBuffer.getBytes(aOut, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_LENGTH);
        } // end of decodeByteArrayLengthNegative()

        @Test
        public void decodeByteArrayLengthTooLarge()
        {
            final byte[] aOut = BYTE_ARRAY;
            final int aOffset = 1;
            final int aLength = aOut.length;
            final EfsInputBuffer readBuffer =
                EfsInputBuffer.wrap(0, 4, mBuffer);

            assertThatThrownBy(
                () -> readBuffer.getBytes(aOut, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.LENGTH_TOO_LARGE);
        } // end of decodeByteArrayLengthTooLarge()

        @Test
        public void encodeByteArrayNull()
        {
            final byte[] aIn = null;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            assertThatThrownBy(() -> writeBuffer.putBytes(aIn))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EfsBuffer.NULL_ARRAY);
        } // end of encodeByteArrayNull()

        @Test
        public void encodeByteArrayNull2()
        {
            final byte[] aIn = null;
            final int aOffset = 1;
            final int aLength = 3;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            assertThatThrownBy(
                () -> writeBuffer.putBytes(aIn, aOffset, aLength))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(EfsBuffer.NULL_ARRAY);
        } // end of encodeByteArrayNull2()

        @Test
        public void encodeByteArrayOffsetNegative()
        {
            final byte[] aIn = BYTE_ARRAY;
            final int aOffset = -1;
            final int aLength = 3;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            assertThatThrownBy(
                () -> writeBuffer.putBytes(aIn, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_OFFSET);
        } // end of encodeByteArrayOffsetNegative()

        @Test
        public void encodeByteArrayOffsetTooLarge()
        {
            final byte[] aIn = BYTE_ARRAY;
            final int aOffset = (aIn.length + 1);
            final int aLength = 3;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            assertThatThrownBy(
                () -> writeBuffer.putBytes(aIn, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.OFFSET_TOO_LARGE);
        } // end of encodeByteArrayOffsetTooLarge()

        @Test
        public void encodeByteArrayLengthNegative()
        {
            final byte[] aIn = BYTE_ARRAY;
            final int aOffset = 1;
            final int aLength = -1;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            assertThatThrownBy(
                () -> writeBuffer.putBytes(aIn, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.NEGATIVE_LENGTH);
        } // end of encodeByteArrayLengthNegative()

        @Test
        public void encodeByteArrayLengthTooLarge()
        {
            final byte[] aIn = BYTE_ARRAY;
            final int aOffset = 1;
            final int aLength = aIn.length;
            final EfsOutputBuffer writeBuffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            assertThatThrownBy(
                () -> writeBuffer.putBytes(aIn, aOffset, aLength))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EfsBuffer.LENGTH_TOO_LARGE);
        } // end of encodeByteArrayLengthTooLarge()
    } // end of class ByteArrayTests

    @Nested
    @DisplayName("Offset update tests")
    public final class OffsetUpdateTests
    {
        @Test
        public void setOffsetNegative()
        {
            final int minOffset = 0;
            final int length = mBuffer.capacity();
            final int maxOffset = (length - 1);
            final int offset = -1;
            final EfsOutputBuffer buffer =
                EfsOutputBuffer.wrap(0, mBuffer);
            final String text =
                String.format(EfsBuffer.INVALID_OFFSET,
                              offset,
                              minOffset,
                              maxOffset);

            assertThatThrownBy(() -> buffer.offset(offset))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(text);
        } // end of setOffsetNegative()

        @Test
        public void setOffsetTooLarge()
        {
            final int minOffset = 0;
            final int length = mBuffer.capacity();
            final int maxOffset = (length - 1);
            final int offset = mBuffer.capacity();
            final EfsOutputBuffer buffer =
                EfsOutputBuffer.wrap(minOffset, mBuffer);
            final String text =
                String.format(EfsBuffer.INVALID_OFFSET,
                              offset,
                              minOffset,
                              maxOffset);

            assertThatThrownBy(() -> buffer.offset(offset))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(text);
        } // end of setOffsetTooLarge()

        @Test
        public void setOffset()
        {
            final int initOffset;
            final int nextOffset = 16;
            final int prevOffset;
            final EfsOutputBuffer buffer =
                EfsOutputBuffer.wrap(0, mBuffer);

            initOffset = buffer.offset();
            prevOffset = buffer.offset(nextOffset);

            assertThat(prevOffset).isEqualTo(initOffset);
            assertThat(buffer.offset()).isEqualTo(nextOffset);
        } // end of setOffset()
    } // end of class OffsetUpdateTests

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------
} // end of class EfsBufferTest