package com.slayclan.buyin;

import java.util.List;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BuyInCheckTest
{
	private static final BuyInSettings CAPTAINS_FROM_ONE_MILLION = new BuyInSettings(List.of("Captain", "General"), 1_000_000);
	private static final long ENOUGH = 1_000_000;

	@Test
	public void aCaptainReceivingEnoughFromAClanMemberIsAsked()
	{
		assertTrue(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("captain", "Recruit"), ENOUGH));
	}

	@Test
	public void aPlayerWhoseRankLogsNoBuyInsIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Recruit", "Recruit"), ENOUGH));
	}

	@Test
	public void aTradeWithSomeoneOutsideTheClanIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", null), ENOUGH));
	}

	@Test
	public void aTradeBelowTheMinimumIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", "Recruit"), ENOUGH - 1));
	}

	@Test
	public void nobodyIsAskedWhileTheClanHasBuyInsSwitchedOff()
	{
		assertFalse(BuyInCheck.asks(BuyInSettings.OFF, new TradeRanks("Captain", "Recruit"), ENOUGH));
	}

	@Test
	public void aPartnerWithABuyInRankMayBePassingOnBuyIns()
	{
		assertTrue(BuyInCheck.partnerHoldsBuyIns(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", "General")));
	}

	@Test
	public void aTradeGivingNoGpIsNeverAskedEvenWithoutAMinimum()
	{
		assertFalse(BuyInCheck.asks(new BuyInSettings(List.of("Captain"), 0), new TradeRanks("Captain", "Recruit"), 0));
	}
}
