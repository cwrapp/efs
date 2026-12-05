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

package org.efs.io;

import java.time.Clock;
import java.time.Duration;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import org.efs.dispatcher.IEfsAgent;
import org.efs.io.EfsFile.AccessMode;
import org.efs.io.event.ConnectReplyEvent;
import org.efs.io.event.EfsResult;

/**
 * Base class for publisher and retriever agents.
 *
 * @author <a href="mailto:rapp@acm.org">Charles W. Rapp</a>
 */

public abstract class AbstractTestAgent
    implements IEfsAgent
{
//---------------------------------------------------------------
// Member data.
//

    //-----------------------------------------------------------
    // Constants.
    //

    private static final long MIN_TIME_DELTA = 100_000L;
    private static final long MAX_TIME_DELTA = 5_000_000L;

    //-----------------------------------------------------------
    // Statics.
    //

    /**
     * Used to generate random prices, sizes, and trade delays.
     */
    protected static final Random sRandomizer =
        ThreadLocalRandom.current();

    //-----------------------------------------------------------
    // Locals.
    //

    /**
     * Unique agent name.
     */
    protected final String mAgentName;

    /**
     * Access trade file using this mode.
     */
    protected final AccessMode mAccessMode;

    /**
     * Market data event file.
     */
    protected final EfsFile<TradeEvent> mTradeFile;

    /**
     * Agent connection to trade file.
     */
    protected EfsFileConnection<TradeEvent> mTradeConnection;

    /**
     * Trade connect attempt result.
     */
    protected EfsResult mConnectResult;

    /**
     * Trade connect attempt text.
     */
    protected String mConnectText;

    /**
     * Test clock always updated to latest publish timestamp.
     */
    protected Clock mTestClock;

    /**
     * Used when waiting for an efs file connection.
     */
    private CountDownLatch mConnectSignal;

//---------------------------------------------------------------
// Member methods.
//

    //-----------------------------------------------------------
    // Constructors.
    //

    protected AbstractTestAgent(final String agentName,
                                final AccessMode accessMode,
                                final EfsFile<TradeEvent> tradeFile)
    {
        mAgentName = agentName;
        mAccessMode = accessMode;
        mTradeFile = tradeFile;
    } // end of AbstractTestAgent(STring, AccessMode, EfsFile)

    //
    // end of Constructors.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // IEfsAgent Interface Implementation.
    //

    @Override
    public final String name()
    {
        return (mAgentName);
    } // end of name()

    //
    // end of IEfsAgent Interface Implementation.
    //-----------------------------------------------------------

    //-----------------------------------------------------------
    // Get Methods.
    //

    public final AccessMode accessMode()
    {
        return (mAccessMode);
    } // end of accessMode()

    public final EfsFileConnection<TradeEvent> connection()
    {
        return (mTradeConnection);
    } // end of connection()

    public final long rowCount()
    {
        final EfsFileConnection<TradeEvent> connection =
            (EfsFileConnection<TradeEvent>) mTradeConnection;

        return (connection.rowCount());
    } // end of rowCount()

    public final EfsResult connectResult()
    {
        return (mConnectResult);
    } // end of connectResult()

    public final String connectText()
    {
        return (mConnectText);
    } // end of connectText()

    //
    // end of Get Methods.
    //-----------------------------------------------------------

    /**
     * Returns newly opened connection to trade file.
     * @return newly opened trade file connection.
     */
    public EfsFileConnection<TradeEvent> open()
    {
        mConnectSignal = new CountDownLatch(1);

        mTradeFile.connect(mAccessMode, this, this::onConnect);

        try
        {
            mConnectSignal.await();
        }
        catch (InterruptedException interrupt)
        {}

        return (mTradeConnection);
    } // end of open()

    /**
     * Closes connect to trade file.
     */
    public void close()
    {
        mTradeConnection.close();
    } // end of close()

    protected Duration generateTimeDelta()
    {
        final long nanodelta =
            sRandomizer.nextLong(
                MIN_TIME_DELTA, MAX_TIME_DELTA);

        return (Duration.ofNanos(nanodelta));
    } // end of generateTimeDelta()

    /* package */ void onConnect(final ConnectReplyEvent<TradeEvent> reply)
    {
        mConnectResult = reply.result();
        mTradeConnection = reply.connection();
        mConnectText = reply.text();

        mConnectSignal.countDown();
    } // end of onConnect(ConnectReplyEvent)
} // end of class AbstractTestAgent
