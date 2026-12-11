package com.slayclan.panel;

import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class SlayClanPanelStaffTabTest
{
	private static final String QUESTION = "Was this a buy-in?";
	private static final String NOTHING_WAITING = "{'lists':[{'title':'Buy-ins: Bingo','state':'taking-buy-ins'}]}";
	private static final UnansweredTrade TRADE = new UnansweredTrade(
		new BuyInTrade(new CompletedTrade("Muse", 100_000_000), false, new Account("Xalchs", 7L)), Instant.EPOCH);
	private static final WaitingTrades ONE_TRADE = new WaitingTrades(List.of(TRADE), null);

	private final SlayClanPanel panel = new SlayClanPanel(null, NoPanelActions.none());

	@Test
	public void anAnswerWithAStaffBlockAddsAStaffTabAfterEvents()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertEquals(List.of("Me", "Tasks", "Events", "Staff"), tabNames());
	}

	@Test
	public void aMemberWithoutAStaffBlockSeesNoStaffTab()
	{
		showNumbers(PanelJson.member());

		assertEquals(List.of("Me", "Tasks", "Events"), tabNames());
	}

	@Test
	public void theStaffTabGoesAwayWhenALaterAnswerHasNoStaffBlockAndTheMeTabShowsInstead()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));
		Parts.button(panel, "Staff").doClick();

		showNumbers(PanelJson.member());

		assertEquals(List.of("Me", "Tasks", "Events"), tabNames());
		assertTrue(PanelTexts.of(panel).contains("clan points"));
		assertFalse(PanelTexts.of(panel).contains("Waiting for staff"));
	}

	@Test
	public void theStaffTabStaysOpenWhenTheBotAnswersAgain()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));
		Parts.button(panel, "Staff").doClick();

		showNumbers(PanelJson.withStaff(PanelJson.STAFF.replace("Clan Raid", "Fire cape")));

		assertTrue(PanelTexts.of(panel).contains("Waiting for staff"));
		assertEquals(4, tabNames().size());
	}

	@Test
	public void aMemberWithoutTheStaffTabAnswersAWaitingTradeAboveTheTabsWhicheverTabIsOpen()
	{
		showNumbers(PanelJson.member());

		panel.showUnansweredTrades(ONE_TRADE, trade -> { });

		assertEquals(1, questionsShown());
		Parts.button(panel, "Tasks").doClick();
		assertEquals(1, questionsShown());
	}

	@Test
	public void forStaffAWaitingTradeLeavesTheTopOfThePanelAndIsAnsweredInTheStaffTab()
	{
		List<UnansweredTrade> answered = new ArrayList<>();
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		panel.showUnansweredTrades(ONE_TRADE, answered::add);

		assertEquals(0, questionsShown());
		Parts.button(panel, "Staff").doClick();
		assertEquals(1, questionsShown());
		List<String> texts = PanelTexts.of(panel);
		assertTrue(texts.indexOf("Your buy-ins") < texts.indexOf(QUESTION));
		assertTrue(texts.indexOf(QUESTION) < texts.indexOf("You hold in Bingo December"));
		Parts.button(panel, "Answer").doClick();
		assertEquals(List.of(TRADE), answered);
	}

	@Test
	public void aTradeThatWaitedAboveTheTabsMovesIntoTheStaffTabOnceTheBotSaysTheMemberIsStaff()
	{
		panel.showUnansweredTrades(ONE_TRADE, trade -> { });
		assertEquals(1, questionsShown());

		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertEquals(0, questionsShown());
	}

	@Test
	public void aStaffMembersWaitingTradeShowsAboveTheTabsAgainWhileTheNumbersCannotBeShown()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));
		panel.showUnansweredTrades(ONE_TRADE, trade -> { });

		panel.hideNumbers();

		assertEquals(1, questionsShown());
	}

	@Test
	public void theStaffTabCarriesTheYellowDotWhileSomethingWaitsForStaff()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertTrue(staffTabButton().isDotLit());
		assertEquals(PanelColors.WAIT_YELLOW, staffTabButton().getDotColor());
	}

	@Test
	public void theStaffTabHasNoDotWhileNothingWaits()
	{
		showNumbers(PanelJson.withStaff(NOTHING_WAITING));

		assertFalse(staffTabButton().isDotLit());
	}

	@Test
	public void anUnansweredTradeOfTheirOwnLightsTheDotOnTheStaffTabUntilItIsAnswered()
	{
		showNumbers(PanelJson.withStaff(NOTHING_WAITING));

		panel.showUnansweredTrades(ONE_TRADE, trade -> { });
		assertTrue(staffTabButton().isDotLit());

		panel.showUnansweredTrades(WaitingTrades.NONE, trade -> { });
		assertFalse(staffTabButton().isDotLit());
	}

	@Test
	public void theDotOnTheStaffTabGoesOutWhenALaterAnswerHasNothingWaiting()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		showNumbers(PanelJson.withStaff(NOTHING_WAITING));

		assertFalse(staffTabButton().isDotLit());
	}

	@Test
	public void theOtherTabsNeverCarryADot()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertEquals(List.of(false, false, false, true), Parts.of(panel, PanelParts.DotButton.class).stream().map(PanelParts.DotButton::isDotLit).collect(Collectors.toList()));
	}

	@Test
	public void theStaffTabIsStillSelectedAfterTheNumbersWereHiddenForAMoment()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));
		Parts.button(panel, "Staff").doClick();

		panel.hideNumbers();
		panel.hideNumbers();
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertTrue(PanelTexts.of(panel).contains("Waiting for staff"));
	}

	@Test
	public void afterTheNumbersWereHiddenAnAnswerWithoutAStaffBlockShowsTheMeTabAndALaterStaffAnswerKeepsIt()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));
		Parts.button(panel, "Staff").doClick();
		panel.hideNumbers();

		showNumbers(PanelJson.member());
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertTrue(PanelTexts.of(panel).contains("clan points"));
		assertFalse(PanelTexts.of(panel).contains("Waiting for staff"));
	}

	@Test
	public void whileItsDotIsLitTheStaffTabSaysSomethingWaitsOnHoverAndToScreenReaders()
	{
		showNumbers(PanelJson.withStaff(PanelJson.STAFF));

		assertEquals("Something waits for staff", staffTabButton().getToolTipText());
		assertEquals("Something waits for staff", staffTabButton().getAccessibleContext().getAccessibleDescription());
	}

	@Test
	public void withItsDotOutTheStaffTabSaysNothingExtra()
	{
		showNumbers(PanelJson.withStaff(NOTHING_WAITING));

		assertNull(staffTabButton().getToolTipText());
		assertNull(staffTabButton().getAccessibleContext().getAccessibleDescription());
	}

	private void showNumbers(MemberPanel member)
	{
		panel.showNumbers(PanelView.of(MeTabs.sources(member).build()), mock(RankIcons.class));
	}

	private List<String> tabNames()
	{
		return Parts.of(panel, PanelParts.DotButton.class).stream().map(PanelParts.DotButton::getText).collect(Collectors.toList());
	}

	private PanelParts.DotButton staffTabButton()
	{
		return (PanelParts.DotButton) Parts.button(panel, "Staff");
	}

	private long questionsShown()
	{
		return Parts.of(panel, JLabel.class).stream().filter(label -> QUESTION.equals(label.getText())).count();
	}
}
