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

/**
 * This interface combines {@link IDecoder} and {@link IEncoder}
 * interfaces for those classes implementing both.
 * <p>
 * <strong>Note:</strong> {@code encode} and {@code decode}
 * methods <em>must</em> be implemented as re-entrant. That is,
 * classes implementing this interface should not have non-static
 * data members which those methods use. This is done to allow
 * codec instances to be singleton.
 * </p>
 *
 * @param <T> encode/decode this Java type.
 *
 * @see IDecoder
 * @see IEncoder
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public interface ICodec<T>
    extends IDecoder<T>,
            IEncoder<T>
{}
