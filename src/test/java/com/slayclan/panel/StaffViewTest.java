package com.slayclan.panel;

import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class StaffViewTest
{
	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final String QUIET_LIST = "{'lists':[{'title':'Buy-ins: Bingo','state':'taking-buy-ins'},{'title':'Payouts: BOTW','state':'paying-out'}],"
		+ "'waiting':[{'kind':'tasks','count':0,'posts':[]}],'buyIns':{'holding':[{'event':'Bingo','gp':1000000}],'toPay':[]}}";

	private final StaffView view = viewOf(PanelJson.STAFF);

	@Test
	public void staffAmountsThatTheShortFormWouldCutShortAreShownInFullGp()
	{
		StaffView uneven = viewOf("{'buyIns':{'holding':[{'event':'Bingo','gp':79388500}],'toPay':[{'member':'Muse','event':'Bingo','gp':8380500}]},"
			+ "'clanCash':{'total':79388500,'holders':[{'name':'Woo','gp':1620000}]},"
			+ "'lists':[{'title':'Payouts: Bingo','state':'paying-out','pot':79388500,'total':79388500,"
			+ "'rows':[{'number':1,'text':'Muse','gp':79388500,'paid':false}],'holdings':[{'name':'Woo','gp':79380000}],"
			+ "'after':[{'name':'Woo','gp':8380500}]}]}");
		assertEquals("79,388,500", uneven.getHolding().get(0).getAmount());
		assertEquals("8,380,500", uneven.getToPay().get(0).getAmount());
		assertEquals("79,388,500", uneven.getClanCash().getTotal());
		assertEquals("1.62m", uneven.getClanCash().getHolders().get(0).getAmount());
		StaffView.OpenList list = uneven.getLists().get(0);
		assertEquals("Pot 79,388,500", list.getPotAndSummary());
		assertEquals("79,388,500", list.getRows().get(0).getAmount());
		assertEquals("79.38m", list.getHoldings().get(0).getAmount());
		assertEquals("79,388,500", list.getTotal());
		assertEquals("8,380,500", list.getAfter().get(0).getAmount());
	}

	@Test
	public void aMemberTheBotSendsNoStaffBlockHasNoStaffView()
	{
		assertNull(StaffView.of(null, NOW));
		assertNull(PanelView.of(MeTabs.sources(PanelJson.member()).build()).getStaff());
	}

	@Test
	public void whatTheStaffMemberHoldsIsNamedPerEventWithItsAmount()
	{
		assertEquals(List.of(new StaffView.Line("You hold in Bingo December", "300m", false)), view.getHolding());
	}

	@Test
	public void anUnpaidPayoutRowNamesWhoIsPaidTheEventAndTheAmount()
	{
		assertEquals(List.of(new StaffView.Line("Pay Muse · Bingo November", "50m", false)), view.getToPay());
	}

	@Test
	public void clanCashShowsTheTotalAndTheHoldersLargestFirstWithTheOwnLineMarked()
	{
		assertEquals("395m", view.getClanCash().getTotal());
		assertEquals(List.of(new StaffView.Line("Xalchs (you)", "240m", true), new StaffView.Line("Woo", "120m", false), new StaffView.Line("Tekk", "35m", false)),
			view.getClanCash().getHolders());
	}

	@Test
	public void aBotThatSendsNoClanCashLeavesTheClanCashOut()
	{
		assertNull(viewOf("{}").getClanCash());
	}

	@Test
	public void aListSaysItsStateInPlainWords()
	{
		StaffView states = viewOf("{'lists':[{'state':'taking-buy-ins'},{'state':'waiting-for-approval'},{'state':'paying-out'},{'state':'on-hold'},{}]}");

		assertEquals(List.of("taking buy-ins", "waiting for approval", "paying out", "on hold", ""),
			states.getLists().stream().map(StaffView.OpenList::getState).collect(Collectors.toList()));
	}

	@Test
	public void aListShowsItsPotAndTheBotsSummaryOnOneLine()
	{
		assertEquals(List.of("Pot 1.2b · 6 buy-ins", "Pot 900m · 1 of 2 paid"),
			view.getLists().stream().map(StaffView.OpenList::getPotAndSummary).collect(Collectors.toList()));
		assertEquals("3 of 5 paid", viewOf("{'lists':[{'summary':'3 of 5 paid'}]}").getLists().get(0).getPotAndSummary());
	}

	@Test
	public void aBuyInListCarriesItsNumberedRowsWithoutAmountsAndTheHoldingsWithTheirTotal()
	{
		StaffView.OpenList buyIns = view.getLists().get(0);

		assertEquals(List.of(new StaffView.Row("1", "Muse gave Xalchs 200m", "", false), new StaffView.Row("2", "Feestbeest gave Woo 200m", "", false)), buyIns.getRows());
		assertEquals(List.of(new StaffView.Line("Xalchs", "800m", false), new StaffView.Line("Woo", "400m", false)), buyIns.getHoldings());
		assertEquals("1.2b", buyIns.getTotal());
	}

	@Test
	public void aPayoutListCarriesItsRowsWithAmountsAndPaidMarksWhoPaysWhomAndWhatEachHoldsAfterwards()
	{
		StaffView.OpenList payouts = view.getLists().get(1);

		assertEquals(List.of(new StaffView.Row("1", "Team Orange, Muse", "200m", true), new StaffView.Row("2", "Slay Clan tax 10%", "90m", false)), payouts.getRows());
		assertEquals(List.of("Tekk pays Rowell 200m", "Xalchs keeps 90m"), payouts.getPayLines());
		assertEquals(List.of(new StaffView.Line("Xalchs holds", "90m", false)), payouts.getAfter());
		assertEquals(List.of("Tekk holds less than the payout"), payouts.getWarnings());
	}

	@Test
	public void aListLinkThatDoesNotGoToDiscordIsDropped()
	{
		StaffView linked = viewOf("{'lists':[{'title':'A','link':'https://discord.com/channels/1/2/3'},{'title':'B','link':'https://example.org/x'},{'title':'C'}]}");

		assertEquals("https://discord.com/channels/1/2/3", linked.getLists().get(0).getLink());
		assertNull(linked.getLists().get(1).getLink());
		assertNull(linked.getLists().get(2).getLink());
	}

	@Test
	public void theStaffQueueNamesEachKindWithItsFullCountAndItsPostsWithWhoWhatAndHowLongTheyWaited()
	{
		StaffView.Queue tasks = view.getQueues().get(0);

		assertEquals("Tasks to review", tasks.getLabel());
		assertEquals(4, tasks.getCount());
		assertEquals(2, tasks.getNotListed());
		assertEquals(List.of(new StaffView.Post("Muse · Clan Raid", "3 d", "https://discord.com/channels/1/5/6"),
			new StaffView.Post("Tekk · Barrows gloves", "5 h", "https://discord.com/channels/1/5/7")), tasks.getPosts());
		assertEquals(List.of(new StaffView.Post("NewGuy123", "20 min", "https://discord.com/channels/1/8/9")), view.getQueues().get(1).getPosts());
	}

	@Test
	public void everyKindOfTheStaffQueueHasItsOwnHeading()
	{
		StaffView kinds = viewOf("{'waiting':[{'kind':'tasks','count':1},{'kind':'drops','count':1},{'kind':'pbs','count':1},"
			+ "{'kind':'applications','count':1},{'kind':'rank-ups','count':1},{'kind':'appeals','count':1}]}");

		assertEquals(List.of("Tasks to review", "Drops to review", "PBs to review", "Applications", "Rank-up requests", "appeals"),
			kinds.getQueues().stream().map(StaffView.Queue::getLabel).collect(Collectors.toList()));
	}

	@Test
	public void aKindWithNothingWaitingIsLeftOutOfTheStaffQueue()
	{
		assertEquals(List.of(), viewOf(QUIET_LIST).getQueues());
	}

	@Test
	public void aQueueWithoutACountCountsThePostsItLists()
	{
		StaffView.Queue drops = viewOf("{'waiting':[{'kind':'drops','posts':[{'who':'Woo','what':'Dragon warhammer'}]}]}").getQueues().get(0);

		assertEquals(1, drops.getCount());
		assertEquals(0, drops.getNotListed());
		assertEquals(new StaffView.Post("Woo · Dragon warhammer", "", null), drops.getPosts().get(0));
	}

	@Test
	public void aPostTimeWrittenWithAnOffsetOtherThanUtcStillSaysHowLongItWaited()
	{
		assertEquals("3 d", StaffView.waited("2026-12-08T19:00:00+01:00", Instant.parse("2026-12-11T18:30:00Z")));
	}

	@Test
	public void aPostFromTheLastMinuteHasWaitedNoTimeYet()
	{
		StaffView fresh = viewOf("{'waiting':[{'kind':'drops','posts':[{'who':'Woo','postedAt':'2026-11-28T09:59:30Z'}]}]}");

		assertEquals("now", fresh.getQueues().get(0).getPosts().get(0).getWaited());
	}

	@Test
	public void theDotIsLitByAnUnpaidPayoutRowAPostInTheStaffQueueOrAListWaitingForApproval()
	{
		assertTrue(StaffView.waits(viewOf("{'buyIns':{'toPay':[{'member':'Muse','gp':1}]}}"), WaitingTrades.NONE));
		assertTrue(StaffView.waits(viewOf("{'waiting':[{'kind':'pbs','count':1}]}"), WaitingTrades.NONE));
		assertTrue(StaffView.waits(viewOf("{'lists':[{'state':'waiting-for-approval'}]}"), WaitingTrades.NONE));
	}

	@Test
	public void theDotIsLitForStaffByATradeOfTheirOwnThatIsNotAnswered()
	{
		assertTrue(StaffView.waits(viewOf(QUIET_LIST), new WaitingTrades(List.of(tradeFrom("Muse")), null)));
	}

	@Test
	public void theDotIsOffWhileListsOnlyTakeBuyInsOrPayOutAndNothingElseWaits()
	{
		assertFalse(StaffView.waits(viewOf(QUIET_LIST), WaitingTrades.NONE));
	}

	@Test
	public void aMemberWhoIsNotStaffNeverGetsTheDotEvenWithAnUnansweredTrade()
	{
		assertFalse(StaffView.waits(null, new WaitingTrades(List.of(tradeFrom("Muse")), null)));
	}

	@Test
	public void emptyEntriesInTheStaffBlocksListsAreLeftOut()
	{
		StaffView gaps = viewOf("{'buyIns':{'holding':[null],'toPay':[null]},'clanCash':{'holders':[null]},'lists':[null,{'rows':[null],'warnings':[null],"
			+ "'holdings':[null],'payLines':[null],'after':[null]}],'waiting':[null,{'kind':'tasks','count':1,'posts':[null]}]}");

		assertEquals(1, gaps.getLists().size());
		assertEquals(List.of(), gaps.getLists().get(0).getRows());
		assertEquals(List.of(), gaps.getQueues().get(0).getPosts());
		assertEquals(List.of(), gaps.getClanCash().getHolders());
	}

	private static StaffView viewOf(String staffJson)
	{
		return StaffView.of(PanelJson.withStaff(staffJson).getStaff(), NOW);
	}

	private static UnansweredTrade tradeFrom(String partner)
	{
		return new UnansweredTrade(new BuyInTrade(new CompletedTrade(partner, 100_000_000), false, new Account("Xalchs", 7L)), Instant.EPOCH);
	}
}
