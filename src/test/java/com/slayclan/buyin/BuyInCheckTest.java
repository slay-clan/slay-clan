package com.slayclan.buyin;

import java.util.List;
import java.util.function.Predicate;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BuyInCheckTest
{
	private static final BuyInSettings CAPTAINS_FROM_ONE_MILLION = new BuyInSettings(List.of("Captain", "General"), 1_000_000);
	private static final long ENOUGH = 1_000_000;
	private static final Predicate<String> NOBODY_IS_OWN = name -> false;

	@Test
	public void aCaptainReceivingEnoughFromAClanMemberIsAsked()
	{
		assertTrue(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("captain", "Recruit"), received(ENOUGH)));
	}

	@Test
	public void aPlayerWhoseRankLogsNoBuyInsIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Recruit", "Recruit"), received(ENOUGH)));
	}

	@Test
	public void aTradeWithSomeoneOutsideTheClanIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", null), received(ENOUGH)));
	}

	@Test
	public void aTradeBelowTheMinimumIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", "Recruit"), received(ENOUGH - 1)));
	}

	@Test
	public void nobodyIsAskedWhileTheClanHasBuyInsSwitchedOff()
	{
		assertFalse(BuyInCheck.asks(BuyInSettings.OFF, new TradeRanks("Captain", "Recruit"), received(ENOUGH)));
	}

	@Test
	public void aPartnerWithABuyInRankMayBePassingOnBuyIns()
	{
		assertTrue(BuyInCheck.partnerHoldsBuyIns(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", "General")));
	}

	@Test
	public void aTradeGivingNoGpIsNeverAskedEvenWithoutAMinimum()
	{
		assertFalse(BuyInCheck.asks(new BuyInSettings(List.of("Captain"), 0), new TradeRanks("Captain", "Recruit"), received(0)));
	}

	@Test
	public void aCaptainGivingGpBelowTheBuyInMinimumToAClanMemberIsStillAsked()
	{
		assertTrue(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", "Recruit"), CompletedTrade.givenTo("Muse", 1)));
	}

	@Test
	public void aPlayerWhoseRankLogsNoBuyInsIsNeverAskedAboutGpTheyGaveAway()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Recruit", "Recruit"), CompletedTrade.givenTo("Muse", ENOUGH)));
	}

	@Test
	public void gpGivenToSomeoneOutsideTheClanIsNeverAsked()
	{
		assertFalse(BuyInCheck.asks(CAPTAINS_FROM_ONE_MILLION, new TradeRanks("Captain", null), CompletedTrade.givenTo("Stranger", ENOUGH)));
	}

	@Test
	public void gpGivenAwayByAMemberWhoHoldsClanCashMayBeClanCash()
	{
		assertTrue(BuyInCheck.asksAboutClanCash(CompletedTrade.givenTo("Muse", 1), 240_000_000, NOBODY_IS_OWN));
	}

	@Test
	public void gpGivenAwayByAMemberWithoutClanCashGpReceivedAndATradeWithoutGpAreNeverClanCash()
	{
		assertFalse(BuyInCheck.asksAboutClanCash(CompletedTrade.givenTo("Muse", 50_000_000), 0, NOBODY_IS_OWN));
		assertFalse(BuyInCheck.asksAboutClanCash(new CompletedTrade("Muse", 50_000_000), 240_000_000, NOBODY_IS_OWN));
		assertFalse(BuyInCheck.asksAboutClanCash(CompletedTrade.givenTo("Muse", 0), 240_000_000, NOBODY_IS_OWN));
	}

	private static CompletedTrade received(long gp)
	{
		return new CompletedTrade("Muse", gp);
	}

	@Test
	public void gpGivenToOneOfTheMembersOwnAccountsIsNeverClanCash()
	{
		assertFalse(BuyInCheck.asksAboutClanCash(CompletedTrade.givenTo("Muse", 1), 240_000_000, name -> name.equals("Muse")));
	}
}
