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
 * Encodes and decodes efs events in Aeron buffers. Each event
 * type is identified by an {@link org.efs.event.annotation.EfsEventInfo}
 * annotation containing a stable, positive event identifier and
 * version. An {@link EfsEncoder} writes this identifier and
 * version before the encoded event body. An
 * {@link EfsFragmentHandler} reads the header, selects the
 * registered decoder, and dispatches the decoded event to its
 * configured {@link org.efs.dispatcher.EfsDispatchTarget}.
 * <p>
 * Event body encoders implement {@link org.efs.net.codec.IEncoder}
 * and decoders implement {@link org.efs.net.codec.IDecoder}.
 * Use {@link EfsOutputBuffer} and {@link EfsInputBuffer} to
 * write and read fields in a consistent order. The codecs in
 * {@link org.efs.net.codec} provide implementations for common
 * Java types.
 * </p>
 *
 * <h2>Application example</h2>
 * <p>
 * The following example defines a simple event and codec,
 * registers encoding and decoding, and shows where the encoded
 * bytes and fragment handler fit into an application's Aeron
 * transport. It assumes an efs dispatcher named
 * {@code app-workers} has already been configured and started.
 * The application sends the returned buffer range through its
 * Aeron publication, and supplies the fragment handler to its
 * Aeron subscription.
 * </p>
 * <pre>{@code
 * import org.agrona.concurrent.UnsafeBuffer;
 * import org.efs.dispatcher.EfsDispatchTarget;
 * import org.efs.dispatcher.EfsDispatcher;
 * import org.efs.dispatcher.IEfsAgent;
 * import org.efs.event.IEfsEvent;
 * import org.efs.event.annotation.EfsEventInfo;
 * import org.efs.net.EfsEncoder;
 * import org.efs.net.EfsFragmentHandler;
 * import org.efs.net.EfsInputBuffer;
 * import org.efs.net.EfsOutputBuffer;
 * import org.efs.net.codec.IDecoder;
 * import org.efs.net.codec.IEncoder;
 *
 * public final class PriceTransportExample {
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
 *         int instrumentId() { return instrumentId; }
 *         long priceInCents() { return priceInCents; }
 *     }
 *
 *     static final class PriceUpdateCodec
 *         implements IEncoder<PriceUpdate>, IDecoder<PriceUpdate> {
 *         @Override
 *         public long eventId() { return 42L; }
 *
 *         @Override
 *         public long eventVersion() { return 1L; }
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
 *             return new PriceUpdate(buffer.getInt(), buffer.getLong());
 *         }
 *     }
 *
 *     static final class PriceAgent implements IEfsAgent {
 *         @Override
 *         public String name() { return "price-handler"; }
 *
 *         void onPriceUpdate(final PriceUpdate event) {
 *             // Process the update.
 *         }
 *     }
 *
 *     static final class PriceTransport {
 *         private final PriceAgent agent = new PriceAgent();
 *         private final PriceUpdateCodec codec = new PriceUpdateCodec();
 *         private final EfsEncoder encoder = new EfsEncoder();
 *         private final EfsFragmentHandler fragmentHandler =
 *             new EfsFragmentHandler();
 *
 *         void start() {
 *             // The dispatcher must be configured and started first.
 *             // Register the agent before creating its dispatch target.
 *             EfsDispatcher.register(agent, "app-workers");
 *             final EfsDispatchTarget<PriceUpdate> target =
 *                 new EfsDispatchTarget<>(agent::onPriceUpdate, agent);
 *
 *             encoder.addEncoder(codec);
 *             fragmentHandler.addTarget(PriceUpdate.class, codec, target);
 *         }
 *
 *         int encode(final PriceUpdate update,
 *                    final UnsafeBuffer message) {
 *             return encoder.encode(update, message);
 *         }
 *
 *         EfsFragmentHandler fragmentHandler() {
 *             return fragmentHandler;
 *         }
 *
 *         void stop() {
 *             // Stop the Aeron subscription before removing its handler.
 *             fragmentHandler.removeTarget(PriceUpdate.class);
 *             encoder.removeEncoder(codec);
 *             EfsDispatcher.deregister(agent);
 *         }
 *     }
 *
 *     public static void main(final String[] args) {
 *         final PriceTransport transport = new PriceTransport();
 *         transport.start();
 *
 *         final UnsafeBuffer message = new UnsafeBuffer(new byte[128]);
 *         final int length =
 *             transport.encode(new PriceUpdate(7, 12345L), message);
 *         // Publish message with offset 0 and length.
 *         // Give transport.fragmentHandler() to the Aeron subscription.
 *
 *         // After stopping and draining the subscription:
 *         transport.stop();
 *     }
 * }
 * }</pre>
 * <p>
 * Both sides must use the same event identifier, version, and
 * field encoding order. When an event's wire format changes
 * incompatibly, assign it a new version and register the
 * corresponding encoder and decoder. The fragment handler logs
 * malformed headers, unregistered event types, and decode or
 * dispatch failures rather than propagating exceptions into
 * Aeron.
 * </p>
 */

package org.efs.net;
