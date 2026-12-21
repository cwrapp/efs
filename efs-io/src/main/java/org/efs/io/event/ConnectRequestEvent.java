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

package org.efs.io.event;

import java.util.Objects;
import java.util.function.Consumer;
import net.sf.eBus.util.ValidationException;
import net.sf.eBus.util.Validator;
import org.efs.dispatcher.IEfsAgent;
import org.efs.event.IEfsEvent;
import org.efs.event.IEfsEventBuilder;
import org.efs.io.EfsFile.AccessMode;

/**
 * Used to forward a
 * {@link org.efs.io.EfsFile#connect(AccessMode, IEfsAgent, Consumer) EfsFile.connect(AccessMode, IEfsAgent, Consumer)}
 * to an efs file instance for processing on its dispatcher
 * thread.
 *
 * @param <E> efs file connection event type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class ConnectRequestEvent<E extends IEfsEvent>
    implements IEfsEvent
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
     * A {@code null AccessMode} argument results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_MODE = "mode is null";

    /**
     * A {@code null IEfsAgent} argument results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_AGENT = "agent is null";

    /**
     * A {@code null Consumer} argument results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_CALLBACK = "cb is null";

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Agent is requesting this access type to efs file.
     */
    private final AccessMode mAccessMode;

    /**
     * Agent requesting efs file access.
     */
    private final IEfsAgent mAgent;

    /**
     * Dispatch connect reply to this callback.
     */
    private final Consumer<ConnectReplyEvent<E>> mCallback;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new connect request event based on builder
     * settings.
     * @param builder contains event settings.
     */
    private ConnectRequestEvent(final Builder<E> builder)
    {
        mAccessMode = builder.mAccessMode;
        mAgent = builder.mAgent;
        mCallback = builder.mCallback;
    } // end of ConnectRequestEvent(...)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns access mode to efs file.
     * @return efs file access mode.
     */
    public AccessMode accessMode()
    {
        return (mAccessMode);
    } // end of accessMode()

    /**
     * Returns agent accessing efs file.
     * @return agent accessing efs file.
     */
    public IEfsAgent agent()
    {
        return (mAgent);
    } // end of agent()

    /**
     * Returns agent connect reply callback.
     * @return agent connect reply callback.
     */
    public Consumer<ConnectReplyEvent<E>> callback()
    {
        return (mCallback);
    } // end of callback()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Returns a new {@link Builder} instance.
     * @param <E> efs file event type.
     * @return new {@code Builder} instance.
     */
    public static <E extends IEfsEvent> Builder<E> builder()
    {
        return (new Builder<>());
    } // end of builder()

//---------------------------------------------------------------
// Inner classes.
//

    /**
     * Builds a {@link ConnectRequestEvent} for an agent
     * requesting a connection to an event file.
     * <p>
     * Configure the access mode, requesting agent, and callback
     * that receives the connection reply, then call
     * {@link #build()}.
     * </p>
     * @param <E> efs file event type.
     */
    public static final class Builder<E extends IEfsEvent>
        implements IEfsEventBuilder<ConnectRequestEvent<E>>
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        private AccessMode mAccessMode;
        private IEfsAgent mAgent;
        private Consumer<ConnectReplyEvent<E>> mCallback;

    //-----------------------------------------------------------
    // Member methods.
    //

        //-------------------------------------------------------
        // Constructors.
        //

        private Builder()
        {}

        //
        // end of Constructors.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // IEfsEventBuilder Interface Implementation.
        //

        /**
         * Returns a new connect request event based on this
         * builder's settings.
         * @return new connect request event.
         * @throws ValidationException
         * if this builder does not contain a valid setting.
         */
        @Override
        public ConnectRequestEvent<E> build()
        {
            final Validator problems = new Validator();

            problems.requireNotNull(mAccessMode, "accessMode")
                    .requireNotNull(mAgent, "agent")
                    .requireNotNull(mCallback, "callback")
                    .throwException(ConnectRequestEvent.class);

            return (new ConnectRequestEvent<>(this));
        } // end of build()

        //
        // end of IEfsEventBuilder Interface Implementation.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Set Methods.
        //

        /**
         * Sets agent access mode to efs file.
         * @param mode agent access mode.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code mode} is {@code null}.
         */
        public Builder accessMode(final AccessMode mode)
        {
            mAccessMode =
                Objects.requireNonNull(mode, NULL_MODE);

            return (this);
        } // end of accessMode(AccessMode)

        /**
         * Sets agent accessing efs file.
         * @param agent agent accessing file.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code agent} is {@code null}.
         */
        public Builder agent(final IEfsAgent agent)
        {
            mAgent = Objects.requireNonNull(agent, NULL_AGENT);

            return (this);
        } // end of agent(IEfsAgent)

        /**
         * Sets agent {@link ConnectReplyEvent} callback.
         * @param cb connect reply event callback.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code cb} is {@code null}.
         */
        public Builder callback(final Consumer<ConnectReplyEvent<E>> cb)
        {
            mCallback =
                Objects.requireNonNull(cb, NULL_CALLBACK);

            return (this);
        } // end of callback(Consumer<>)

        //
        // end of Set Methods.
        //-------------------------------------------------------
    } // end of class Builder
} // end of class ConnectRequestEvent
