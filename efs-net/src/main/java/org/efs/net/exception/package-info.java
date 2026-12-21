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
 * Exceptions reported by efs network encoding and decoding.
 * {@link org.efs.net.exception.EncodeException} and its nested
 * exceptions identify failures while writing an event or value
 * to an
 * {@link org.efs.net.EfsOutputBuffer EfsOutputBuffer}, such as
 * missing encoders and unexpected {@code null} values.
 * <p>
 * {@link org.efs.net.exception.DecodeException} and its nested
 * exceptions identify failures while reading an event or value
 * from an
 * {@link org.efs.net.EfsInputBuffer EfsInputBuffer}. These
 * include attempts to extract data beyond the buffer's offset
 * limit.
 * </p>
 * <p>
 * The exceptions in this package are unchecked
 * {@link java.lang.RuntimeException RuntimeException}s. Callers
 * that implement encoders or decoders can inspect the nested
 * exception classes for a specific failure condition and can
 * use the base classes to handle encoding or decoding failures
 * uniformly.
 * </p>
 */

package org.efs.net.exception;
