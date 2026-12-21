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

import static org.assertj.core.api.Assertions.assertThat;
import org.efs.dispatcher.AgentStatusEvent.RegistrationStatus;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link AgentStatusEvent} and its registration statuses.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public class AgentStatusEventTest
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final String AGENT_NAME = "test-agent";

//---------------------------------------------------------------
// Member methods.
//

    @Test
    public void registrationStatusesReportWhetherAgentIsRunning()
    {
        assertThat(RegistrationStatus.UNKNOWN.isRunning()).isFalse();
        assertThat(RegistrationStatus.REGISTERED.isRunning()).isTrue();
        assertThat(RegistrationStatus.DEREGISTERED.isRunning())
            .isFalse();
        assertThat(RegistrationStatus.CRASHED.isRunning()).isFalse();
    } // end of registrationStatusesReportWhetherAgentIsRunning()

    @Test
    public void eventReportsAgentNameStatusAndStringRepresentation()
    {
        for (RegistrationStatus status : RegistrationStatus.values())
        {
            final AgentStatusEvent event =
                new AgentStatusEvent(AGENT_NAME, status);

            assertThat(event.agentName()).isEqualTo(AGENT_NAME);
            assertThat(event.registrationStatus()).isSameAs(status);
            assertThat(event.toString())
                .isEqualTo(
                    String.format("[agent=%s, status=%s]",
                                  AGENT_NAME,
                                  status));
        }
    } // end of eventReportsAgentNameStatusAndStringRepresentation()
} // end of class AgentStatusEventTest
