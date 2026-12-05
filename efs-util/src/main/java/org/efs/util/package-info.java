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

/**
 * Small utility classes used by efs and application code. The
 * package currently provides
 * {@link LatencyTracker}, which collects latency measurements
 * and summarizes them with statistics and histogram buckets,
 * and {@link DelayedExecution}, which runs a task on the
 * calling thread after a specified delay.
 * <p>
 * These utilities are independent of the efs event-processing
 * APIs. {@code LatencyTracker} is useful for performance
 * measurement and is not thread-safe; coordinate access if
 * multiple threads share an instance. {@code DelayedExecution}
 * blocks the caller while waiting and running the task, and is
 * intended primarily for testing rather than recurring or
 * dispatcher-based scheduling.
 * </p>
 */

package org.efs.util;
