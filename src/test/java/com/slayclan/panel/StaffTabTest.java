package com.slayclan.panel;

import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.awt.Component;
import java.awt.Container;
import java.awt.font.TextAttribute;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.border.CompoundBorder;
import javax.swing.border.MatteBorder;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class StaffTabTest
{
	private static final String BUY_INS = "Bingo December";
	private static final String PAYOUTS = "Bingo November";

	private final List<String> opened = new ArrayList<>();
	private final Set<String> openRows = new HashSet<>();
	private final StaffTab tab = tabShowing(PanelJson.STAFF);

	@Test
	public void theTabShowsTheYourTradesBoxThenTheClanCashThenTheListsThenTheStaffQueue()
	{
		List<String> texts = PanelTexts.of(tab);

		assertEquals(List.of("Your trades", "Clan cash", "Buy-in and payout lists", "Waiting for staff"),
			texts.stream().filter(List.of("Your trades", "Clan cash", "Buy-in and payout lists", "Waiting for staff")::contains).collect(Collectors.toList()));
	}

	@Test
	public void theYourTradesBoxSaysWhatYouHoldPerEventAndWhomYouStillPay()
	{
		List<String> texts = PanelTexts.of(tab);

		assertEquals(texts.indexOf("You hold in Bingo December") + 1, texts.indexOf("300m"));
		assertEquals(texts.indexOf("Pay Muse · Bingo November") + 1, texts.indexOf("50m"));
	}

	@Test
	public void aPayoutStillToMakeIsDrawnInTheWaitingYellow()
	{
		assertEquals(PanelColors.WAIT_YELLOW, Parts.label(tab, "Pay Muse · Bingo November").getForeground());
	}

	@Test
	public void clanCashShowsTheTotalAndEveryHolderWithTheOwnLineInGold()
	{
		List<String> texts = PanelTexts.of(tab);

		assertEquals(List.of("Clan cash", "395m", "Xalchs (you)", "240m", "Woo", "120m", "Tekk", "35m"),
			texts.subList(texts.indexOf("Clan cash"), texts.indexOf("Clan cash") + 8));
		assertEquals(PanelColors.RANK_GOLD, Parts.label(tab, "Xalchs (you)").getForeground());
		assertEquals(PanelColors.TEXT, Parts.label(tab, "Woo").getForeground());
	}

	@Test
	public void aListIsFoldedInAtFirstShowingItsTitleStateInWordsPotSummaryAndWarnings()
	{
		List<String> texts = PanelTexts.of(tab);

		assertTrue(texts.containsAll(List.of("2 open", BUY_INS, "taking buy-ins", "Pot 1.2b · 6 buy-ins", PAYOUTS, "paying out", "Pot 900m · 1 of 2 paid")));
		assertFalse(texts.contains("Team Orange, Muse"));
		assertFalse(texts.contains(StaffTab.OPEN_IN_DISCORD));
	}

	@Test
	public void theBotsWarningOnAListIsDrawnInRed()
	{
		assertEquals(PanelColors.NEEDS_RED, Parts.of(tab, JTextArea.class).stream()
			.filter(area -> "Tekk holds less than the payout".equals(area.getText())).findFirst().orElseThrow().getForeground());
	}

	@Test
	public void clickingABuyInListFoldsOutEveryRowTheHoldingsAndTheirTotal()
	{
		Parts.button(tab, BUY_INS).doClick();
		List<String> texts = PanelTexts.of(tab);

		assertEquals(List.of("1", "Muse", "200m", "2", "Feestbeest", "200m", "Holding", "Xalchs", "800m", "Woo", "400m", "Total", "1.2b"),
			texts.subList(texts.indexOf("1"), texts.indexOf("1.2b") + 1));
	}

	@Test
	public void clickingAPayoutListFoldsOutItsRowsWhoPaysWhomAndWhatEachHoldsAfterThePayouts()
	{
		Parts.button(tab, PAYOUTS).doClick();
		List<String> texts = PanelTexts.of(tab);

		assertEquals(List.of("", "Team Orange, Muse", "200m", "2", "Slay Clan tax 10%", "90m", "Who pays whom", "Tekk pays Rowell 200m", "Xalchs keeps 90m",
			"After the payouts", "Xalchs holds", "90m"),
			texts.subList(texts.indexOf("Team Orange, Muse") - 1, texts.lastIndexOf("90m") + 1));
	}

	@Test
	public void aPaidRowIsStruckThroughWithACheckInPlaceOfItsNumberAndAnUnpaidRowIsNot()
	{
		Parts.button(tab, PAYOUTS).doClick();
		List<JLabel> labels = Parts.of(tab, JLabel.class);
		JLabel paid = Parts.label(tab, "Team Orange, Muse");
		JLabel unpaid = Parts.label(tab, "Slay Clan tax 10%");

		assertEquals(TextAttribute.STRIKETHROUGH_ON, paid.getFont().getAttributes().get(TextAttribute.STRIKETHROUGH));
		assertNotNull(labels.get(labels.indexOf(paid) - 1).getIcon());
		assertNull(unpaid.getFont().getAttributes().get(TextAttribute.STRIKETHROUGH));
		assertNull(labels.get(labels.indexOf(unpaid) - 1).getIcon());
	}

	@Test
	public void aFoldedOutListLinksToItsPostInDiscord()
	{
		Parts.button(tab, PAYOUTS).doClick();

		Parts.button(tab, StaffTab.OPEN_IN_DISCORD).doClick();

		assertEquals(List.of("https://discord.com/channels/1/2/4"), opened);
	}

	@Test
	public void clickingAFoldedOutListAgainFoldsItIn()
	{
		Parts.button(tab, PAYOUTS).doClick();

		Parts.button(tab, PAYOUTS).doClick();

		assertFalse(PanelTexts.of(tab).contains("Team Orange, Muse"));
	}

	@Test
	public void aFoldedOutListStaysOpenWhenTheBotAnswersAgain()
	{
		Parts.button(tab, PAYOUTS).doClick();

		tab.show(staffView(PanelJson.STAFF.replace("1 of 2 paid", "2 of 2 paid")));

		assertTrue(PanelTexts.of(tab).contains("Team Orange, Muse"));
	}

	@Test
	public void aFoldedOutListIsStillOpenAfterTheSidePanelWasSwitchedOffAndOnAgain()
	{
		Parts.button(tab, PAYOUTS).doClick();

		StaffTab afterSwitchingOffAndOn = tabShowing(PanelJson.STAFF);

		assertTrue(PanelTexts.of(afterSwitchingOffAndOn).contains("Team Orange, Muse"));
	}

	@Test
	public void theStaffQueueShowsACountPerKindAndTheirSum()
	{
		List<String> texts = PanelTexts.of(tab);

		assertEquals(List.of("Waiting for staff", "5", "Tasks to review", "4", "Applications", "1"), texts.subList(texts.indexOf("Waiting for staff"), texts.size()));
	}

	@Test
	public void clickingAKindOfTheStaffQueueFoldsOutItsPostsWithWhoWhatAndHowLongTheyHaveWaited()
	{
		Parts.button(tab, "Tasks to review").doClick();
		List<String> texts = PanelTexts.of(tab);

		assertEquals(List.of("Muse · Clan Raid", "3 d", "Tekk · Barrows gloves", "5 h", "2 more in Discord"),
			texts.subList(texts.indexOf("Muse · Clan Raid"), texts.indexOf("2 more in Discord") + 1));
	}

	@Test
	public void clickingAWaitingPostOpensItsMessageInDiscord()
	{
		Parts.button(tab, "Tasks to review").doClick();

		Parts.button(tab, "Tekk · Barrows gloves").doClick();

		assertEquals(List.of("https://discord.com/channels/1/5/7"), opened);
	}

	@Test
	public void aWaitingPostWithoutADiscordLinkIsShownButOpensNothing()
	{
		StaffTab unlinked = tabShowing("{'waiting':[{'kind':'drops','count':1,'posts':[{'who':'Woo','what':'Dragon warhammer','link':'https://example.org/x'}]}]}");

		Parts.button(unlinked, "Drops to review").doClick();

		assertEquals("Woo · Dragon warhammer", Parts.label(unlinked, "Woo · Dragon warhammer").getToolTipText());
	}

	@Test
	public void withNothingInTheStaffQueueTheTabSaysNothingWaitsForStaff()
	{
		List<String> texts = PanelTexts.of(tabShowing("{}"));

		assertEquals(List.of("Waiting for staff", StaffTab.NOTHING_WAITS), texts);
	}

	@Test
	public void everyTextThatMayBeCutShortShowsInFullWhenHoveredAlsoInTheFoldedOutRows()
	{
		Parts.button(tab, BUY_INS).doClick();
		Parts.button(tab, PAYOUTS).doClick();
		Parts.button(tab, "Tasks to review").doClick();

		List<String> cuttable = List.of("You hold in Bingo December", "Pay Muse · Bingo November", "Xalchs (you)", "Pot 900m · 1 of 2 paid",
			"Team Orange, Muse", "Tekk pays Rowell 200m", "Xalchs holds");
		cuttable.forEach(text -> assertEquals(text, Parts.label(tab, text).getToolTipText()));
		assertEquals("Muse gave Xalchs 200m", Parts.label(tab, "Muse").getToolTipText());
		assertEquals(PAYOUTS, Parts.button(tab, PAYOUTS).getToolTipText());
		assertEquals("Tasks to review", Parts.button(tab, "Tasks to review").getToolTipText());
		assertEquals("Muse · Clan Raid, opens the post in Discord", Parts.button(tab, "Muse · Clan Raid").getToolTipText());
	}

	@Test
	public void aListTitleWrittenAsHtmlIsShownAsPlainText()
	{
		StaffTab html = tabShowing("{'lists':[{'title':'<html><u>Payouts','summary':'<html><b>3 paid'}]}");

		assertEquals(Boolean.TRUE, Parts.button(html, "<html><u>Payouts").getClientProperty("html.disable"));
		assertEquals(Boolean.TRUE, Parts.label(html, "<html><b>3 paid").getClientProperty("html.disable"));
	}

	@Test
	public void aWaitingPostLinkCanBeReachedWithTheKeyboard()
	{
		Parts.button(tab, "Tasks to review").doClick();

		assertTrue(Parts.button(tab, "Muse · Clan Raid").isFocusable());
	}

	@Test
	public void theFoldArrowSaysWhatItFoldsOnHoverAndToScreenReadersAndTakesNoTabStopBesideTheTitle()
	{
		AbstractButton arrow = foldArrowOf(PAYOUTS);

		assertEquals("Fold out " + PAYOUTS, arrow.getToolTipText());
		assertEquals("Fold out " + PAYOUTS, arrow.getAccessibleContext().getAccessibleName());
		assertFalse(arrow.isFocusable());
		assertTrue(Parts.button(tab, PAYOUTS).isFocusable());
	}

	@Test
	public void afterFoldingAListOutItsArrowOffersToFoldItIn()
	{
		Parts.button(tab, PAYOUTS).doClick();

		assertEquals("Fold in " + PAYOUTS, foldArrowOf(PAYOUTS).getToolTipText());
	}

	@Test
	public void foldingAListOutWithTheKeyboardKeepsItsTitleInPlaceSoTheFocusStaysOnIt()
	{
		AbstractButton title = Parts.button(tab, PAYOUTS);

		title.doClick();

		assertSame(title, Parts.button(tab, PAYOUTS));
		assertTrue(PanelTexts.of(tab).contains("Team Orange, Muse"));
	}

	@Test
	public void anAnswerFromTheBotEqualToTheOneShownLeavesTheTabUntouchedSoFocusAndHoverStay()
	{
		AbstractButton title = Parts.button(tab, PAYOUTS);

		tab.show(staffView(PanelJson.STAFF));
		tab.showTrades(WaitingTrades.NONE, trade -> { });

		assertSame(title, Parts.button(tab, PAYOUTS));
	}

	@Test
	public void twoListsWithTheSameTitleAndNoDiscordLinkFoldOutOneAtATime()
	{
		StaffTab twins = tabShowing("{'lists':[{'kind':'payouts','title':'Payouts','rows':[{'number':1,'text':'First row'}]},"
			+ "{'kind':'payouts','title':'Payouts','rows':[{'number':1,'text':'Second row'}]}]}");

		Parts.button(twins, "Payouts").doClick();

		assertTrue(PanelTexts.of(twins).contains("First row"));
		assertFalse(PanelTexts.of(twins).contains("Second row"));
	}

	@Test
	public void aListThatLeftTheTabComesBackFoldedIn()
	{
		Parts.button(tab, PAYOUTS).doClick();

		tab.show(staffView("{}"));
		tab.show(staffView(PanelJson.STAFF));

		assertFalse(PanelTexts.of(tab).contains("Team Orange, Muse"));
		assertTrue(openRows.isEmpty());
	}

	@Test
	public void theListsAreGroupedUnderBuyInsAndPayoutsHeadingsAndOnlyTheHeadingsThatHaveLists()
	{
		List<String> texts = PanelTexts.of(tab);

		assertTrue(texts.indexOf("Buy-ins") < texts.indexOf(BUY_INS));
		assertTrue(texts.indexOf(BUY_INS) < texts.indexOf("Payouts"));
		assertTrue(texts.indexOf("Payouts") < texts.indexOf(PAYOUTS));
		List<String> onlyBuyIns = PanelTexts.of(tabShowing("{'lists':[{'kind':'buy-ins','title':'Bingo'}]}"));
		assertTrue(onlyBuyIns.contains("Buy-ins"));
		assertFalse(onlyBuyIns.contains("Payouts"));
	}

	@Test
	public void aListShowsItsStateChipOnTheSameRowAsItsTitle()
	{
		AbstractButton title = Parts.button(tab, PAYOUTS);
		JLabel chip = Parts.label(tab, "paying out");

		assertTrue(SwingUtilities.isDescendingFrom(chip, title.getParent()));
	}

	@Test
	public void aListTitleTheBotSendsWithItsKindPrefixIsShownWithoutIt()
	{
		StaffTab older = tabShowing("{'lists':[{'kind':'buy-ins','title':'Buy-ins: BOTW - Obor','state':'taking-buy-ins'}]}");

		assertEquals("BOTW - Obor", Parts.button(older, "BOTW - Obor").getToolTipText());
	}

	@Test
	public void aBuyInRowShowsThePayerAtTheLeftAndTheAmountAtTheRightWithTheDetailsOnHover()
	{
		Parts.button(tab, BUY_INS).doClick();

		assertEquals("Muse gave Xalchs 200m", Parts.label(tab, "Muse").getToolTipText());
		assertEquals(Parts.label(tab, "Muse").getParent(), Parts.of(tab, JLabel.class).stream()
			.filter(label -> "200m".equals(label.getText())).findFirst().orElseThrow().getParent());
	}

	@Test
	public void theTotalOfAListSitsUnderAThinLineInBold()
	{
		Parts.button(tab, BUY_INS).doClick();
		JLabel total = Parts.label(tab, "Total");

		MatteBorder line = (MatteBorder) ((CompoundBorder) ((JComponent) total.getParent()).getBorder()).getOutsideBorder();
		assertEquals(PanelColors.LINE, line.getMatteColor());
		assertEquals(1, line.getBorderInsets().top);
		assertEquals(0, line.getBorderInsets().bottom);
		assertTrue(total.getFont().isBold());
	}

	@Test
	public void theRowsOfAFoldedOutListSitInABoxWithThePanelBackground()
	{
		Parts.button(tab, BUY_INS).doClick();
		Parts.button(tab, "Tasks to review").doClick();

		for (String row : List.of("Muse", "Muse · Clan Raid"))
		{
			Container inset = insetAround(Parts.of(tab, JComponent.class).stream()
				.filter(part -> part instanceof JLabel ? row.equals(((JLabel) part).getText()) : part instanceof AbstractButton && row.equals(((AbstractButton) part).getText()))
				.findFirst().orElseThrow());
			assertEquals(PanelColors.PANEL, inset.getBackground());
		}
	}

	@Test
	public void everyBoxTitleOfTheStaffTabIsWhiteAndBold()
	{
		for (String title : List.of("Your trades", "Clan cash", "Buy-in and payout lists", "Waiting for staff"))
		{
			JLabel label = Parts.label(tab, title);
			assertEquals(PanelColors.TEXT, label.getForeground());
			assertTrue(label.getFont().isBold());
		}
	}

	@Test
	public void openingTheBuyInListOfAnEventLeavesItsPayoutListFolded()
	{
		StaffTab twins = tabShowing("{'lists':[{'kind':'buy-ins','title':'Buy-ins: BOTW','rows':[{'number':1,'text':'Muse gave Xalchs 200m'}]},"
			+ "{'kind':'payouts','title':'Payouts: BOTW','rows':[{'number':1,'text':'Winner row','gp':1}]}]}");

		Parts.of(twins, AbstractButton.class).stream().filter(button -> "BOTW".equals(button.getText())).findFirst().orElseThrow().doClick();

		assertTrue(PanelTexts.of(twins).contains("Muse"));
		assertFalse(PanelTexts.of(twins).contains("Winner row"));
	}

	@Test
	public void aListOfAnUnknownKindComesFirstWithoutAHeadingSoItIsNotReadAsAPayout()
	{
		StaffTab mixed = tabShowing("{'lists':[{'kind':'payouts','title':'Pay'},{'kind':'buy-ins','title':'Buy'},{'title':'Odd'}]}");
		List<String> texts = PanelTexts.of(mixed);

		assertTrue(texts.indexOf("Odd") < texts.indexOf("Buy-ins"));
		assertTrue(texts.indexOf("Buy-ins") < texts.indexOf("Buy"));
		assertTrue(texts.indexOf("Buy") < texts.indexOf("Payouts"));
		assertTrue(texts.indexOf("Payouts") < texts.indexOf("Pay"));
	}

	private static Container insetAround(Component part)
	{
		Container parent = part.getParent();
		while (parent != null && !(parent.isOpaque() && PanelColors.INSET_FILL.equals(parent.getBackground())))
		{
			parent = parent.getParent();
		}
		return parent == null ? new JPanel() : parent;
	}

	private AbstractButton foldArrowOf(String title)
	{
		return Parts.of(tab, AbstractButton.class).stream()
			.filter(button -> button.getToolTipText() != null && button.getToolTipText().endsWith(" " + title))
			.filter(button -> button.getToolTipText().startsWith("Fold "))
			.findFirst().orElseThrow();
	}

	@Test
	public void theYourTradesHeadingCarriesTheWaitingDotWhileAPayLineIsToMake()
	{
		List<PanelParts.Dot> dots = dotsBeside(Parts.label(tab, "Your trades"));

		assertEquals(1, dots.size());
		assertEquals("Waits for you", dots.get(0).getAccessibleContext().getAccessibleDescription());
	}

	@Test
	public void theYourTradesHeadingHasNoDotWhenOnlyHoldingsAreShown()
	{
		StaffTab holdingOnly = tabShowing("{'buyIns':{'holding':[{'event':'Bingo','gp':1}]}}");

		assertTrue(dotsBeside(Parts.label(holdingOnly, "Your trades")).isEmpty());
	}

	@Test
	public void aListWaitingForApprovalCarriesTheDotAndOtherListsDoNot()
	{
		StaffTab lists = tabShowing("{'lists':[{'title':'Waiting list','state':'waiting-for-approval'},{'title':'Paying list','state':'paying-out'}]}");

		assertEquals(1, dotsBeside(Parts.button(lists, "Waiting list")).size());
		assertTrue(dotsBeside(Parts.button(lists, "Paying list")).isEmpty());
	}

	@Test
	public void everyGroupUnderWaitingForStaffCarriesTheDot()
	{
		List<PanelParts.Dot> tasks = dotsBeside(Parts.button(tab, "Tasks to review"));

		assertEquals(1, tasks.size());
		assertEquals("Waits for you", tasks.get(0).getAccessibleContext().getAccessibleDescription());
		assertEquals(1, dotsBeside(Parts.button(tab, "Applications")).size());
	}

	@Test
	public void theListsBoxTitleCarriesTheDotOnlyWhileAListWaitsForApproval()
	{
		StaffTab waiting = tabShowing("{'lists':[{'title':'Waiting list','state':'waiting-for-approval'}]}");
		StaffTab paying = tabShowing("{'lists':[{'title':'Paying list','state':'paying-out'}]}");

		assertEquals(1, dotsBeside(Parts.label(waiting, "Buy-in and payout lists")).size());
		assertTrue(dotsBeside(Parts.label(paying, "Buy-in and payout lists")).isEmpty());
	}

	@Test
	public void theWaitingForStaffBoxTitleCarriesTheDotOnlyWhileAGroupHasPosts()
	{
		List<PanelParts.Dot> dots = dotsBeside(Parts.label(tab, "Waiting for staff"));

		assertEquals(1, dots.size());
		assertEquals("Waits for you", dots.get(0).getAccessibleContext().getAccessibleDescription());
		assertTrue(dotsBeside(Parts.label(tabShowing("{}"), "Waiting for staff")).isEmpty());
	}

	@Test
	public void noDotShowsWhenNothingWaits()
	{
		StaffTab quiet = tabShowing("{'lists':[{'title':'Paying list','state':'paying-out'}]}");

		assertTrue(Parts.of(quiet, PanelParts.Dot.class).isEmpty());
	}

	@Test
	public void theDotsOfAListAndAGroupGoOutWhenTheBotNoLongerSaysTheyWait()
	{
		StaffTab shown = tabShowing("{'lists':[{'title':'Waiting list','state':'waiting-for-approval'}],'waiting':[{'kind':'tasks','count':2}]}");
		assertEquals(4, Parts.of(shown, PanelParts.Dot.class).size());

		shown.show(staffView("{'lists':[{'title':'Waiting list','state':'paying-out'}],'waiting':[{'kind':'tasks','count':0}]}"));

		assertTrue(Parts.of(shown, PanelParts.Dot.class).isEmpty());
	}

	@Test
	public void theYourTradesDotGoesOutWhenTheTradeIsAnsweredAndNoPayLineIsLeft()
	{
		StaffTab shown = tabShowing("{'buyIns':{'toPay':[{'member':'Muse','gp':1}]}}");
		shown.showTrades(new WaitingTrades(List.of(tradeFrom("Muse")), null), trade -> { });
		assertEquals(1, dotsBeside(Parts.label(shown, "Your trades")).size());

		shown.show(staffView("{'buyIns':{'holding':[{'event':'Bingo','gp':1}]}}"));
		assertEquals(1, dotsBeside(Parts.label(shown, "Your trades")).size());
		shown.showTrades(WaitingTrades.NONE, trade -> { });

		assertTrue(dotsBeside(Parts.label(shown, "Your trades")).isEmpty());
	}

	@Test
	public void aWaitingTitleSaysItWaitsForYouToScreenReadersAndAQuietOneDoesNot()
	{
		assertEquals("Fold out Tasks to review, waits for you", Parts.button(tab, "Tasks to review").getAccessibleContext().getAccessibleDescription());
		assertEquals("waits for you", Parts.label(tab, "Your trades").getAccessibleContext().getAccessibleDescription());
		assertEquals("waits for you", Parts.label(tab, "Waiting for staff").getAccessibleContext().getAccessibleDescription());
		assertEquals("Fold out " + PAYOUTS, Parts.button(tab, PAYOUTS).getAccessibleContext().getAccessibleDescription());
		assertNull(Parts.label(tab, "Clan cash").getAccessibleContext().getAccessibleDescription());
	}

	@Test
	public void aListWaitingForApprovalAndItsBoxTitleSayTheyWaitForYouToScreenReaders()
	{
		StaffTab lists = tabShowing("{'lists':[{'title':'Waiting list','state':'waiting-for-approval'}]}");

		assertEquals("Fold out Waiting list, waits for you", Parts.button(lists, "Waiting list").getAccessibleContext().getAccessibleDescription());
		assertEquals("waits for you", Parts.label(lists, "Buy-in and payout lists").getAccessibleContext().getAccessibleDescription());
	}

	private static UnansweredTrade tradeFrom(String partner)
	{
		return new UnansweredTrade(new BuyInTrade(new CompletedTrade(partner, 100_000_000), false, new Account("Xalchs", 7L)), Instant.EPOCH);
	}

	private static List<PanelParts.Dot> dotsBeside(Component title)
	{
		return Parts.of(title.getParent(), PanelParts.Dot.class);
	}

	private StaffTab tabShowing(String staffJson)
	{
		StaffTab shown = new StaffTab(opened::add, openRows);
		shown.show(staffView(staffJson));
		return shown;
	}

	private static StaffView staffView(String staffJson)
	{
		return PanelView.of(MeTabs.sources(PanelJson.withStaff(staffJson)).build()).getStaff();
	}
}

