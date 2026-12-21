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

package org.efs.net;

import org.agrona.concurrent.UnsafeBuffer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.efs.event.IEfsEvent;
import org.efs.event.annotation.EfsEventInfo;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.IEncoder;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link EfsEncoder}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class EfsEncoderTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final long EVENT_ID = 101L;
    private static final long EVENT_VERSION = 2L;
    private static final int BUFFER_SIZE = 64;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Test
    public void testAddHasAndRemoveEncoder()
    {
        final EfsEncoder encoder = new EfsEncoder();
        final TestEventEncoder eventEncoder = new TestEventEncoder();

        assertThat(encoder.hasEncoder(EVENT_ID, EVENT_VERSION))
            .isFalse();

        encoder.addEncoder(eventEncoder);

        assertThat(encoder.hasEncoder(EVENT_ID, EVENT_VERSION))
            .isTrue();
        assertThatThrownBy(() -> encoder.addEncoder(eventEncoder))
            .isInstanceOf(IllegalStateException.class);

        encoder.removeEncoder(new OtherTestEventEncoder());
        assertThat(encoder.hasEncoder(EVENT_ID, EVENT_VERSION))
            .isTrue();

        encoder.removeEncoder(eventEncoder);
        assertThat(encoder.hasEncoder(EVENT_ID, EVENT_VERSION))
            .isFalse();
        encoder.removeEncoder(eventEncoder);
    } // end of testAddHasAndRemoveEncoder()

    @Test
    public void testAddAndRemoveNullEncoder()
    {
        final EfsEncoder encoder = new EfsEncoder();

        assertThatThrownBy(() -> encoder.addEncoder(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsEncoder.NULL_ENCODER);
        assertThatThrownBy(() -> encoder.removeEncoder(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsEncoder.NULL_ENCODER);
    } // end of testAddAndRemoveNullEncoder()

    @Test
    public void testEncodeEvent()
    {
        final EfsEncoder encoder = new EfsEncoder();
        final TestEvent event = new TestEvent(8765);
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);
        final int encodedSize;

        encoder.addEncoder(new TestEventEncoder());
        encodedSize = encoder.encode(event, buffer);

        assertThat(encodedSize)
            .isEqualTo(Long.BYTES * 2 + Integer.BYTES);
        assertThat(buffer.getLong(0))
            .isEqualTo(EVENT_ID);
        assertThat(buffer.getLong(Long.BYTES))
            .isEqualTo(EVENT_VERSION);
        assertThat(buffer.getInt(Long.BYTES * 2))
            .isEqualTo(event.mValue);
    } // end of testEncodeEvent()

    @Test
    public void testEncodeUnknownEvent()
    {
        final EfsEncoder encoder = new EfsEncoder();
        final UnknownTestEvent event = new UnknownTestEvent();
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);
        final String text =
            String.format("no encoder found for class %s",
                          UnknownTestEvent.class.getName());

        assertThatThrownBy(() -> encoder.encode(event, buffer))
            .isInstanceOf(EncodeException.NoEncoderFound.class)
            .hasMessage(text);
    } // end of testEncodeUnknownEvent()

    @Test
    public void testEncodeNullArguments()
    {
        final EfsEncoder encoder = new EfsEncoder();
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);

        assertThatThrownBy(() -> encoder.encode(null, buffer))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsEncoder.NULL_EVENT);
        assertThatThrownBy(
            () -> encoder.encode(new TestEvent(1), null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsEncoder.NULL_BUFFER);
    } // end of testEncodeNullArguments()

    @Test
    public void testGenerateKey()
    {
        final var key = EfsEncoder.generateKey(TestEvent.class);

        assertThat(key.key(0)).isEqualTo(EVENT_ID);
        assertThat(key.key(1)).isEqualTo(EVENT_VERSION);
    } // end of testGenerateKey()

    @Test
    public void testGenerateKeyMissingEventInfo()
    {
        final String text =
            String.format(EfsEncoder.MISSING_EVENT_INFO,
                          UnannotatedTestEvent.class.getName());

        assertThatThrownBy(
            () -> EfsEncoder.generateKey(UnannotatedTestEvent.class))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(text);
    } // end of testGenerateKeyMissingEventInfo()

    @Test
    public void testGenerateKeyInvalidEventId()
    {
        final String text =
            String.format(EfsEncoder.INVALID_EVENT_ID,
                          InvalidIdTestEvent.class.getName(),
                          0L);

        assertThatThrownBy(
            () -> EfsEncoder.generateKey(InvalidIdTestEvent.class))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(text);
    } // end of testGenerateKeyInvalidEventId()

    @Test
    public void testGenerateKeyInvalidEventVersion()
    {
        final String text =
            String.format(EfsEncoder.INVALID_EVENT_VERSION,
                          InvalidVersionTestEvent.class.getName(),
                          0L);

        assertThatThrownBy(
            () -> EfsEncoder.generateKey(InvalidVersionTestEvent.class))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(text);
    } // end of testGenerateKeyInvalidEventVersion()

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------

//---------------------------------------------------------------
// Inner classes.
//

    @EfsEventInfo(eventId = EVENT_ID, eventVersion = EVENT_VERSION)
    private static final class TestEvent
        implements IEfsEvent
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        private final int mValue;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private TestEvent(final int value)
        {
            mValue = value;
        } // end of TestEvent(int)

        //
        // end of Constructors.
        //-------------------------------------------------------
    } // end of class TestEvent

    @EfsEventInfo(eventId = EVENT_ID + 1L, eventVersion = EVENT_VERSION)
    private static final class UnknownTestEvent
        implements IEfsEvent
    {}

    @EfsEventInfo(eventId = 0L, eventVersion = EVENT_VERSION)
    private static final class InvalidIdTestEvent
        implements IEfsEvent
    {}

    @EfsEventInfo(eventId = EVENT_ID, eventVersion = 0L)
    private static final class InvalidVersionTestEvent
        implements IEfsEvent
    {}

    private static final class UnannotatedTestEvent
        implements IEfsEvent
    {}

    private static final class TestEventEncoder
        implements IEncoder<TestEvent>
    {
    //-----------------------------------------------------------
    // Member data.
    //

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // IEncoder Interface Implementation.
        //

        @Override
        public long eventId()
        {
            return (EVENT_ID);
        } // end of eventId()

        @Override
        public long eventVersion()
        {
            return (EVENT_VERSION);
        } // end of eventVersion()

        @Override
        public Class<?> encodedClass()
        {
            return (TestEvent.class);
        } // end of encodedClass()

        @Override
        public EfsOutputBuffer encode(final TestEvent event,
                                      final EfsOutputBuffer buffer)
        {
            try
            {
                buffer.putInt(event.mValue);
            }
            catch (Exception jex)
            {
                throw (
                    new EncodeException(
                        "TestEvent encode failed"));
            }

            return (buffer);
        } // end of encode(TestEvent, EfsOutputBuffer)

        //
        // end of IEncoder Interface Implementation.
        //-------------------------------------------------------
    } // end of class TestEventEncoder

    private static final class OtherTestEventEncoder
        implements IEncoder<TestEvent>
    {
    //-----------------------------------------------------------
    // Member data.
    //

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // IEncoder Interface Implementation.
        //

        @Override
        public long eventId()
        {
            return (EVENT_ID + 1L);
        } // end of eventId

        @Override
        public long eventVersion()
        {
            return (EVENT_VERSION);
        } // end of eventVersion

        @Override
        public Class<?> encodedClass()
        {
            return (TestEvent.class);
        } // end of encodedClass()

        @Override
        public EfsOutputBuffer encode(final TestEvent event,
                                      final EfsOutputBuffer buffer)
        {
            return (buffer);
        } // end of encode(TestEvent, EfsOutputBuffer)

        //
        // end of IEncoder Interface Implementation.
        //-------------------------------------------------------
    } // end of class OtherTestEventEncoder
} // end of class EfsEncoderTest
