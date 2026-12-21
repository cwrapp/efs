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

package org.efs.net.codec;

import org.efs.net.EfsBuffer;
import org.efs.net.EfsInputBuffer;
import org.efs.net.exception.DecodeException;

/**
 * Defines interface for extracting target Java object from given
 * {@link EfsBuffer}.
 * <p>
 * <strong>Note:</strong> {@code decode} methods <em>must</em> be
 * implemented as re-entrant. That is, classes implementing this
 * interface should not have non-static data members which those
 * methods use. This is done to allow decoder instances to be
 * singleton.
 * </p>
 *
 * @param <T> decode this Java type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@FunctionalInterface
public interface IDecoder<T>
{
//---------------------------------------------------------------
// Member methods.
//

    /**
     * Returns Java object decoded from input buffer.
     * @param buffer buffer wrapping an aeron read-only
     * {@code DirectBuffer}.
     * @return decoded Java object.
     * @throws DecodeException
     * if an error is detected in object encoded in
     * {@code buffer}.
     */
    T decode(final EfsInputBuffer buffer);
} // end of interface IDecoder

