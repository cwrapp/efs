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

package org.efs.event.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.efs.event.IEfsEvent;

/**
 * Contains an efs event's unique identifier and version
 * information. This pair is used to match an encoded event to
 * to an {@code org.efs.net.codec.ICodec} instance. Both
 * identifier and version must be &gt; zero.
 * <p>
 * This annotation is used define an
 * {@code org.efs.net.codec.ICodec} for an {@link IEfsEvent}
 * instance. All efs event classes which are transmitted across
 * an Aeron publication are required to define
 * {@code @EfsEventInfo}.
 * </p>
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Documented
public @interface EfsEventInfo
{
    /**
     * Returns unique event identifier which is &gt; zero.
     * @return unique event identifier.
     */
    long eventId();

    /**
     * Returns event version which is &gt; zero.
     * @return event version.
     */
    long eventVersion();
} // end of annotation EfsEventInfo
