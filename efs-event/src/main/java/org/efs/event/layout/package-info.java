//
// Copyright 2025 Charles W. Rapp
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
 * Contains {@link EfsEventLayout} class which provides a
 * reflective definition of an {@link org.efs.event.IEfsEvent}
 * class. This layout is used for event encoding and decoding.
 * <p style="background-color:#ffcccc;padding:5px;border: 2px solid darkred;">
 * efs API assumes that all classes are loaded by the same class
 * loader or that all {@link java.lang.Class#getName()} returns a
 * unique name for all classes. In short, this API does
 * <em>not</em> support multiple class loaders loading classes
 * with the same fully-qualified name.
  </p>
 */

package org.efs.event.layout;
