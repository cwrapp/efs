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

import jakarta.annotation.Nullable;
import java.util.Iterator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.Future.State;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import javax.annotation.concurrent.Immutable;
import org.efs.event.IEfsEvent;
import org.efs.io.EfsRow;

/**
 * Event use to initialize an efs file on its dispatcher thread.
 *
 * @param <E> efs event type.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

@Immutable
public final class OpenInternalEvent<E extends IEfsEvent>
    implements IEfsEvent,
               Future<State>
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Decrement this signal when efs file open completes
     * (successfully or not).
     */
    private final CountDownLatch mDoneSignal;

    /**
     * If not {@code null}, then used to initialize efs event
     * file rows; otherwise an empty event file is created.
     */
    @Nullable private final Supplier<Iterator<EfsRow<E>>> mInitializer;

    /**
     * Current state of efs file opening.
     */
    private State mState;

    /**
     * Optional exception behind a file open failure.
     */
    @Nullable private Exception mException;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new open efs file event for given initial events
     * supplier.
     * @param initializer initial events supplier.
     */
    public OpenInternalEvent(@Nullable final Supplier<Iterator<EfsRow<E>>> initializer)
    {
        mDoneSignal = new CountDownLatch(1);
        mInitializer = initializer;
        mState = State.RUNNING;
    } // end of OpenInternalEvent(Supplier)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Future Interface Implementation.
    //

    /**
     * Returns {@code false} since efs file opening may not be
     * canceled.
     * @param mayInterruptIfRunning {@code true} if future task
     * may be interrupted.
     * @return {@code false}.
     */
    @Override
    public boolean cancel(final boolean mayInterruptIfRunning)
    {
        return (false);
    } // end of cancel(boolean)

    /**
     * Returns {@code false} since efs file opening may not be
     * canceled.
     * @return {@code false}.
     */
    @Override
    public boolean isCancelled()
    {
        return (false);
    } // end of isCancelled()

    @Override
    public boolean isDone()
    {
        return (mState != State.RUNNING);
    } // end of isDone()

    /**
     * Returns latest state following efs file opening
     * completion.
     * @return latest file opening state.
     * @throws InterruptedException
     * if the wait was interrupted.
     * @throws ExecutionException
     * if efs file opening experienced a failure.
     */
    @Override
    public State get()
        throws InterruptedException,
               ExecutionException
    {
        mDoneSignal.await();

        return (mState);
    } // end of get()

    /**
     * Returns latest state following efs file opening
     * completion.
     * @param timeout maximum wait time.
     * @param unit {@code timeout} time unit.
     * @return latest file opening state.
     * @throws InterruptedException
     * if the wait was interrupted.
     * @throws ExecutionException
     * if efs file opening experienced a failure.
     * @throws TimeoutException
     * if wait timeout was exceeded.
     */
    @Override
    public State get(final long timeout,
                     final TimeUnit unit)
        throws InterruptedException,
               ExecutionException,
               TimeoutException
    {
        boolean result = mDoneSignal.await(timeout, unit);

        // Did the efs file open on time?
        if (!result)
        {
            // No. Throw a TimeoutException.
            mState = State.FAILED;
            mException = new TimeoutException();

            throw ((TimeoutException) mException);
        }

        return (mState);
    } // end of get(long, TimeUnit)

    /**
     * Returns current state of efs file opening.
     * @return current state of efs file opening.
     */
    @Override
    public State state()
    {
        return (mState);
    } // end of state()

    /**
     * Returns exception resulting from efs file opening. May
     * return {@code null}.
     * @return exception resulting from efs file opening.
     */
    @Override
    @Nullable
    public Throwable exceptionNow()
    {
        return (mException);
    } // end of exceptionNow()

    //
    // end of Future Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns efs file initializer. May be {@code null}.
     * @return efs file initializer.
     */
    @Nullable
    public Supplier<Iterator<EfsRow<E>>> initializer()
    {
        return (mInitializer);
    } // end of initializer()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Set Methods.
    //

    /**
     * Marks this efs file open as completed, either successfully
     * or unsuccessfully.
     * @param state file opening completion state.
     * @param jex optional exception associated with file opening
     * failure.
     */
    public void completed(final Future.State state,
                          @Nullable final Exception jex)
    {
        mState = state;
        mException = jex;

        mDoneSignal.countDown();
    } // end of completed(State, Exception, String)

    //
    // end of Set Methods.
    //-----------------------------------------------------------
} // end of class OpenInternalEvent
