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

import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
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
    implements IEfsEvent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    // Exception messages.

    /**
     * A {@code null} signal results in a
     * {@code NullPointerException} with message {@value}.
     */
    public static final String NULL_SIGNAL =
        "doneSignal is null";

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

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    /**
     * Creates a new open efs file event for given initial events
     * supplier.
     * @param doneSignal signal used to report when efs event
     * file initialization is complete.
     * @param initializer initial events supplier.
     */
    public OpenInternalEvent(@Nonnull final CountDownLatch doneSignal,
                             @Nullable final Supplier<Iterator<EfsRow<E>>> initializer)
    {
        mDoneSignal =
            Objects.requireNonNull(doneSignal, NULL_SIGNAL);
        mInitializer = initializer;
    } // end of OpenInternalEvent(CountDownLatch, Supplier)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    /**
     * Returns count down latch used to report when efs event
     * file initialization is complete.
     * @return initialization complete signal.
     */
    public CountDownLatch doneSignal()
    {
        return (mDoneSignal);
    } // end of doneSignal()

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
} // end of class OpenInternalEvent
