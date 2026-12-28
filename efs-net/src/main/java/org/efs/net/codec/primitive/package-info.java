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
 * These codecs are used for {@code Object} equivalents to Java
 * primitives. These reason these codecs exist is due to
 * javassist-generated code does not support autoboxing. If an
 * {@link org.efs.event.IEfsEvent efs event} uses such
 * primitive-equivalent class for a field, then a
 * {@code org.efs.net.codec.primitive} codec must be used for
 * that field.
 */

package org.efs.net.codec.primitive;
