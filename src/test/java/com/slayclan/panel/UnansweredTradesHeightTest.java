package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.time.Instant;
import java.util.List;
import javax.swing.JButton;
import static org.junit.Assert.assertEquals;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class UnansweredTradesHeightTest
{
	private static final String LONG_NOTICE = "The clan bot could not be reached after this trade, so nothing was asked. The trade stays here until you answer.";

	private final SlayClanPanel panel = new SlayClanPanel(null, NoPanelActions.none());

	@Test
	public void aWaitingTradeAsksTheWindowForNoMoreHeightThanTheBoxItselfWhateverTheTabHolds()
	{
		SlayClanPanel withOneTask = new SlayClanPanel(null, NoPanelActions.none());
		showTasks(withOneTask, 1);
		WaitingTrades waiting = new WaitingTrades(List.of(tradeFrom("Muse"), tradeFrom("Muse")), LONG_NOTICE);
		withOneTask.showUnansweredTrades(waiting, trade ->
		{
		});
		showTasks(panel, 25);

		panel.showUnansweredTrades(waiting, trade ->
		{
		});

		assertEquals(withOneTask.getPreferredSize().height, panel.getPreferredSize().height);
		assertEquals(withOneTask.getMinimumSize().height, panel.getMinimumSize().height);
	}

	@Test
	public void theSidebarKeepsTheSameMinimumAndPreferredHeightWhenATradeAppearsOrDisappears()
	{
		showTasks(panel, 3);
		Dimension minimumBefore = panel.getMinimumSize();
		Dimension preferredBefore = panel.getPreferredSize();

		panel.showUnansweredTrades(new WaitingTrades(List.of(tradeFrom("Muse")), LONG_NOTICE), trade ->
		{
		});

		assertEquals(minimumBefore, panel.getMinimumSize());
		assertEquals(preferredBefore, panel.getPreferredSize());
	}

	@Test
	public void theSidebarDoesNotAskTheWindowForTheHeightOfTheWholeTaskList()
	{
		SlayClanPanel oneTask = new SlayClanPanel(null, NoPanelActions.none());
		showTasks(oneTask, 1);

		showTasks(panel, 25);

		assertEquals(oneTask.getPreferredSize().height, panel.getPreferredSize().height);
	}

	private static void showTasks(SlayClanPanel panel, int count)
	{
		StringBuilder tasks = new StringBuilder();
		for (int index = 0; index < count; index++)
		{
			tasks.append(index > 0 ? "," : "").append("{\"id\":\"t").append(index).append("\",\"name\":\"Task ").append(index)
				.append("\",\"description\":\"A description long enough to wrap onto a second and a third line in the narrow panel\","
					+ "\"trigger\":\"KILL:Zulrah\",\"points\":100,\"once\":true}");
		}
		panel.showNumbers(PanelView.of(PanelSources.builder().member(PanelJson.panel(PanelJson.MEMBER))
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{\"Social\":[" + tasks + "]}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
		openTheTasksTab(panel);
	}

	private static void openTheTasksTab(Container container)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof JButton && "Tasks".equals(((JButton) child).getText()))
			{
				((JButton) child).doClick();
			}
			else if (child instanceof Container)
			{
				openTheTasksTab((Container) child);
			}
		}
	}

	private static UnansweredTrade tradeFrom(String partner)
	{
		BuyInTrade trade = new BuyInTrade(new CompletedTrade(partner, 1_000_000), false, new Account("Xalchs", 7L));
		return new UnansweredTrade(trade, Instant.EPOCH);
	}
}
