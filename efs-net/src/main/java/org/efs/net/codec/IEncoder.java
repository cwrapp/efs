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

import org.efs.event.IEfsEvent;
import org.efs.event.annotation.EfsEventInfo;
import org.efs.net.EfsBuffer;
import org.efs.net.EfsOutputBuffer;
import org.efs.net.exception.EncodeException;

/**
 * Defines interface for inserting target Java object into given
 * {@link EfsBuffer}.
 * <p>
 * <strong>Note:</strong> {@code encode} methods <em>must</em> be
 * implemented as re-entrant. That is, classes implementing this
 * interface should not have non-static data members which those
 * methods use. This is done to allow encoder instances to be
 * singleton.
 * </p>
 *
 * @param <T> encode this Java type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public interface IEncoder<T>
{
//---------------------------------------------------------------
// Member methods.
//

    /**
     * Returns identifier for encoded <em>event</em>. If encoded
     * object is an {@link IEfsEvent event}, then this method
     * must be overridden and return
     * {@link EfsEventInfo#eventId()} associated with that event.
     * If encoded object is not an event, then do not override
     * and use default.
     * @return encoded event identifier. Returns zero by default.
     */
    default long eventId()
    {
        return (0L);
    } // end of eventId()

    /**
     * Returns version for encoded <em>event</em>. If encoded
     * object is an {@link IEfsEvent event}, then this method
     * must be overridden and return
     * {@link EfsEventInfo#eventVersion()} associated with that
     * event. If encoded object is not an event, then do not
     * override and use default.
     * @return encode event version. Returns zero by default.
     */
    default long eventVersion()
    {
        return (0L);
    } // end of eventVersion()

    /**
     * Returns Java class encoded by this encoder.
     * @return encoded Java class.
     */
    Class<?> encodedClass();

    /**
     * Encodes object to buffer, returning that buffer to allow
     * for method chaining.
     * @param value encode this Java object.
     * @param buffer buffer wrapping an aeron writeable
     * {@code MutableDirectBuffer}.
     * @return {@code buffer} for method chaining.
     * @throws EncodeException
     * if attempt to encode {@code value} to {@code buffer}
     * fails.
     */
    EfsOutputBuffer encode(T value,
                           EfsOutputBuffer buffer);
} // end of interface IEncoder

