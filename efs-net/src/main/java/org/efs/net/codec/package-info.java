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
 * Encoders and decoders for values that can be serialized in
 * efs event messages. Codecs implement {@link ICodec} to encode
 * values into buffers and decode them back into Java objects.
 * Numeric and Java time codecs are provided in the
 * {@code number} and {@code time} subpackages.
 *
 * <table class="codec-table">
 *   <caption>Supported types and their efs codecs</caption>
 *   <tr><th>Java type</th><th>efs codec</th></tr>
 *   <tr><td>{@link java.lang.Object} arrays ({@code T[]})</td><td>{@link ArrayCodec}</td></tr>
 *   <tr><td>{@link java.lang.Class}</td><td>{@link ClassCodec}</td></tr>
 *   <tr><td>{@link org.efs.net.EfsEventHeader}</td><td>{@link EfsEventHeaderCodec}</td></tr>
 *   <tr><td>{@link java.lang.Enum}</td><td>{@link EnumCodec}</td></tr>
 *   <tr><td>{@link java.io.File}</td><td>{@link FileCodec}</td></tr>
 *   <tr><td>{@link java.lang.String}</td><td>{@link StringCodec}</td></tr>
 *   <tr><td>{@link java.net.URI}</td><td>{@link URICodec}</td></tr>
 *   <tr><td>{@link java.util.UUID}</td><td>{@link UUIDCodec}</td></tr>
 *   <tr><td>{@link java.math.BigDecimal}</td><td>{@link org.efs.net.codec.number.BigDecimalCodec}</td></tr>
 *   <tr><td>{@link java.math.BigInteger}</td><td>{@link org.efs.net.codec.number.BigIntegerCodec}</td></tr>
 *   <tr><td>{@link org.decimal4j.api.Decimal}</td><td>{@link org.efs.net.codec.number.Decimal4jCodec}</td></tr>
 *   <tr><td>{@link java.time.Duration}</td><td>{@link org.efs.net.codec.time.DurationCodec}</td></tr>
 *   <tr><td>{@link java.time.Instant}</td><td>{@link org.efs.net.codec.time.InstantCodec}</td></tr>
 *   <tr><td>{@link java.time.LocalDate}</td><td>{@link org.efs.net.codec.time.LocalDateCodec}</td></tr>
 *   <tr><td>{@link java.time.LocalDateTime}</td><td>{@link org.efs.net.codec.time.LocalDateTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.LocalTime}</td><td>{@link org.efs.net.codec.time.LocalTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.MonthDay}</td><td>{@link org.efs.net.codec.time.MonthDayCodec}</td></tr>
 *   <tr><td>{@link java.time.OffsetDateTime}</td><td>{@link org.efs.net.codec.time.OffsetDateTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.OffsetTime}</td><td>{@link org.efs.net.codec.time.OffsetTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.Period}</td><td>{@link org.efs.net.codec.time.PeriodCodec}</td></tr>
 *   <tr><td>{@link java.time.Year}</td><td>{@link org.efs.net.codec.time.YearCodec}</td></tr>
 *   <tr><td>{@link java.time.YearMonth}</td><td>{@link org.efs.net.codec.time.YearMonthCodec}</td></tr>
 *   <tr><td>{@link java.time.ZoneId}</td><td>{@link org.efs.net.codec.time.ZoneIdCodec}</td></tr>
 *   <tr><td>{@link java.time.ZoneOffset}</td><td>{@link org.efs.net.codec.time.ZoneOffsetCodec}</td></tr>
 *   <tr><td>{@link java.time.ZonedDateTime}</td><td>{@link org.efs.net.codec.time.ZonedDateTimeCodec}</td></tr>
 * </table>
 */

package org.efs.net.codec;
