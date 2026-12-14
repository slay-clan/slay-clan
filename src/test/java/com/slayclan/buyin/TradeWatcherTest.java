package com.slayclan.buyin;

import java.util.List;
import java.util.Optional;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import org.junit.Test;

public class TradeWatcherTest
{
	private static final String CONFIRM_TITLE = "Trading with:<br>Muse";

	private final TradeWatcher watcher = new TradeWatcher();

	@Test
	public void anAcceptedTradeNamesThePartnerAndTheGpTheyGave()
	{
		watcher.confirmScreenShown(CONFIRM_TITLE, 100_000_000, 10);

		assertEquals(Optional.of(new CompletedTrade("Muse", 100_000_000)), watcher.tradeAccepted(11));
	}

	@Test
	public void anAcceptedTradeWhereTheMemberGaveGpAwayNamesThePartnerAndTheGpTheyGot()
	{
		watcher.confirmScreenShown(CONFIRM_TITLE, -50_000_000, 10);

		assertEquals(Optional.of(CompletedTrade.givenTo("Muse", 50_000_000)), watcher.tradeAccepted(11));
	}

	@Test
	public void anAcceptedTradeIsReportedOnce()
	{
		watcher.confirmScreenShown(CONFIRM_TITLE, 100_000_000, 10);
		watcher.tradeAccepted(11);

		assertFalse(watcher.tradeAccepted(11).isPresent());
	}

	@Test
	public void anAcceptedLineLongAfterTheConfirmScreenClosedIsNoTrade()
	{
		watcher.confirmScreenShown(CONFIRM_TITLE, 100_000_000, 10);

		assertFalse(watcher.tradeAccepted(30).isPresent());
	}

	@Test
	public void thePartnerIsReadFromATitleOnOneLineToo()
	{
		watcher.confirmScreenShown("Trading With: Woo Alt", 1, 10);

		assertEquals("Woo Alt", watcher.tradeAccepted(10).orElseThrow().getPartner());
	}

	@Test
	public void coinsAndPlatinumTokensCountAsGpAndOtherItemsDoNot()
	{
		List<Item> offer = List.of(new Item(ItemID.COINS, 500_000), new Item(ItemID.PLATINUM, 2_000), new Item(ItemID.ABYSSAL_WHIP, 1));

		assertEquals(2_500_000L, TradeWatcher.gpIn(offer));
	}

	@Test
	public void changeTheMemberGaveBackIsTakenOffTheGpTheyReceived()
	{
		List<Item> theirs = List.of(new Item(ItemID.COINS, 100_000_000));
		List<Item> own = List.of(new Item(ItemID.COINS, 10_000_000));

		assertEquals(90_000_000L, TradeWatcher.netGp(theirs, own));
	}

	@Test
	public void aTradeWhereTheMemberGaveMoreGpThanTheyGotCountsAsGpTheyGaveAway()
	{
		List<Item> theirs = List.of(new Item(ItemID.COINS, 1_000));
		List<Item> own = List.of(new Item(ItemID.PLATINUM, 5));

		assertEquals(-4_000L, TradeWatcher.netGp(theirs, own));
	}

	@Test
	public void aFullStackOfPlatinumTokensCountsBeyondTheLargestStackOfCoins()
	{
		List<Item> offer = List.of(new Item(ItemID.PLATINUM, Integer.MAX_VALUE));

		assertEquals(Integer.MAX_VALUE * 1_000L, TradeWatcher.gpIn(offer));
	}

	@Test
	public void onlyTheAcceptedTradeLineCountsAsACompletedTrade()
	{
		assertEquals(List.of(true, false), List.of(TradeWatcher.isAcceptedLine("Accepted trade."), TradeWatcher.isAcceptedLine("Other player declined trade.")));
	}
}
