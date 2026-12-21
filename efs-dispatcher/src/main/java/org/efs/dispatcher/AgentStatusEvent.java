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

package org.efs.dispatcher;

import org.efs.event.IEfsEvent;

/**
 * This event reports a named agent's latest
 * dispatcher-registration status. Agent is processing events
 * only when is registration status is
 * {@link RegistrationStatus#REGISTERED}.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class AgentStatusEvent
    implements IEfsEvent
{
//---------------------------------------------------------------
// Member Enums.
//

    /**
     * Delineates agent's registration status with its
     * {@link EfsDispatcher}. Agent is running and processing
     * its event queue when status is {@link #REGISTERED}.
     */
    public enum RegistrationStatus
    {
        /**
         * Agent is unknown to {@link EfsDispatcher}. It may
         * never have registered or registered and then
         * de-registered. Agent is not processing its event
         * queue.
         */
        UNKNOWN (false),

        /**
         * Agent is registered with its dispatcher. This state
         * means that the agent is running and processing its
         * event queue.
         */
        REGISTERED (true),

        /**
         * Agent is now de-registered from its dispatcher.
         * This status will only be seen by agent status
         * listeners in place when this de-registration occurs.
         * Agent is no longer processing its event queue.
         */
        DEREGISTERED (false),

        /**
         * Agent "crashed" due to its event queue overflowing.
         * The agent is automatically de-registered from its
         * dispatcher when event queue overflow occurs. This
         * status will only be seen by agent status listeners in
         * place when this crash occurs. Agent is no longer
         * processing its event queue.
         */
        CRASHED (false);

    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Set to {@code true} if agent is running and processing
         * events.
         */
        private final boolean mIsRunning;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates an registration status for the given run
         * flag.
         * @param runFlag {@code true} if agent is running and
         * processing events.
         */
        private RegistrationStatus(final boolean runFlag)
        {
            mIsRunning = runFlag;
        } // end of RegistrationStatus(boolean)

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Get Methods.
        //

        /**
         * Returns {@code true} if agent is currently registered
         * with its dispatcher and is processing events posted
         * to the agent's event queue. Otherwise, returns
         * {@code false} which means the agent is not processing
         * events.
         * @return {@code true} if agent is registered with its
         * dispatcher.
         */
        public boolean isRunning()
        {
            return (mIsRunning);
        } // end of isRunning()

        //
        // end of Get Methods.
        //-------------------------------------------------------
    } // end of RegistrationStatus

//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Name of agent to which this status event applies.
     */
    private final String mAgentName;

    /**
     * Agent's latest registration status.
     */
    private final RegistrationStatus mStatus;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new agent status event for given parameters.
     * <p>
     * Caller is responsible for guaranteeing argument
     * correctness.
     * </p>
     * @param agentName status update applies to this named
     * agent.
     * @param status agent's latest registration status.
     */
    /* package */ AgentStatusEvent(final String agentName,
                                   final RegistrationStatus status)
    {
        mAgentName = agentName;
        mStatus = status;
    } // end of AgentStatusEvent(...)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Object Method Overrides.
    //

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString()
    {
        return (String.format("[agent=%s, status=%s]",
                              mAgentName,
                              mStatus));
    } // end of toString()

    //
    // end of Object Method Overrides.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns name of agent to which this status event applies.
     * @return agent name.
     */
    public String agentName()
    {
        return (mAgentName);
    } // end of agentName()

    /**
     * Returns agent dispatcher registration status.
     * @return dispatcher registration status.
     */
    public RegistrationStatus registrationStatus()
    {
        return (mStatus);
    } // end of registrationStatus()

    //
    // end of Get Methods.
    //-----------------------------------------------------------
} // end of class AgentStatusEvent
