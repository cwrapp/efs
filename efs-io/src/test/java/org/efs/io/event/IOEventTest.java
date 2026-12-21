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

package org.efs.io.event;

import java.util.Iterator;
import java.util.concurrent.CountDownLatch;
import java.util.function.Supplier;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.efs.io.EfsRow;
import org.efs.io.TradeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;

/**
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class IOEventTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    //-----------------------------------------------------------
    // Statics.
    //

    //-----------------------------------------------------------
    // Locals.
    //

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
    }

    //
    // end of JUnit Initialization.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Test
    public void openInternalNullDoneSignal()
    {
        final CountDownLatch doneSignal = null;
        final Supplier<Iterator<EfsRow<TradeEvent>>> initializer =
            null;

        assertThatThrownBy(
            () -> new OpenInternalEvent<>(doneSignal,
                                          initializer))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(OpenInternalEvent.NULL_SIGNAL);
    } // end of openInternalEventGetTimeout()

    @Test
    public void openInternalNullSupplier()
    {
        final CountDownLatch doneSignal = new CountDownLatch(1);
        final Supplier<Iterator<EfsRow<TradeEvent>>> initializer =
            null;
        final OpenInternalEvent<TradeEvent> openEvent =
            new OpenInternalEvent<>(doneSignal, initializer);

        assertThat(openEvent).isNotNull();
        assertThat(openEvent.doneSignal()).isSameAs(doneSignal);
        assertThat(openEvent.initializer()).isNull();
    } // end of openInternalEventGetNoTimeout()

    @Test
    @SuppressWarnings ("unchecked")
    public void openInternalNonnullSupplier()
    {
        final CountDownLatch doneSignal = new CountDownLatch(1);
        final Supplier<Iterator<EfsRow<TradeEvent>>> initializer =
            mock(Supplier.class);
        final OpenInternalEvent<TradeEvent> openEvent =
            new OpenInternalEvent<>(doneSignal, initializer);

        assertThat(openEvent).isNotNull();
        assertThat(openEvent.doneSignal()).isSameAs(doneSignal);
        assertThat(openEvent.initializer())
            .isSameAs(initializer);
    } // end of openInternalNonnullSupplier()

    @Test
    public void createConnectReplyNullResult()
    {
        final EfsResult result = null;
        final ConnectReplyEvent.Builder<TradeEvent> builder =
            ConnectReplyEvent.builder();

        assertThatThrownBy(() -> builder.result(result))
            .isInstanceOf(NullPointerException.class)
            .hasMessage(ConnectReplyEvent.NULL_RESULT);
    } // end of createConnectReplyNullResult()

    @Test
    public void createConnectReplyEmptyText()
    {
        final String text = "";
        final ConnectReplyEvent.Builder<TradeEvent> builder =
            ConnectReplyEvent.builder();

        assertThatThrownBy(() -> builder.text(text))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(ConnectReplyEvent.INVALID_TEXT);
    } // end of createConnectReplyEmptyText()

    @Test
    public void createConnectReplyBlankText()
    {
        final String text = "    ";
        final ConnectReplyEvent.Builder<TradeEvent> builder =
            ConnectReplyEvent.builder();

        assertThatThrownBy(() -> builder.text(text))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(ConnectReplyEvent.INVALID_TEXT);
    } // end of createConnectReplyBlankText()

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------
} // end of class IOEventTest