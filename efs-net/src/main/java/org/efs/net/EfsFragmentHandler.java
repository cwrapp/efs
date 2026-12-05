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

import io.aeron.logbuffer.FragmentHandler;
import io.aeron.logbuffer.Header;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.eBus.util.MultiKey2;
import org.agrona.DirectBuffer;
import org.efs.dispatcher.EfsDispatchTarget;
import org.efs.event.IEfsEvent;
import org.efs.logging.AsyncLoggerFactory;
import org.efs.net.codec.EfsEventHeaderCodec;
import org.efs.net.codec.IDecoder;
import org.slf4j.Logger;

/**
 * Handles Aeron message fragments containing encoded efs events.
 * The event header identifies the event type and version; a
 * decoder registered for that pair decodes the event body and
 * forwards the resulting event to its configured dispatch
 * target.
 * <p>
 * Register and remove event decoder/target pairs with
 * {@link #addTarget(Class, IDecoder, EfsDispatchTarget)} and
 * {@link #removeTarget(Class)}. Messages with unregistered
 * headers, or messages that cannot be decoded or dispatched,
 * are ignored after the failure is logged.
 * </p>
 * <p>
 * <strong>Note:</strong> this {@code FragmentHandler}
 * <em>must</em> be wrapped within an
 * {@link io.aeron.FragmentAssembler} since
 * {@code EfsFragmentHandler} does not perform fragment assembly.
 * </p>
 * <p>
 * <strong>Note:</strong> this {@code FragmentHandler} does
 * <em>not</em> perform bounds checking when extracting values
 * from an {@link EfsInputBuffer}. It is dependent on the
 * bounds checking provided by Aeron {@code DirectBuffer}.
 * </p>
 * <p>
 * The power behind this Aeron fragment handler is that it
 * combines the {@link IDecoder} with the method used to
 * process the decoded event. This removes the cycles needed to
 * route a decoded event to its destination method.
 * </p>
 *
 * <h2>Usage example</h2>
 * <p>
 * Register an event decoder and dispatch target, then give a
 * {@link io.aeron.FragmentAssembler} wrapping this handler to
 * the Aeron subscription. This example assumes the
 * {@code app-workers} dispatcher has already been configured
 * and started.
 * </p>
 * <pre>{@code
 * import io.aeron.FragmentAssembler;
 * import io.aeron.logbuffer.FragmentHandler;
 * import org.efs.dispatcher.EfsDispatchTarget;
 * import org.efs.dispatcher.EfsDispatcher;
 * import org.efs.dispatcher.IEfsAgent;
 * import org.efs.event.IEfsEvent;
 * import org.efs.event.annotation.EfsEventInfo;
 * import org.efs.net.EfsFragmentHandler;
 * import org.efs.net.EfsInputBuffer;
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
 * final class OrderAgent implements IEfsAgent {
 *     @Override
 *     public String name() { return "order-agent"; }
 *
 *     void onOrder(final OrderEvent event) {
 *         // Process the event.
 *     }
 * }
 *
 * final OrderAgent agent = new OrderAgent();
 * EfsDispatcher.register(agent, "app-workers");
 *
 * final EfsFragmentHandler handler = new EfsFragmentHandler();
 * final EfsDispatchTarget<OrderEvent> target =
 *     new EfsDispatchTarget<>(agent::onOrder, agent);
 * handler.addTarget(
 *     OrderEvent.class,
 *     (EfsInputBuffer buffer) -> new OrderEvent(buffer.getInt()),
 *     target);
 *
 * // Pass this handler to the Aeron subscription.
 * final FragmentHandler assembledHandler =
 *     new FragmentAssembler(handler);
 *
 * // When the subscription is stopped and drained:
 * handler.removeTarget(OrderEvent.class);
 * EfsDispatcher.deregister(agent);
 * }</pre>
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class EfsFragmentHandler
    implements FragmentHandler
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
     * If a {@code null} event class is passed to
     * {@code addTarget}, this results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_EVENT_CLASS =
        "eventClass is null";

    /**
     * If a {@code null} event decoder is passed to
     * {@code addTarget}, this results in an
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_DECODER =
        "eventDecoder is null";

    /**
     * If a {@code null} dispatch target is passed to
     * {@code addTarget}, this results in an
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_DISPATCH_TARGET =
        "target is null";

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * {@link EfsEventHeader} codec singleton used to decode
     * header preceding event.
     */
    private static final EfsEventHeaderCodec sHeaderCodec =
        EfsEventHeaderCodec.getCodec();

    /**
     * Logging subsystem interface.
     */
    private static final Logger sLogger =
        AsyncLoggerFactory.getLogger(EfsFragmentHandler.class);

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Maps efs event class identifier and version to its
     * decoder, dispatch target pair.
     */
    private final Map<MultiKey2<Long, Long>, DecodeTarget<?>> mTargets;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new efs fragment handler with an empty event
     * target map.
     */
    public EfsFragmentHandler()
    {
        mTargets = new ConcurrentHashMap<>();
    } // end of EfsFragmentHandler()

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // FragmentHandler Interface Implementation.
    //

    /**
     * Decodes the event header from a message fragment, then
     * uses its event identifier and version to find the decoder
     * and dispatch target. If a matching target exists, the
     * event body is decoded and dispatched; otherwise the
     * fragment is ignored.
     * <p>
     * Note: this fragment handler is dependent on being wrapped
     * in a {@code io.aeron.FragmentAssembler} which means that
     * only a complete event is delivered to this method.
     * </p>
     * <p>
     * Note that no exceptions are thrown from this method as
     * this results in unknown Aeron behavior. Instead, detected
     * errors are logged at {@code warn} level.
     * </p>
     * @param buffer Aeron read-only buffer containing the
     * encoded event.
     * @param offset offset of the fragment's first byte in
     * {@code buffer}.
     * @param length number of valid bytes in the fragment.
     * @param header Aeron message header.
     */
    @Override
    public void onFragment(final DirectBuffer buffer,
                           final int offset,
                           final int length,
                           final Header header)
    {
        final EfsInputBuffer efsBuffer =
            EfsInputBuffer.wrap(offset, length, buffer);
        final EfsEventHeader efsHeader = decodeHeader(efsBuffer);

        sLogger.debug("Decoding event, offset={}, length={}.",
                      offset,
                      length);

        if (efsHeader != null)
        {
            final MultiKey2<Long, Long> key =
                efsHeader.codecKey();
            final DecodeTarget<?> target = mTargets.get(key);

            if (target == null)
            {
                sLogger.warn(
                    "event class {} not supported, decode failed.",
                        key);
            }
            else
            {
                target.decodeAndDispatch(efsBuffer);
            }
        }
    } // end of EfsFragmentHandler()

    //
    // end of FragmentHandler Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns {@code true} if given event class is mapped to a
     * decoder, dispatch target pair; {@code false} if no such
     * mapping exists.
     * @param <E> efs event type.
     * @param eventClass efs event class.
     * @return {@code true} if given event class is mapped to a
     * decoder, dispatch target pair.
     * @throws NullPointerException
     * if {@code eventClass} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code eventClass} does not have a
     * {@code @EfsEventInfo} class annotation or that annotation
     * contains invalid properties.
     */
    public <E extends IEfsEvent> boolean hasTarget(final Class<E> eventClass)
    {
        final MultiKey2<Long, Long> key;

        Objects.requireNonNull(eventClass, NULL_EVENT_CLASS);

        key = EfsEncoder.generateKey(eventClass);

        return (mTargets.containsKey(key));
    } // end of hasTarget(Class)

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Set Methods.
    //

    /**
     * Maps event class to an event decoder, dispatch target
     * pair. Forwards decoded event instance to dispatch
     * target.
     * @param <E> efs event type.
     * @param eventClass efs event class.
     * @param eventDecoder decoder for efs event class.
     * @param target dispatch decoded events to this target.
     * @throws NullPointerException
     * if {@code eventClass}, {@code eventDecoder}, or
     * {@code target} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code eventClass} does not have a
     * {@code @EfsEventInfo} class annotation or that annotation
     * contains invalid properties.
     * @throws IllegalStateException
     * if {@code eventClass} is already mapped to a decoder,
     * target pair.
     */
    @SuppressWarnings ("unchecked")
    public <E extends IEfsEvent> void addTarget(final Class<E> eventClass,
                                                final IDecoder<E> eventDecoder,
                                                final EfsDispatchTarget<E> target)
    {
        final MultiKey2<Long, Long> key;
        final DecodeTarget<E> value;

        Objects.requireNonNull(eventClass, NULL_EVENT_CLASS);
        Objects.requireNonNull(eventDecoder, NULL_DECODER);
        Objects.requireNonNull(target, NULL_DISPATCH_TARGET);

        key = EfsEncoder.generateKey(eventClass);
        value =
            (DecodeTarget<E>) mTargets.putIfAbsent(
                key,
                new DecodeTarget<>(eventDecoder, target));

        if (value != null)
        {
            throw (
                new IllegalStateException(
                    String.format(
                        "%s target already exists",
                        eventClass.getName())));
        }
    } // end of addTarget(Class, IDecoder, EfsDispatchTarget)

    /**
     * Removes event decoder, dispatch target pair for given
     * event class. Does nothing if event class is not in map.
     * <p>
     * <strong>Note:</strong> once this event class target is
     * removed, all inbound messages of type {@code eventClass}
     * will be ignored until event class target is added
     * again.
     * </p>
     * @param <E> efs event type.
     * @param eventClass efs event class.
     * @throws NullPointerException
     * if {@code eventClass} is {@code null}.
     * @throws IllegalArgumentException
     * if {@code eventClass} does not have a
     * {@code @EfsEventInfo} class annotation or that annotation
     * contains invalid properties.
     */
    @SuppressWarnings ("unchecked")
    public <E extends IEfsEvent> void removeTarget(final Class<E> eventClass)
    {
        final MultiKey2<Long, Long> key;

        Objects.requireNonNull(eventClass, NULL_EVENT_CLASS);

        key = EfsEncoder.generateKey(eventClass);
        mTargets.remove(key);
    } // end of removeTarget(Class)

    //
    // end of Set Methods.
    //-----------------------------------------------------------

    /**
     * Returns efs event header decoded from given buffer.
     * Returns {@code null} if decode failed.
     * @param efsBuffer contains encoded efs event header.
     * @return decoded efs event header.
     */
    @Nullable
    private EfsEventHeader decodeHeader(final EfsInputBuffer efsBuffer)
    {
        EfsEventHeader retval = null;

        try
        {
            retval = sHeaderCodec.decode(efsBuffer);
        }
        catch (Exception jex)
        {
            sLogger.warn(
                "attempt to decode efs event header failed.",
                jex);
        }

        return (retval);
    } // end of decodeHeader(EfsInputBuffer)

//---------------------------------------------------------------
// Inner classes.
//

    /**
     * Combines efs event decoder with dispatch target. When
     * an event is successfully decoded, it is forwarded to
     * dispatcher target.
     */
    private static final class DecodeTarget<E extends IEfsEvent>
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        /**
         * Used to decode efs event.
         */
        @Nonnull private final IDecoder<E> mDecoder;

        /**
         * Dispatch decoded event to this target.
         */
        @Nonnull private final EfsDispatchTarget<E> mTarget;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        /**
         * Creates a new decode, dispatch target pair.
         * @param decoder efs event decoder.
         * @param target efs event dispatch target.
         */
        private DecodeTarget(@Nonnull final IDecoder<E> decoder,
                             @Nonnull final EfsDispatchTarget<E> target)
        {
            mDecoder = decoder;
            mTarget = target;
        } // end of DecodeTarget(IDecoder, EfsDispatchTarget)

        //
        // end of Constructors.
        //-------------------------------------------------------

        /**
         * Decodes efs event in buffer and dispatches to
         * target. If decode or dispatch fails, this is logged
         * @param buffer aeron read-only buffer wrapper.
         */
        private void decodeAndDispatch(final EfsInputBuffer buffer)
        {
            try
            {
                final E event = mDecoder.decode(buffer);

                mTarget.dispatch(event);
            }
            catch (Exception jex)
            {
                sLogger.warn(
                    "attempt to decode and dispatch event failed.",
                    jex);
            }
        } // end of decodeAndDispatch(EfsInputBuffer)
    } // end of class DecodeTarget
} // end of class EfsFragmentHandler
