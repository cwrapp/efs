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
 * Annotations that describe efs event identity and event field
 * order. {@link EfsEventInfo} assigns an event class a positive
 * identifier and version. The pair identifies the event format
 * when an event is encoded and decoded. {@link EfsEventFieldInfo}
 * marks accessor methods with their position in that format.
 * Field indexes start at zero and must increase without gaps.
 * <p>
 * These annotations provide runtime metadata; they do not
 * themselves implement serialization or generate codecs.
 * Applications can use the metadata when defining or validating
 * event codecs. For network encoding, keep the field indexes in
 * sync with the order used by the event's
 * {@code org.efs.net.codec.IEncoder} and
 * {@code org.efs.net.codec.IDecoder}.
 * </p>
 * <p>
 * A {@code IEfsEvent} codec generator is planned as a future
 * release.
 * </p>
 *
 * <h2>Application example</h2>
 * <p>
 * The example declares an event identity and marks its accessor
 * methods in wire-format order. Its codec uses that same order
 * explicitly when writing and reading an event body.
 * </p>
 * <pre>{@code
 * import org.efs.event.IEfsEvent;
 * import org.efs.event.annotation.EfsEventFieldInfo;
 * import org.efs.event.annotation.EfsEventInfo;
 * import org.efs.net.EfsEncoder;
 * import org.efs.net.EfsInputBuffer;
 * import org.efs.net.EfsOutputBuffer;
 * import org.efs.net.codec.IDecoder;
 * import org.efs.net.codec.IEncoder;
 * import org.agrona.concurrent.UnsafeBuffer;
 *
 * public final class PriceEventApplication {
 *     @EfsEventInfo(eventId = 42L, eventVersion = 1L)
 *     static final class PriceUpdate implements IEfsEvent {
 *         private final int instrumentId;
 *         private final long priceInCents;
 *
 *         PriceUpdate(final int instrumentId, final long priceInCents) {
 *             this.instrumentId = instrumentId;
 *             this.priceInCents = priceInCents;
 *         }
 *
 *         @EfsEventFieldInfo(fieldIndex = 0)
 *         public int instrumentId() {
 *             return instrumentId;
 *         }
 *
 *         @EfsEventFieldInfo(fieldIndex = 1)
 *         public long priceInCents() {
 *             return priceInCents;
 *         }
 *     }
 *
 *     static final class PriceUpdateCodec
 *         implements IEncoder<PriceUpdate>, IDecoder<PriceUpdate> {
 *         @Override
 *         public long eventId() {
 *             return PriceUpdate.class
 *                 .getAnnotation(EfsEventInfo.class).eventId();
 *         }
 *
 *         @Override
 *         public long eventVersion() {
 *             return PriceUpdate.class
 *                 .getAnnotation(EfsEventInfo.class).eventVersion();
 *         }
 *
 *         @Override
 *         public EfsOutputBuffer encode(
 *                 final PriceUpdate event,
 *                 final EfsOutputBuffer buffer) {
 *             return buffer.putInt(event.instrumentId())
 *                          .putLong(event.priceInCents());
 *         }
 *
 *         @Override
 *         public PriceUpdate decode(final EfsInputBuffer buffer) {
 *             return new PriceUpdate(
 *                 buffer.getInt(), buffer.getLong());
 *         }
 *     }
 *
 *     public static void main(final String[] args) {
 *         // Register the codec before encoding this event type.
 *         final PriceUpdateCodec codec = new PriceUpdateCodec();
 *         final EfsEncoder encoder = new EfsEncoder();
 *         encoder.addEncoder(codec);
 *
 *         final UnsafeBuffer aeronBuffer =
 *             new UnsafeBuffer(new byte[128]);
 *         final PriceUpdate event = new PriceUpdate(7, 12345L);
 *         final int encodedLength =
 *             encoder.encode(event, aeronBuffer);
 *
 *         // Publish aeronBuffer from offset zero for encodedLength bytes.
 *         encoder.removeEncoder(codec);
 *     }
 * }
 * }</pre>
 * <p>
 * Assign an identifier that is unique within the application's
 * event protocol and keep it stable. Increment the version when
 * introducing an incompatible wire-format change; deployments
 * that communicate must agree on the identifier, version, and
 * field layout. Apply {@link EfsEventFieldInfo} to accessor
 * (getter) methods (not fields), and give each encoded field a
 * contiguous index beginning at zero.
 * </p>
 */

package org.efs.event.annotation;
