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
		assertTrue(gate.dueOnOpen());
		assertTrue(gate.dueWhileOpen());
		assertEquals(0, gate.secondsUntilRefresh());
	}

	@Test
	public void reopeningThePanelWithinAMinuteDoesNotAskTheBotAgain()
	{
		gate.asked();
		clock.addAndGet(59_000);

		assertFalse(gate.dueOnOpen());
		assertEquals(1, gate.secondsUntilRefresh());
	}

	@Test
	public void theRefreshButtonWorksAgainAfterAMinute()
	{
		gate.asked();
		clock.addAndGet(60_000);

		assertTrue(gate.dueOnOpen());
		assertEquals(0, gate.secondsUntilRefresh());
	}

	@Test
	public void anOpenPanelAsksTheBotByItselfEveryFiveMinutes()
	{
		gate.asked();
		clock.addAndGet(299_000);
		assertFalse(gate.dueWhileOpen());

		clock.addAndGet(1_000);
		assertTrue(gate.dueWhileOpen());
	}

	@Test
	public void aChangedTokenOrLoginLetsThePanelAskAtOnce()
	{
		gate.asked();

		gate.reset();

		assertTrue(gate.dueWhileOpen());
		assertTrue(gate.dueOnOpen());
	}

	@Test
	public void theCountdownRoundsUpSoTheButtonNeverShowsZeroWhileItIsStillLocked()
	{
		gate.asked();
		clock.addAndGet(59_900);

		assertEquals(1, gate.secondsUntilRefresh());
	}
}
