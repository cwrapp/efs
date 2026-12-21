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

package org.efs;

import org.efs.logging.AsyncLoggerFactory;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.slf4j.Logger;

/**
 * Outputs unit test name when test execution begins and ends.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class TestNamePrinter
    implements TestExecutionListener
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Statics.
    //

    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(TestNamePrinter.class);

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // TestExecutionListener Interface Implementation.
    //

    @Override
    public void executionStarted(final TestIdentifier testId)
    {
        if (testId.isTest())
        {
            sLogger.info("********** {} started",
                              testId.getDisplayName());
        }
    } // end of executionStarted(TestIdentifier)

    @Override
    public void executionFinished(final TestIdentifier testId,
                                  final TestExecutionResult testResult)
    {
        if (testId.isTest())
        {
            sLogger.info("********** {} finished: {}",
                              testId.getDisplayName(),
                              testResult.getStatus());
        }
    } // end of executionFinish(...)

    //
    // end of TestExecutionListener Interface Implementation.
    //-----------------------------------------------------------
} // end of class TestNamePrinter
