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
import net.sf.eBus.util.ValidationException;
import net.sf.eBus.util.Validator;
import org.efs.event.IEfsEvent;
import org.efs.event.IEfsEventBuilder;
import org.efs.io.EfsFileConnection;

/**
 * Passes a closed {@link EfsFileConnection} to {@code IEfsFile}
 * dispatcher thread.
 *
 * @param <E> connection efs event type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class DisconnectEvent<E extends IEfsEvent>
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
     * A {@code null EfsFileConnection} argument results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_CONNECTION =
        "connection  is null";

    //-----------------------------------------------------------
    // Locals.
    //

    private final EfsFileConnection<E> mConnection;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new instance of DisconnectEvent.
     */
    private DisconnectEvent(final Builder<E> builder)
    {
        mConnection = builder.mConnection;
    } // end of DisconnectEvent(Builder)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns closed efs file connection.
     * @return closed efs file connection.
     */
    public EfsFileConnection<E> connection()
    {
        return (mConnection);
    } // end of connection()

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
     * Builds a {@link DisconnectEvent} identifying the
     * connection that has been disconnected from an event file.
     * <p>
     * Set the connection and call {@link #build()} to create the
     * event.
     * </p>
     * @param <E> efs file connection event type.
     */
    public static final class Builder<E extends IEfsEvent>
        implements IEfsEventBuilder<DisconnectEvent<E>>
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        private EfsFileConnection<E> mConnection;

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
         * Returns a new disconnect event based on this
         * builder's settings.
         * @return new disconnect event.
         * @throws ValidationException
         * if this builder does not contain a valid setting.
         */
        @Override
        public DisconnectEvent<E> build()
        {
            final Validator problems = new Validator();

            problems.requireNotNull(mConnection, "connection")
                    .throwException(DisconnectEvent.class);

            return (new DisconnectEvent<>(this));
        } // end of build()

        //
        // end of IEfsEventBuilder Interface Implementation.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Set Methods.
        //

        /**
         * Sets now disconnected connection.
         * @param connection disconnected connection.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code connection} is {@code null}.
         */
        public Builder<E> connection(final EfsFileConnection<E> connection)
        {
            mConnection =
                Objects.requireNonNull(
                    connection, NULL_CONNECTION);

            return (this);
        } // end of connection(IEfsConnection)

        //
        // end of Set Methods.
        //-------------------------------------------------------
    } // end of class Builder
} // end of class DisconnectEvent
