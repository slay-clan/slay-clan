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
		assertTrue(gate.refreshAllowed());
		assertEquals(0, gate.secondsUntilRefresh());
	}

	@Test
	public void reopeningThePanelWithinAMinuteDoesNotAskTheBotAgain()
	{
		gate.asked();
		gate.answered();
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
	public void theRefreshWaitIsCountedFromTheAnswerNotFromTheQuestion()
	{
		gate.asked();
		clock.addAndGet(15_000);
		assertTrue(gate.refreshAllowed());

		gate.answered();
		assertFalse(gate.refreshAllowed());
		assertEquals(15, gate.secondsUntilRefresh());
	}

	@Test
	public void theRefreshButtonWorksAgainFifteenSecondsAfterTheLastAnswerLongBeforeThePanelAsksByItself()
	{
		gate.asked();
		gate.answered();

		clock.addAndGet(15_000);

		assertTrue(gate.refreshAllowed());
		assertFalse(gate.due());
	}

	@Test
	public void aChangedTokenOrLoginLetsThePanelAskAtOnce()
	{
		gate.asked();
		gate.answered();

		gate.reset();

		assertTrue(gate.due());
		assertTrue(gate.refreshAllowed());
	}

	@Test
	public void theCountdownRoundsUpSoTheButtonNeverShowsZeroWhileItIsStillLocked()
	{
		gate.answered();
		clock.addAndGet(14_900);

		assertEquals(1, gate.secondsUntilRefresh());
	}
}
