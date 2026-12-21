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

import org.agrona.DirectBuffer;
import org.agrona.concurrent.UnsafeBuffer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.efs.dispatcher.EfsDispatchTarget;
import org.efs.event.IEfsEvent;
import org.efs.event.annotation.EfsEventInfo;
import org.efs.net.codec.IDecoder;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests {@link EfsFragmentHandler}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class EfsFragmentHandlerTest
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
    private static final int BUFFER_OFFSET = 5;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Test
    @SuppressWarnings ("unchecked")
    public void testAddHasAndRemoveTarget()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final IDecoder<TestEvent> decoder =
            buffer -> new TestEvent(buffer.getInt());
        final EfsDispatchTarget<TestEvent> target =
            mock(EfsDispatchTarget.class);

        assertThat(handler.hasTarget(TestEvent.class)).isFalse();
        handler.addTarget(TestEvent.class, decoder, target);
        assertThat(handler.hasTarget(TestEvent.class)).isTrue();

        assertThatThrownBy(
            () -> handler.addTarget(TestEvent.class, decoder, target))
            .isInstanceOf(IllegalStateException.class);

        handler.removeTarget(OtherTestEvent.class);
        assertThat(handler.hasTarget(TestEvent.class)).isTrue();

        handler.removeTarget(TestEvent.class);
        assertThat(handler.hasTarget(TestEvent.class)).isFalse();
        handler.removeTarget(TestEvent.class);
    } // end of testAddHasAndRemoveTarget()

    @Test
    @SuppressWarnings ("unchecked")
    public void testAddTargetNullArguments()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final IDecoder<TestEvent> decoder =
            buffer -> new TestEvent(buffer.getInt());
        final EfsDispatchTarget<TestEvent> target =
            mock(EfsDispatchTarget.class);

        assertThatThrownBy(() -> handler.addTarget(null, decoder, target))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsFragmentHandler.NULL_EVENT_CLASS);
        assertThatThrownBy(
            () -> handler.addTarget(TestEvent.class, null, target))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsFragmentHandler.NULL_DECODER);
        assertThatThrownBy(
            () -> handler.addTarget(TestEvent.class, decoder, null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsFragmentHandler.NULL_DISPATCH_TARGET);
    } // end of testAddTargetNullArguments()

    @Test
    public void testHasAndRemoveNullEventClass()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();

        assertThatThrownBy(() -> handler.hasTarget(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsFragmentHandler.NULL_EVENT_CLASS);
        assertThatThrownBy(() -> handler.removeTarget(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(EfsFragmentHandler.NULL_EVENT_CLASS);
    } // end of testHasAndRemoveNullEventClass()

    @Test
    @SuppressWarnings ("unchecked")
    public void testEventMetadataValidation()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();

        assertThatThrownBy(
            () -> handler.hasTarget(UnannotatedTestEvent.class))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
            () -> handler.addTarget(InvalidEventId.class,
                                    buffer -> null,
                                    mock(EfsDispatchTarget.class)))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
            () -> handler.removeTarget(InvalidEventVersion.class))
            .isInstanceOf(IllegalArgumentException.class);
    } // end of testEventMetadataValidation()

    @Test
    @SuppressWarnings ("unchecked")
    public void testOnFragmentDecodesAndDispatches()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final EfsDispatchTarget<TestEvent> target =
            mock(EfsDispatchTarget.class);
        final TestEvent expected = new TestEvent(8765);
        final UnsafeBuffer buffer = eventBuffer(expected.mValue);

        handler.addTarget(
            TestEvent.class,
            input -> new TestEvent(input.getInt()),
            target);
        handler.onFragment(buffer,
                           BUFFER_OFFSET,
                           Long.BYTES * 2 + Integer.BYTES,
                           null);

        verify(target).dispatch(expected);
    } // end of testOnFragmentDecodesAndDispatches()

    @Test
    public void testOnFragmentIgnoresUnknownEvent()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final UnsafeBuffer buffer = eventBuffer(123);

        handler.onFragment(buffer,
                           BUFFER_OFFSET,
                           Long.BYTES * 2 + Integer.BYTES,
                           null);
    } // end of testOnFragmentIgnoresUnknownEvent()

    @Test
    public void testOnFragmentHandlesHeaderDecodeFailure()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final DirectBuffer buffer = mock(DirectBuffer.class);

        when(buffer.getLong(anyInt()))
            .thenThrow(new IllegalStateException("header read failed"));

        handler.onFragment(buffer, 0, Long.BYTES * 2, null);
    } // end of testOnFragmentHandlesHeaderDecodeFailure()

    @Test
    @SuppressWarnings ("unchecked")
    public void testOnFragmentHandlesDecoderFailure()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final EfsDispatchTarget<TestEvent> target =
            mock(EfsDispatchTarget.class);
        final UnsafeBuffer buffer = eventBuffer(123);

        handler.addTarget(
            TestEvent.class,
            input -> {
                throw new IllegalArgumentException("decode failed");
            },
            target);
        handler.onFragment(buffer,
                           BUFFER_OFFSET,
                           Long.BYTES * 2 + Integer.BYTES,
                           null);

        verifyNoInteractions(target);
    } // end of testOnFragmentHandlesDecoderFailure()

    @Test
    @SuppressWarnings ("unchecked")
    public void testOnFragmentHandlesDispatchFailure()
    {
        final EfsFragmentHandler handler = new EfsFragmentHandler();
        final EfsDispatchTarget<TestEvent> target =
            mock(EfsDispatchTarget.class);
        final TestEvent event = new TestEvent(456);
        final UnsafeBuffer buffer = eventBuffer(event.mValue);

        doThrow(new IllegalStateException("dispatch failed"))
            .when(target).dispatch(event);

        handler.addTarget(
            TestEvent.class,
            input -> new TestEvent(input.getInt()),
            target);
        handler.onFragment(buffer,
                           BUFFER_OFFSET,
                           ((Long.BYTES * 2) + Integer.BYTES),
                           null);

        verify(target).dispatch(event);
    } // end of testOnFragmentHandlesDispatchFailure()

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------

    /**
     * Returns an aeron buffer containing an efs event header
     * and a 4-byte integer event body.
     * @param eventValue event body value.
     * @return aeron buffer containing header and body.
     */
    private UnsafeBuffer eventBuffer(final int eventValue)
    {
        final UnsafeBuffer buffer =
            new UnsafeBuffer(new byte[BUFFER_SIZE]);
        final EfsOutputBuffer output =
            EfsOutputBuffer.wrap(BUFFER_OFFSET, buffer);

        output.putLong(EVENT_ID)
              .putLong(EVENT_VERSION)
              .putInt(eventValue);

        return (buffer);
    } // end of eventBuffer(int)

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

        //-------------------------------------------------------
        // Object Method Overrides.
        //

        @Override
        public boolean equals(final Object other)
        {
            return (other instanceof TestEvent event &&
                    mValue == event.mValue);
        } // end of equals(Object)

        @Override
        public int hashCode()
        {
            return (Integer.hashCode(mValue));
        } // end of hashCode

        //
        // end of Object Method Overrides.
        //-------------------------------------------------------
    } // end of class TestEvent

    @EfsEventInfo(eventId = EVENT_ID + 1L, eventVersion = EVENT_VERSION)
    private static final class OtherTestEvent
        implements IEfsEvent
    {}

    @EfsEventInfo(eventId = 0L, eventVersion = EVENT_VERSION)
    private static final class InvalidEventId
        implements IEfsEvent
    {}

    @EfsEventInfo(eventId = EVENT_ID, eventVersion = 0L)
    private static final class InvalidEventVersion
        implements IEfsEvent
    {}

    private static final class UnannotatedTestEvent
        implements IEfsEvent
    {}
} // end of class EfsFragmentHandlerTest
