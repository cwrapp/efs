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
 * Codecs for encoding and decoding Java time values, including
 * dates, times, durations, periods, and time-zone identifiers.
 * These codecs serialize values into {@code EfsBuffer}
 * instances for use in efs event messages.
 *
 * <table class="codec-table">
 *   <caption>Supported Java time types and their efs codecs</caption>
 *   <tr><th>Java time class</th><th>efs codec</th></tr>
 *   <tr><td>{@link java.time.Duration}</td><td>{@link DurationCodec}</td></tr>
 *   <tr><td>{@link java.time.Instant}</td><td>{@link InstantCodec}</td></tr>
 *   <tr><td>{@link java.time.LocalDate}</td><td>{@link LocalDateCodec}</td></tr>
 *   <tr><td>{@link java.time.LocalDateTime}</td><td>{@link LocalDateTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.LocalTime}</td><td>{@link LocalTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.MonthDay}</td><td>{@link MonthDayCodec}</td></tr>
 *   <tr><td>{@link java.time.OffsetDateTime}</td><td>{@link OffsetDateTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.OffsetTime}</td><td>{@link OffsetTimeCodec}</td></tr>
 *   <tr><td>{@link java.time.Period}</td><td>{@link PeriodCodec}</td></tr>
 *   <tr><td>{@link java.time.Year}</td><td>{@link YearCodec}</td></tr>
 *   <tr><td>{@link java.time.YearMonth}</td><td>{@link YearMonthCodec}</td></tr>
 *   <tr><td>{@link java.time.ZoneId}</td><td>{@link ZoneIdCodec}</td></tr>
 *   <tr><td>{@link java.time.ZoneOffset}</td><td>{@link ZoneOffsetCodec}</td></tr>
 *   <tr><td>{@link java.time.ZonedDateTime}</td><td>{@link ZonedDateTimeCodec}</td></tr>
 * </table>
 */

package org.efs.net.codec.time;
