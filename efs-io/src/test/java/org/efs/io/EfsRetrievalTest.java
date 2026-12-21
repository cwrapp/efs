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

package org.efs.io;

import com.googlecode.cqengine.query.Query;
import static com.googlecode.cqengine.query.QueryFactory.all;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import static org.assertj.core.api.Assertions.assertThat;
import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.IEfsDispatcher;
import org.efs.dispatcher.config.ThreadType;
import org.efs.event.EfsTopicKey;
import org.efs.io.EfsFile.AccessMode;
import static org.efs.io.EfsFileTest.AGENT_DISPATCHER;
import static org.efs.io.EfsFileTest.EVENT_QUEUE_SIZE;
import static org.efs.io.EfsFileTest.FILE_DISPATCHER;
import static org.efs.io.EfsFileTest.GMT;
import static org.efs.io.EfsFileTest.MAX_CONNECTIONS;
import static org.efs.io.EfsFileTest.MAX_RETRIEVALS;
import static org.efs.io.EfsFileTest.TEST_TIME;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsRetrievalTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final String TOPIC = "/x/y/z/z/y";
    private static final EfsTopicKey<TradeEvent> TRADE_KEY =
        EfsTopicKey.getKey(TradeEvent.class, TOPIC);

    private static final int REQUEST_ID = 12345;

    //-----------------------------------------------------------
    // Statics.
    //

    private static Clock sTestClock;
    private static EfsFile<TradeEvent> sTradeFile;
    private static TestAgent sTestAgent;
    private static EfsInterval sInterval;
    private static Query sAllQuery;
    private static EfsRetrieval<TradeEvent> sRetrieval;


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
    @SuppressWarnings({"unchecked"})
    public static void setUpClass()
    {
        final IConnectionPolicy policy =
            (agent, accessMode) -> true;
        EfsDispatcher.Builder builder;

        if (!EfsDispatcher.isDispatcher(FILE_DISPATCHER))
        {
            builder = EfsDispatcher.builder(FILE_DISPATCHER);

            // Create efs file dispatcher.
            builder.threadType(ThreadType.SPINPARK)
                   .numThreads(1)
                   .priority(10)
                   .spinLimit(2_500_000L)
                   .parkTime(Duration.ofNanos(500L))
                   .dispatcherType(IEfsDispatcher.DispatcherType.EFS)
                   .eventQueueCapacity(EVENT_QUEUE_SIZE)
                   .runQueueCapacity(4)
                   .maxEvents(EVENT_QUEUE_SIZE)
                   .build();
        }

        // Create agent dispatcher.
        if (!EfsDispatcher.isDispatcher(AGENT_DISPATCHER))
        {
            builder = EfsDispatcher.builder(AGENT_DISPATCHER);
            builder.threadType(ThreadType.SPINPARK)
                   .numThreads(2)
                   .priority(10)
                   .spinLimit(2_500_000L)
                   .parkTime(Duration.ofNanos(500L))
                   .dispatcherType(IEfsDispatcher.DispatcherType.EFS)
                   .eventQueueCapacity(EVENT_QUEUE_SIZE)
                   .runQueueCapacity(4)
                   .maxEvents(EVENT_QUEUE_SIZE)
                   .build();
        }


        sTestClock = Clock.fixed(Instant.parse(TEST_TIME), GMT);

        sTradeFile =
             EfsFileTest.createEventFile(
                 TRADE_KEY,
                 policy,
                 FILE_DISPATCHER,
                 MAX_CONNECTIONS,
                 MAX_RETRIEVALS);
        sTradeFile.setSystemClock(sTestClock);

        final EfsIntervalEndpoint beginEndpoint =
            (EfsIndexOffsetEndpoint.builder())
                .indexOffset(
                    0L,
                    EfsIntervalEndpoint.Clusivity.INCLUSIVE)
                .build();
        final EfsIntervalEndpoint endEndpoint =
            (EfsIndexOffsetEndpoint.builder())
                .indexOffset(
                    1_000L,
                    EfsIntervalEndpoint.Clusivity.EXCLUSIVE)
                .build();

        sInterval =
            (EfsInterval.builder()).beginning(beginEndpoint)
                                   .ending(endEndpoint)
                                   .build();

        sAllQuery = all(TradeEvent.class);

        sTestAgent = new TestAgent(EfsFileTest.AGENT_NAME,
                                   AccessMode.READ_WRITE,
                                   sTradeFile);
        EfsDispatcher.register(sTestAgent,
                               EfsFileTest.AGENT_DISPATCHER);
        sTestAgent.open();

        sRetrieval =
            new EfsRetrieval<>(REQUEST_ID,
                               sTestAgent.connection(),
                               sTestAgent,
                               sInterval,
                               sAllQuery,
                               sTestAgent::onEvent,
                               sTestAgent::onDone);
    } // end of setUpClass()

    @AfterAll
    public static void tearDownClass()
    {
        sTestAgent.close();
        EfsDispatcher.deregister(sTestAgent);

        sTradeFile.close();
    } // end of tearDownClass()

    //
    // end of JUnit Initialization.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Test
    public void equalsNullTest()
    {
        final Object o = null;

        assertThat(sRetrieval).isNotEqualTo(o);
    } // end of equalsNullTest

    @Test
    public void equalsBooleanTest()
    {
        final Object o = Boolean.TRUE;

        assertThat(sRetrieval).isNotEqualTo(o);
    } // end of equalsBooleanTest()

    @Test
    public void equalsSameTest()
    {
        final Object o = sRetrieval;

        assertThat(sRetrieval).isEqualTo(o);
    } // end of equalsSameTest()

    @Test
    @SuppressWarnings({"unchecked"})
    public void equalsFalseTest()
    {
        final Object o =
            new EfsRetrieval<>((REQUEST_ID + 1),
                               sTestAgent.connection(),
                               sTestAgent,
                               sInterval,
                               sAllQuery,
                               sTestAgent::onEvent,
                               sTestAgent::onDone);

        assertThat(sRetrieval).isNotEqualTo(o);
        assertThat(sRetrieval.hashCode())
            .isNotEqualTo(o.hashCode());
    } // end of equalsFalseTest()

    @Test
    @SuppressWarnings({"unchecked"})
    public void equalsTrueTest()
    {
        final Object o =
            new EfsRetrieval<>(REQUEST_ID,
                               sTestAgent.connection(),
                               sTestAgent,
                               sInterval,
                               sAllQuery,
                               sTestAgent::onEvent,
                               sTestAgent::onDone);

        assertThat(sRetrieval).isEqualTo(o);
        assertThat(sRetrieval.hashCode())
            .isEqualTo(o.hashCode());
    } // end of equalsTrueTest()

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------
} // end of class EfsRetrievalTest