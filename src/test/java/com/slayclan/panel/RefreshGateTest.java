package com.slayclan.panel;

import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RefreshGateTest
{
	private final AtomicLong clock = new AtomicLong(1_000_000);
	private final RefreshGate gate = new RefreshGate(clock::get);

	@Test
	public void thePanelAsksTheBotTheFirstTimeItIsOpened()
	{
		assertTrue(gate.due());
		assertEquals(0, gate.secondsUntilNextAsk());
	}

	@Test
	public void reopeningThePanelWithinAMinuteDoesNotAskTheBotAgain()
	{
		gate.asked();
		clock.addAndGet(59_000);

		assertFalse(gate.due());
	}

	@Test
	public void anOpenPanelAsksTheBotByItselfEveryMinute()
	{
		gate.asked();
		clock.addAndGet(59_000);
		assertFalse(gate.due());

		clock.addAndGet(1_000);
		assertTrue(gate.due());
	}

	@Test
	public void theCountdownToTheNextAskStartsAtAMinuteRightAfterAsking()
	{
		gate.asked();

		assertEquals(60, gate.secondsUntilNextAsk());

		clock.addAndGet(25_000);

		assertEquals(35, gate.secondsUntilNextAsk());
	}

	@Test
	public void theCountdownRoundsUpSoItNeverShowsZeroBeforeThePanelAsks()
	{
		gate.asked();
		clock.addAndGet(59_900);

		assertEquals(1, gate.secondsUntilNextAsk());
		assertFalse(gate.due());
	}

	@Test
	public void aChangedTokenOrLoginLetsThePanelAskAtOnce()
	{
		gate.asked();

		gate.reset();

		assertTrue(gate.due());
		assertEquals(0, gate.secondsUntilNextAsk());
	}
}
