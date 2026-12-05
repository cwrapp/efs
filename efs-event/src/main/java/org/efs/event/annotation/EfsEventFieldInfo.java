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
 * Contains an efs event field's place in event encoding. This
 * annotation is used to define event field ordering when
 * encoding an efs event. Field index should be &ge; zero and
 * in strictly increasing order with no gaps.
 * <p>
 * This annotation is used define an
 * {@code org.efs.net.codec.ICodec} for an {@link IEfsEvent}
 * instance. See TODO for how to generate an efs event codec
 * automatically.
 * </p>
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@Documented
public @interface EfsEventFieldInfo
{
    /**
     * Returns field's index into the encoded
     * @return field encoding index.
     */
    int fieldIndex();
} // end of annotation EfsEventFieldInfo
