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
 * Codecs for encoding and decoding arbitrary-precision numeric
 * values. These codecs serialize values into {@code EfsBuffer}
 * instances for use in efs event messages.
 *
 * <table class="codec-table">
 *   <caption>Supported numeric types and their efs codecs</caption>
 *   <tr><th>Java type</th><th>efs codec</th></tr>
 *   <tr><td>{@link java.math.BigDecimal}</td><td>{@link BigDecimalCodec}</td></tr>
 *   <tr><td>{@link java.math.BigInteger}</td><td>{@link BigIntegerCodec}</td></tr>
 *   <tr><td>{@link org.decimal4j.api.Decimal}</td><td>{@link Decimal4jCodec}</td></tr>
 * </table>
 */

package org.efs.net.codec.number;
