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

package org.efs.net;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.eBus.util.MultiKey2;
import org.agrona.MutableDirectBuffer;
import org.efs.event.IEfsEvent;
import org.efs.event.annotation.EfsEventInfo;
import org.efs.logging.AsyncLoggerFactory;
import org.efs.net.codec.EfsEventHeaderCodec;
import org.efs.net.exception.EncodeException;
import org.efs.net.codec.IEncoder;
import org.slf4j.Logger;

/**
 * Encodes efs events into Aeron buffers. Each event type is
 * associated with an
 * {@link org.efs.event.annotation.EfsEventInfo} identifier and
 * version, which are written in an {@link EfsEventHeader} before
 * the event body. Event body encoding is delegated to the
 * {@link IEncoder} registered for that identifier and version.
 * <p>
 * Register an event encoder with {@link #addEncoder(IEncoder)}
 * before encoding instances of its event class. The mapping can
 * be checked with {@link #hasEncoder(long, long)} and removed
 * with {@link #removeEncoder(IEncoder)}.
 * </p>
 *
 * <h2>Usage example</h2>
 * <p>
 * Define an annotated event and an {@link IEncoder} whose
 * identifier and version match the annotation. Register the
 * encoder, encode the event into a writable Aeron buffer, and
 * use the returned length when publishing the message.
 * </p>
 * <pre>{@code
 * import org.agrona.concurrent.UnsafeBuffer;
 * import org.efs.event.IEfsEvent;
 * import org.efs.event.annotation.EfsEventInfo;
 * import org.efs.net.EfsEncoder;
 * import org.efs.net.EfsOutputBuffer;
 * import org.efs.net.codec.IEncoder;
 *
 * @EfsEventInfo(eventId = 42L, eventVersion = 1L)
 * final class OrderEvent implements IEfsEvent {
 *     private final int orderId;
 *
 *     OrderEvent(final int orderId) {
 *         this.orderId = orderId;
 *     }
 *
 *     int orderId() { return orderId; }
 * }
 *
 * final class OrderEventEncoder implements IEncoder<OrderEvent> {
 *     @Override
 *     public long eventId() { return 42L; }
 *
 *     @Override
 *     public long eventVersion() { return 1L; }
 *
 *     @Override
 *     public EfsOutputBuffer encode(
 *             final OrderEvent event,
 *             final EfsOutputBuffer buffer) {
 *         return buffer.putInt(event.orderId());
 *     }
 * }
 *
 * final EfsEncoder encoder = new EfsEncoder();
 * final OrderEventEncoder orderEncoder = new OrderEventEncoder();
 * encoder.addEncoder(orderEncoder);
 *
 * final UnsafeBuffer message = new UnsafeBuffer(new byte[64]);
 * final int length = encoder.encode(new OrderEvent(123), message);
 * // Publish message with offset 0 and length.
 *
 * // When no longer needed:
 * encoder.removeEncoder(orderEncoder);
 * }</pre>
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsEncoder
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    //
    // Exception messages.
    //

    /**
     * If a {@code null} event encoder is passed to
     * {@code addEncoder}, this results in an
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_ENCODER =
        "eventEncoder is null";

    /**
     * If a {@code null} event is passed to {@code encode}, this
     * results in an {@code NullPointerException} with message
     * {@value}.
     */
    public static final String NULL_EVENT = "event is null";

    /**
     * If a {@code null} buffer is passed to {@code encode}, this
     * results in an {@code NullPointerException} with message
     * {@value}.
     */
    public static final String NULL_BUFFER = "buffer is null";

    /**
     * If event class is missing an {@code @EfsEventInfo} class
     * annotation, then an {@code IllegalArgumentException} is
     * thrown with message {@value}.
     */
    public static final String MISSING_EVENT_INFO =
        "event class %s missing EfsEventInfo class annotation";

    /**
     * If event class {@code @EfsEventInfo} annotation contains
     * an invalid event identifier, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_EVENT_ID =
        "event class %s has invalid event identifier (%d)";

    /**
     * If event class {@code @EfsEventInfo} annotation contains
     * an invalid event version, then an
     * {@code IllegalArgumentException} is thrown with message
     * {@value}.
     */
    public static final String INVALID_EVENT_VERSION =
        "event class %s has invalid event version (%d)";

    /**
     * If an event of an unknown class is passed to
     * {@code encode}, this results in an
     * {@code IllegalStateException} with message {@value}.
     */
    public static final String UNKNOWN_EVENT =
        "unknown event class %s";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * {@link EfsEventHeader} codec singleton.
     */
    private static final EfsEventHeaderCodec sHeaderCodec =
        EfsEventHeaderCodec.getCodec();

    /**
     * Logging subsystem interface.
     */
    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(EfsEncoder.class);

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Maps efs event identifier and version pair to its encoder.
     */
    private final Map<MultiKey2<Long, Long>, IEncoder<?>> mEncoders;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new efs encoder with an empty event encoders
     * map.
     */
    public EfsEncoder()
    {
        mEncoders = new ConcurrentHashMap<>();
    } // end of EfsEncoder()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code true} if given event identifier and version
     * pair is mapped to an encoder; {@code false} if no such
     * mapping exists.
     * @param eventId event class identifier.
     * @param eventVersion event class version.
     * @return {@code true} if given event identifier and version
     * is mapped to an encoder.
     */
    public boolean hasEncoder(final long eventId,
                              final long eventVersion)
    {
        final MultiKey2<Long, Long> key =
            new MultiKey2<>(eventId, eventVersion);

        return (mEncoders.containsKey(key));
    } // end of hasEncoder(long, long)

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Set Methods.
    //

    /**
     * Maps event class identifier and version to its event
     * encoder.
     * @param <E> encoded efs event type.
     * @param eventEncoder encoder for efs event class.
     * @throws NullPointerException
     * if {@code eventEncoder} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code eventClass} is either {@code null}, an empty
     * string, or a blank string.
     * @throws IllegalStateException
     * if {@code eventClass} is already mapped to an encoder.
     */
    @SuppressWarnings ("unchecked")
    public <E extends IEfsEvent> void addEncoder(final IEncoder<E> eventEncoder)
    {
        final MultiKey2<Long, Long> key;
        final IEncoder<E> value;

        Objects.requireNonNull(eventEncoder, NULL_ENCODER);

        key = new MultiKey2<>(eventEncoder.eventId(),
                              eventEncoder.eventVersion());
        value =
            (IEncoder<E>)
                mEncoders.putIfAbsent(key, eventEncoder);

        if (value != null)
        {
            throw (
                new IllegalStateException(
                    String.format(
                        "%s encoder already exists",
                        key)));
        }

        sLogger.info("Added encoder for class {}.", key);
    } // end of addEncoder(IEncoder)

    /**
     * Removes event decoder, dispatch target pair for given
     * event class. Does nothing if event class is not in map.
     * <p>
     * <strong>Note:</strong> once this event class encoder is
     * removed, encoding outbound messages of type
     * {@code eventClass} will throw an exception until event
     * class encoder is added again.
     * </p>
     * @param <E> efs event type.
     * @param eventEncoder remove this event encoder from target
     * table.
     * @throws NullPointerException
     * if {@code eventClass} is {@code null}.
     */
    public <E extends IEfsEvent> void removeEncoder(final IEncoder<E> eventEncoder)
    {
        final MultiKey2<Long, Long> key;

        Objects.requireNonNull(eventEncoder, NULL_ENCODER);

        key = new MultiKey2<>(eventEncoder.eventId(),
                              eventEncoder.eventVersion());
        mEncoders.remove(key, eventEncoder);

        sLogger.info("Removed encoder for class {}.", key);
    } // end of removeEncoder(IEncoder)

    //
    // end of Set Methods.
    //-----------------------------------------------------------

    /**
     * Encodes event to buffer and returns encoded size in bytes.
     * @param <E> efs event type.
     * @param event event to be encoded.
     * @param buffer write encoded event to this aeron buffer.
     * @return encoded size in bytes.
     * @throws NullPointerException
     * if either {@code event} or {@code buffer} is
     * {@code null}.
     * @throws IllegalArgumentException
     * if {@code event} does not have a {@code @EfsEventInfo}
     * class annotation or that annotation contains invalid
     * properties.
     * @throws EncodeException
     * if there is no encoder mapped to {@code event} class
     * or event encoding fails.
     */
    @SuppressWarnings ("unchecked")
    public <E extends IEfsEvent> int encode(final E event,
                                            final MutableDirectBuffer buffer)
    {
        final MultiKey2<Long, Long> key;
        final EfsOutputBuffer efsBuffer;
        final IEncoder<E> bodyEncoder;
        final EfsEventHeader header;

        Objects.requireNonNull(event, NULL_EVENT);
        Objects.requireNonNull(buffer, NULL_BUFFER);

        key = generateKey(event.getClass());
        bodyEncoder = (IEncoder<E>) mEncoders.get(key);

        if (bodyEncoder == null)
        {
            throw (
                new EncodeException.NoEncoderFound(
                    event.getClass()));
        }

        efsBuffer = EfsOutputBuffer.wrap(0, buffer);
        header = new EfsEventHeader((long) key.key(0),
                                    (long) key.key(1));


        sLogger.debug("Encoding {} instance.",
                      (event.getClass()).getName());

        sHeaderCodec.encode(header, efsBuffer);
        bodyEncoder.encode(event, efsBuffer);

        return (efsBuffer.offset());
    } // end of encode(E, EfsOutputBuffer)

    /**
     * Returns event codec key based on the event's
     * {@code @EfsEventInfo} annotation.
     * @param <E> efs event type.
     * @param eventClass efs event class.
     * @return event code key.
     * @throws IllegalArgumentException
     * if {@code event} does not have a {@code @EfsEventInfo}
     * class annotation or that annotation contains invalid
     * properties.
     */
    @SuppressWarnings ("unchecked")
    public static <E extends IEfsEvent> MultiKey2<Long, Long> generateKey(final Class<E> eventClass)
    {
        final EfsEventInfo eventInfo =
            eventClass.getAnnotation(EfsEventInfo.class);
        final long eventId;
        final long eventVersion;

        // Is this event class properly annotated?
        if (eventInfo == null)
        {
            throw (
                new IllegalArgumentException(
                    String.format(
                        MISSING_EVENT_INFO,
                        eventClass.getName())));
        }

        eventId = eventInfo.eventId();
        eventVersion = eventInfo.eventVersion();

        // Does the event info contain valid settings?
        if (eventId <= 0L)
        {
            throw (
                new IllegalArgumentException(
                    String.format(INVALID_EVENT_ID,
                                  eventClass.getName(),
                                  eventId)));
        }

        if (eventVersion <= 0L)
        {
            throw (
                new IllegalArgumentException(
                    String.format(INVALID_EVENT_VERSION,
                                  eventClass.getName(),
                                  eventVersion)));
        }

        return (new MultiKey2<>(eventId, eventVersion));
    } // end of generateKey(Class)
} // end of class EfsEncoder
