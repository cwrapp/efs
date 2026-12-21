//

package org.efs.io.event;

import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import java.util.Objects;
import java.util.function.Consumer;
import net.sf.eBus.util.ValidationException;
import net.sf.eBus.util.Validator;
import org.efs.dispatcher.IEfsAgent;
import org.efs.event.IEfsEvent;
import org.efs.event.IEfsEventBuilder;
import org.efs.io.EfsFile;
import org.efs.io.EfsFileConnection;

/**
 * Used to forward result of a
 * {@link EfsFile#connect(EfsFile.AccessMode, IEfsAgent, Consumer)}
 * request.
 *
 * @param <E> efs event type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public final class ConnectReplyEvent<E extends IEfsEvent>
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
     * A {@code null ResultCode} argument results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_RESULT = "result is null";

    /**
     * Text argument which is either an empty string, or blanks
     * results in an {@code IllegalArgumentException} with
     * message {@value}.
     */
    public static final String INVALID_TEXT =
        "text is either an empty string or blank";

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Specifies whether connect request succeeded or failed.
     */
    private final EfsResult mResult;

    /**
     * If {@code mResult} is {@link EfsResult#SUCCESS}, then
     * this is the efs file connection. Will be {@code null} if
     * connect attempt failed.
     */
    @Nullable
    private final EfsFileConnection<E> mConnection;

    /**
     * If {@code mResult} is {@link EfsResult#FAILED}, then this
     * text provides details as to why the connect attempt
     * failed. Will be {@code null} if connect attempt succeeded.
     */
    @Nullable
    private final String mText;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new connect reply event based on builder
     * settings.
     * @param builder contains event settings.
     */
    private ConnectReplyEvent(final Builder<E> builder)
    {
        mResult = builder.mResult;
        mConnection = builder.mConnection;
        mText = builder.mText;
    } // end of ConnectReplyEvent(builder)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns efs file connect request result.
     * @return efs file connect request result.
     */
    public EfsResult result()
    {
        return (mResult);
    } // end of result()

    /**
     * Returns new efs file connection. Returns {@code null}
     * if {@link #result()} is {@link EfsResult#FAILED}.
     * @return efs file connection.
     */
    @Nullable
    public EfsFileConnection<E> connection()
    {
        return (mConnection);
    } // end of connection()

    /**
     * Returns text explaining connect fail. Returns {@code null}
     * if {@link #result()} is {@link EfsResult#SUCCESS}.
     * @return text explaining connect fail.
     */
    @Nullable
    public String text()
    {
        return (mText);
    } // end of text()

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
     * Builds a {@link ConnectReplyEvent} describing the outcome
     * of an event-file connection request.
     * <p>
     * Set the required result and, as appropriate, the created
     * connection or failure text before calling {@link #build()}.
     * </p>
     * @param <E> efs file event type.
     */
    public static final class Builder<E extends IEfsEvent>
        implements IEfsEventBuilder<ConnectReplyEvent<E>>
    {
    //-----------------------------------------------------------
    // Member data.
    //

        //-------------------------------------------------------
        // Locals.
        //

        private EfsResult mResult;
        private EfsFileConnection<E> mConnection;
        private String mText;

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
         * Returns a new connect reply event based on this
         * builder's settings.
         * @return new connect reply event.
         * @throws ValidationException
         * if this builder does not contain a valid setting.
         */
        @Override
        public ConnectReplyEvent<E> build()
        {
            final Validator problems = new Validator();

            problems.requireNotNull(mResult, "result")
                    .throwException(ConnectReplyEvent.class);

            return (new ConnectReplyEvent<>(this));
        } // end of build()

        //
        // end of IEfsEventBuilder Interface Implementation.
        //-------------------------------------------------------

        //-------------------------------------------------------
        // Set Methods.
        //

        /**
         * Sets connect attempt result. If success, then
         * {@link #connection(IEfsConnection)} must be set to a
         * non-{@code null} value.
         * @param result connect attempt result.
         * @return {@code this Builder} instance.
         * @throws NullPointerException
         * if {@code result} is {@code null}.
         */
        public Builder<E> result(@Nonnull final EfsResult result)
        {
            mResult =
                Objects.requireNonNull(result, NULL_RESULT);

            return (this);
        } // end of result(final EfsResultC )

        /**
         * Sets connection created for successful connect
         * request.
         * @param connection new efs file connection.
         * @return {@code this Builder} instance.
         */
        public Builder<E> connection(@Nullable final EfsFileConnection<E> connection)
        {
            mConnection = connection;

            return (this);
        } // end of connection(EfsFileConnection<>)

        /**
         * Sets text explaining a connect failure.
         * @param text explains connect failure. May be
         * {@code null}.
         * @return {@code this Builder} instance.
         * @throws IllegalArgumentException
         * if {@code text} is either an empty string, or blanks.
         */
        public Builder<E> text(@Nullable final String text)
        {
            if (text != null &&
                (text.isEmpty() || text.isBlank()))
            {
                throw (
                    new IllegalArgumentException(INVALID_TEXT));
            }

            mText = text;

            return (this);
        } // end of text(String)

        //
        // end of Set Methods.
        //-------------------------------------------------------
    } // end of class Builder
} // end of class ConnectReplyEvent
