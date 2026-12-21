//
// Copyright 2025 Charles W. Rapp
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
package org.efs.activator;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import static org.assertj.core.api.Assertions.assertThat;
import org.efs.activator.event.ActivatorEvent;
import org.efs.activator.event.ActivatorEvent.StepState;
import org.efs.dispatcher.EfsDispatcher;
import org.efs.logging.AsyncLoggerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;

/**
 * Tests workflow executions.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@ExtendWith ({DispatcherInitialization.class})
public class WorkflowExecutionTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final String STEP_NAME_FORMAT = "%s-%d-%d";
    private static final Duration WAIT_DURATION =
        Duration.ofSeconds(5L);

    /**
     * Configuration file names.
     */
    private static final String ACTIVATOR_FILE_NAME =
        "./src/test/resources/test-activator.conf";

    //
    // Dispatcher names.
    //

    private static final String MD_DISPATCHER =
        "MarketDataDispatcher";
    private static final String ALGO_DISPATCHER =
        "AlgoDispatcher";
    private static final String UTILITY_DISPATCHER =
        "UtilityDispatcher";

    //
    // Workflow names.
    //

    private static final String HOT_START = "hot-start";
    private static final String HOT_SHUTDOWN = "hot-shutdown";
    private static final String WARM_START = "warm-start";
    private static final String WARM_SHUTDOWN = "warm-shutdown";
    private static final String WARM_TO_HOT = "warm-to-hot";

    //
    // Agent names.
    //

    private static final String ACTIVATOR_LISTENER =
        "activator-listener";

    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(WorkflowExecutionTest.class);

    //-----------------------------------------------------------
    // Locals.
    //

    private MarketDataAgent mMDAgent;
    private MakeMoneyAlgoAgent mAlgoAgent;
    private EfsActivator mActivator;
    private ActivatorListener mListener;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // JUnit Initailization.
    //

    @BeforeEach
    public void setUp()
    {
        mMDAgent = new MarketDataAgent();
        mAlgoAgent = new MakeMoneyAlgoAgent();

        EfsDispatcher.register(mMDAgent, MD_DISPATCHER);
        EfsDispatcher.register(mAlgoAgent, ALGO_DISPATCHER);

        mListener = new ActivatorListener(ACTIVATOR_LISTENER);
        EfsDispatcher.register(mListener, UTILITY_DISPATCHER);

        mActivator =
            EfsActivator.loadActivator(ACTIVATOR_FILE_NAME);

        mListener.register(mActivator);
    } // end of setUp()

    @AfterEach
    public void tearDown()
    {
        EfsDispatcher.deregister(mMDAgent);
        EfsDispatcher.deregister(mAlgoAgent);

        mListener.deregister(mActivator);
        EfsDispatcher.deregister(mListener);

        mActivator.terminateWorkflow();
    } // end of tearDown()

    //
    // end of JUnit Initialization.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // JUnit Tests.
    //

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("Full workflow execution.")
    public void fullExecution()
    {
        final int numActivations = 8;
        String wfName;
        String agentName;
        final List<ActivatorEvent> expectedEvents =
            new ArrayList<>(numActivations);
        CountDownLatch doneSignal =
            new CountDownLatch(numActivations);

        mListener.doneSignal(doneSignal);

        wfName = HOT_START;
        agentName = MarketDataAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STOPPED,
                        EfsAgentState.STARTING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STARTING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.ACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.ACTIVATING,
                        EfsAgentState.ACTIVE));
        agentName = MakeMoneyAlgoAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STOPPED,
                        EfsAgentState.STARTING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STARTING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        2,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.ACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        2,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.ACTIVATING,
                        EfsAgentState.ACTIVE));

        mActivator.initializeWorkflow(wfName);
        mActivator.executeWorkflow();

        assertThat(mActivator.workflow())
            .isEqualTo(EfsActivator.NO_WORKFLOW_IN_PROGRESS);

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.ACTIVE);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.ACTIVE);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);

        wfName = HOT_SHUTDOWN;
        expectedEvents.clear();
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.ACTIVE,
                        EfsAgentState.DEACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.DEACTIVATING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.STOPPING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STOPPING,
                        EfsAgentState.STOPPED));

        agentName = MarketDataAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.IN_PROGRESS,
                        EfsAgentState.ACTIVE,
                        EfsAgentState.DEACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.DEACTIVATING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        2,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.STOPPING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        2,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STOPPING,
                        EfsAgentState.STOPPED));

        doneSignal = new CountDownLatch(numActivations);
        mListener.doneSignal(doneSignal);
        mListener.clearEvents();

        mActivator.initializeWorkflow(wfName);
        mActivator.executeWorkflow();

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STOPPED);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STOPPED);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);
    } // end of fullExecution()

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("Execute workflow in stages.")
    public void byStageExecution()
    {
        final int numActivations = 6;
        String wfName;
        String agentName;
        final List<ActivatorEvent> expectedEvents =
            new ArrayList<>(numActivations);
        CountDownLatch doneSignal =
            new CountDownLatch(numActivations);

        mListener.doneSignal(doneSignal);

        wfName = WARM_START;
        agentName = MarketDataAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STOPPED,
                        EfsAgentState.STARTING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STARTING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.ACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.ACTIVATING,
                        EfsAgentState.ACTIVE));

        agentName = MakeMoneyAlgoAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STOPPED,
                        EfsAgentState.STARTING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STARTING,
                        EfsAgentState.STAND_BY));

        mActivator.initializeWorkflow(wfName);

        while (!mActivator.executeNextStage())
        {}

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.ACTIVE);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STAND_BY);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);

        wfName = WARM_SHUTDOWN;
        expectedEvents.clear();
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.STOPPING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STOPPING,
                        EfsAgentState.STOPPED));

        agentName = MarketDataAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        1,
                        StepState.IN_PROGRESS,
                        EfsAgentState.ACTIVE,
                        EfsAgentState.DEACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        1,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.DEACTIVATING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.STOPPING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STOPPING,
                        EfsAgentState.STOPPED));

        doneSignal = new CountDownLatch(numActivations);
        mListener.clearEvents();
        mListener.doneSignal(doneSignal);

        mActivator.initializeWorkflow(wfName);

        while (!mActivator.executeNextStage())
        {}

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STOPPED);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STOPPED);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);
    } // end of byStageExecution()

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("Execute workflow step-by-step.")
    public void byStepExecution()
    {
        int stepIndex = 0;

        int numActivations = 6;
        String wfName;
        String agentName;
        final List<ActivatorEvent> expectedEvents =
            new ArrayList<>();
        CountDownLatch doneSignal =
            new CountDownLatch(numActivations);

        mListener.doneSignal(doneSignal);

        wfName = WARM_START;
        agentName = MarketDataAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STOPPED,
                        EfsAgentState.STARTING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STARTING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.ACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.ACTIVATING,
                        EfsAgentState.ACTIVE));

        agentName = MakeMoneyAlgoAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STOPPED,
                        EfsAgentState.STARTING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STARTING,
                        EfsAgentState.STAND_BY));

        mActivator.initializeWorkflow(wfName);

        sLogger.info("Executing step {}.", stepIndex);
        while (!mActivator.executeNextStep())
        {
            ++stepIndex;
        }

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.ACTIVE);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STAND_BY);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);

        wfName = WARM_TO_HOT;
        numActivations = 2;
        expectedEvents.clear();
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.ACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.ACTIVATING,
                        EfsAgentState.ACTIVE));

        doneSignal = new CountDownLatch(numActivations);
        mListener.doneSignal(doneSignal);
        mListener.clearEvents();

        mActivator.initializeWorkflow(wfName);

        while (!mActivator.executeNextStep())
        {}

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.ACTIVE);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.ACTIVE);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);

        wfName = HOT_SHUTDOWN;
        numActivations = 8;
        expectedEvents.clear();
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.ACTIVE,
                        EfsAgentState.DEACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        0,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.DEACTIVATING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.STOPPING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STOPPING,
                        EfsAgentState.STOPPED));

        agentName = MarketDataAgent.AGENT_NAME;
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.IN_PROGRESS,
                        EfsAgentState.ACTIVE,
                        EfsAgentState.DEACTIVATING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        1,
                        1,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.DEACTIVATING,
                        EfsAgentState.STAND_BY));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        2,
                        0,
                        StepState.IN_PROGRESS,
                        EfsAgentState.STAND_BY,
                        EfsAgentState.STOPPING));
        expectedEvents.add(
            createEvent(agentName,
                        wfName,
                        2,
                        0,
                        StepState.COMPLETED_SUCCESS,
                        EfsAgentState.STOPPING,
                        EfsAgentState.STOPPED));

        doneSignal = new CountDownLatch(numActivations);
        mListener.doneSignal(doneSignal);
        mListener.clearEvents();

        mActivator.initializeWorkflow(wfName);
        mActivator.executeWorkflow();

        // Give the activator listener a chance to receive all
        // activator events.
        try
        {
            doneSignal.await(WAIT_DURATION.toSeconds(),
                             TimeUnit.SECONDS);
        }
        catch (InterruptedException interrupt)
        {}

        assertThat(
            mActivator.agentState(MarketDataAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STOPPED);
        assertThat(
            mActivator.agentState(MakeMoneyAlgoAgent.AGENT_NAME))
            .isEqualTo(EfsAgentState.STOPPED);
        assertThat(mListener.events())
            .containsExactlyElementsOf(expectedEvents);
    } // end of byStepExecution()

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    @DisplayName("Register activator listener twice.")
    public void registerListenerTwice()
    {
        assertThat(mActivator.isRegisteredListener(mListener))
            .isTrue();

        // Register listener a second time.
        mListener.register(mActivator);

        assertThat(mActivator.isRegisteredListener(mListener))
            .isTrue();

        mListener.deregister(mActivator);

        assertThat(mActivator.isRegisteredListener(mListener))
            .isFalse();
    } // end of registerListenerTwice()

    //
    // end of JUnit Tests.
    //-----------------------------------------------------------

    private static ActivatorEvent createEvent(final String agentName,
                                              final String wfName,
                                              final int stageIndex,
                                              final int stepIndex,
                                              final StepState stepState,
                                              final EfsAgentState initialState,
                                              final EfsAgentState finalState)
    {
        final String stepName =
            String.format(STEP_NAME_FORMAT,
                          wfName,
                          stageIndex,
                          stepIndex);
        final ActivatorEvent.Builder builder =
            ActivatorEvent.builder();

        return (builder.agentName(agentName)
                       .stepName(stepName)
                       .stepState(stepState)
                       .duration(Duration.ZERO)
                       .initialState(initialState)
                       .finalState(finalState)
                       .build());
    } // createEvent(...)
} // end of class WorkflowExecutionTest
