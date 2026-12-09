package com.slayclan.panel;

import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.awt.Dimension;
import java.time.Instant;
import java.util.List;
import net.runelite.client.ui.PluginPanel;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class UnansweredTradesWidthTest
{
	private static final String LONG_NOTICE = "The clan bot could not be reached after this trade, so nothing was asked. The trade stays here until you answer.";
	private static final String WIDEST_TWELVE_LETTER_NAME = "WWWWWWWWWWWW";
	private static final int SIDEBAR_WIDTH = PluginPanel.PANEL_WIDTH + PluginPanel.SCROLLBAR_WIDTH;

	private final SlayClanPanel panel = new SlayClanPanel(null, NoPanelActions.none());

	@Test
	public void twoTradesWithTheWidestNamesAndTheBotNoticeNeverMakeThePanelWantMoreRoomThanTheSidebar()
	{
		panel.showUnansweredTrades(new WaitingTrades(List.of(tradeFrom(WIDEST_TWELVE_LETTER_NAME), tradeFrom(WIDEST_TWELVE_LETTER_NAME)), LONG_NOTICE), trade ->
		{
		});

		assertFitsTheSidebar(panel.getLayout().preferredLayoutSize(panel));
		assertFitsTheSidebar(panel.getLayout().minimumLayoutSize(panel));
	}

	@Test
	public void aTradeWithTheWidestNameNeverMakesTheBoxWantMoreRoomThanTheSidebarLeavesIt()
	{
		Dimension box = UnansweredTradesBox.of(new WaitingTrades(List.of(tradeFrom(WIDEST_TWELVE_LETTER_NAME)), null), trade ->
		{
		}).getPreferredSize();

		assertTrue("box wants " + box.width, box.width <= PanelParts.CONTENT_WIDTH);
	}

	private static void assertFitsTheSidebar(Dimension wanted)
	{
		assertTrue("panel wants " + wanted.width + " of " + SIDEBAR_WIDTH, wanted.width <= SIDEBAR_WIDTH);
	}

	private static UnansweredTrade tradeFrom(String partner)
	{
		BuyInTrade trade = new BuyInTrade(new CompletedTrade(partner, 1_000_000), false, new Account("Xalchs", 7L));
		return new UnansweredTrade(trade, Instant.EPOCH);
	}
}
