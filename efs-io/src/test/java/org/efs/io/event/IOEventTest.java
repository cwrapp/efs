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

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future.State;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import org.efs.io.TradeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    public void openInternalEventGetTimeout()
    {
        final long timeout = 100L;
        final TimeUnit timeunit = TimeUnit.MILLISECONDS;
        final OpenInternalEvent<TradeEvent> openEvent =
            new OpenInternalEvent<>(null);

        assertThat(openEvent.cancel(true)).isFalse();
        assertThat(openEvent.isCancelled()).isFalse();
        assertThat(openEvent.isDone()).isFalse();
        assertThat(openEvent.state()).isEqualTo(State.RUNNING);

        assertThatThrownBy(
            () -> openEvent.get(timeout, timeunit))
            .isInstanceOf(TimeoutException.class);

        assertThat(openEvent.state()).isEqualTo(State.FAILED);
        assertThat(openEvent.exceptionNow())
            .isInstanceOf(TimeoutException.class);
    } // end of openInternalEventGetTimeout()

    @Test
    public void openInternalEventGetNoTimeout()
    {
        final long timeout = 1_000L;
        final TimeUnit timeunit = TimeUnit.MILLISECONDS;
        final OpenInternalEvent<TradeEvent> openEvent =
            new OpenInternalEvent<>(null);
        State result = null;
        Exception exception = null;

        await().atMost((timeout / 2), timeunit)
               .until(
                   () ->
                   {
                       openEvent.completed(State.SUCCESS, null);

                       return (true);
                   });

        try
        {
            result = openEvent.get(timeout, timeunit);
        }
        catch (InterruptedException interrupt)
        {
            (Thread.currentThread()).interrupt();
        }
        catch (ExecutionException |
               TimeoutException jex)
        {
            exception = jex;
        }

        assertThat(result).isEqualTo(State.SUCCESS);
        assertThat(exception).isNull();
        assertThat(openEvent.isDone()).isTrue();
        assertThat(openEvent.state()).isEqualTo(State.SUCCESS);
        assertThat(openEvent.exceptionNow()).isNull();
    } // end of openInternalEventGetNoTimeout()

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