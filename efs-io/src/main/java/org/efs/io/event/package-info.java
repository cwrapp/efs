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
 * Events used by the efs I/O subsystem to coordinate access to
 * {@link org.efs.io.EfsFile} and deliver retrieval results.
 * The package contains both events exchanged with application
 * agents and internal events posted to an event file's
 * dispatcher for serialized processing.
 *
 * <h2>Connection events</h2>
 * <p>
 * {@link ConnectRequestEvent} requests an
 * {@link org.efs.io.EfsFileConnection} for an agent and access
 * mode. The result is returned through a
 * {@link ConnectReplyEvent}, whose {@link EfsResult} indicates
 * success or failure. {@link DisconnectEvent} submits a closed
 * connection to the file for processing.
 * </p>
 *
 * <h2>Retrieval events</h2>
 * <p>
 * {@link RetrievalCompleteEvent} reports why a retrieval
 * finished, including reaching its endpoint, cancellation,
 * resource exhaustion, or connection/file closure. Its
 * {@link RetrievalCompleteEvent.CompletionType} identifies the
 * completion reason. {@link TagRetrieveInternalEvent} represents
 * a retrieval by user-defined event tag and posts matched rows
 * and completion notifications to the requesting agent.
 * </p>
 *
 * <h2>Internal file events</h2>
 * <p>
 * Internal events carry work to the event file's dispatcher:
 * {@link OpenInternalEvent} opens and optionally initializes a
 * file, {@link CloseInternalEvent} requests file closure,
 * {@link AddInternalEvent} adds a published event with its
 * timestamp and tags, {@link RetrievalInternalEvent} submits a
 * retrieval request, and {@link CancelInternalEvent} requests
 * retrieval cancellation. These events allow file operations
 * to be handled in the file's dispatcher context.
 * </p>
 *
 * <h2>Usage</h2>
 * <p>
 * Application code typically uses
 * {@link org.efs.io.EfsFile#connect(org.efs.io.EfsFile.AccessMode, org.efs.dispatcher.IEfsAgent, java.util.function.Consumer)}
 * and receives a {@link ConnectReplyEvent} asynchronously. It
 * then posts or retrieves events through the resulting
 * {@link org.efs.io.EfsFileConnection}. Most of the internal
 * event types are implementation details of the I/O subsystem
 * and are not normally constructed directly by application code.
 * </p>
 */

package org.efs.io.event;
