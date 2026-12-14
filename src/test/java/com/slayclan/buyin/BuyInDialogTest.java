package com.slayclan.buyin;

import com.slayclan.activity.Account;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class BuyInDialogTest
{
	private static final BuyInEvent HTML_TITLE = new BuyInEvent("100", "<html><b>Sweatfest");

	private final Container content = BuyInDialog.content(question(List.of(HTML_TITLE)), answer ->
	{
	});

	@Test
	public void theAnswerButtonsNeverTakeTheKeyboardFromTheGame()
	{
		assertEquals(List.of(false, false), focusableOf(partsOf(content, AbstractButton.class)));
	}

	@Test
	public void anEventTitleWrittenAsHtmlIsShownAsPlainText()
	{
		assertEquals(List.of(true, true, true), htmlDisabledOf(textParts(content)));
	}

	@Test
	public void aQuestionAskedWhileNoEventTakesBuyInsSaysSoAndOnlyOffersNo()
	{
		Container noEvents = BuyInDialog.content(question(List.of()), answer ->
		{
		});

		assertEquals(List.of("No, not a buy-in"), textsOf(partsOf(noEvents, AbstractButton.class)));
		assertEquals(BuyInDialog.NO_EVENTS, ((JLabel) partsOf(noEvents, JLabel.class).get(1)).getText());
	}

	@Test
	public void aQuestionAboutGpTheMemberGaveAwayAsksWhetherItWasAPayout()
	{
		BuyInTrade trade = new BuyInTrade(CompletedTrade.givenTo("Muse", 100_000_000), false, new Account("Xalchs", 7L));
		OpenEvents open = new OpenEvents(List.of(), List.of(new BuyInEvent("100", "Sweatfest")), List.of());
		Container payout = BuyInDialog.content(new BuyInQuestion(new UnansweredTrade(trade, Instant.EPOCH), BuyInChoices.of(trade, open)), answer ->
		{
		});

		assertEquals("You gave Muse 100m. Was this a payout?", ((JLabel) partsOf(payout, JLabel.class).get(0)).getText());
		assertEquals(List.of("Sweatfest", "No, not a payout"), textsOf(partsOf(payout, AbstractButton.class)));
	}

	@Test
	public void aPayoutQuestionAskedWhileNoPayoutListIsOpenSaysSo()
	{
		BuyInTrade trade = new BuyInTrade(CompletedTrade.givenTo("Muse", 100_000_000), false, new Account("Xalchs", 7L));
		Container payout = BuyInDialog.content(new BuyInQuestion(new UnansweredTrade(trade, Instant.EPOCH), List.of()), answer ->
		{
		});

		assertEquals("No event has an open payout list right now.", ((JLabel) partsOf(payout, JLabel.class).get(1)).getText());
	}

	@Test
	public void aPayoutQuestionOfferingOnlyClanCashStillSaysNoPayoutListIsOpen()
	{
		BuyInQuestion clanCashOnly = clanCashQuestion();
		Container payout = BuyInDialog.content(new BuyInQuestion(clanCashOnly.getTrade(), clanCashOnly.getChoices()), answer ->
		{
		});

		assertEquals(List.of("Clan cash to Muse", "No, not a payout"), textsOf(partsOf(payout, AbstractButton.class)));
		assertEquals("No event has an open payout list right now.", ((JLabel) partsOf(payout, JLabel.class).get(1)).getText());
	}

	@Test
	public void theClanCashQuestionNamesTheTradesAmountAndOffersClanCashToThePartnerOrNotClanCash()
	{
		Container clanCash = BuyInDialog.content(clanCashQuestion(), answer ->
		{
		});

		assertEquals("You gave Muse 50m. Was this clan cash?", ((JLabel) partsOf(clanCash, JLabel.class).get(0)).getText());
		assertEquals(List.of("Clan cash to Muse", "Not clan cash"), textsOf(partsOf(clanCash, AbstractButton.class)));
		assertEquals(1, partsOf(clanCash, JLabel.class).size());
	}

	@Test
	public void theClanCashQuestionNeverTakesTheKeyboardFromTheGameAndShowsNamesAsPlainText()
	{
		Container clanCash = BuyInDialog.content(clanCashQuestion(), answer ->
		{
		});

		assertEquals(List.of(false, false), focusableOf(partsOf(clanCash, AbstractButton.class)));
		assertEquals(List.of(true, true, true), htmlDisabledOf(textParts(clanCash)));
	}

	@Test
	public void pressingClanCashToThePartnerAnswersWithThatChoiceAndNotClanCashAnswersNo()
	{
		List<BuyInAnswer> given = new ArrayList<>();
		BuyInQuestion question = clanCashQuestion();
		Container clanCash = BuyInDialog.content(question, given::add);

		partsOf(clanCash, AbstractButton.class).forEach(button -> ((AbstractButton) button).doClick());

		assertEquals(List.of(BuyInAnswer.chose(question.getChoices().get(0)), BuyInAnswer.NO), given);
	}

	@Test
	public void theClanCashQuestionsWindowIsTitledSlayClanAndABuyInQuestionsWindowSlayClanBuyIn()
	{
		assertEquals("Slay Clan", BuyInDialog.title(clanCashQuestion()));
		assertEquals("Slay Clan buy-in", BuyInDialog.title(question(List.of(HTML_TITLE))));
	}

	private static BuyInQuestion clanCashQuestion()
	{
		BuyInTrade trade = new BuyInTrade(CompletedTrade.givenTo("Muse", 50_000_000), false, new Account("Xalchs", 7L));
		return BuyInQuestion.aboutClanCash(new UnansweredTrade(trade, Instant.EPOCH));
	}

	private static List<String> textsOf(List<JComponent> buttons)
	{
		List<String> texts = new ArrayList<>();
		buttons.forEach(button -> texts.add(((AbstractButton) button).getText()));
		return texts;
	}

	static List<JComponent> textParts(Container container)
	{
		List<JComponent> parts = new ArrayList<>(partsOf(container, JLabel.class));
		parts.addAll(partsOf(container, AbstractButton.class));
		return parts;
	}

	static List<Boolean> htmlDisabledOf(List<JComponent> parts)
	{
		List<Boolean> disabled = new ArrayList<>();
		parts.forEach(part -> disabled.add(Boolean.TRUE.equals(part.getClientProperty("html.disable"))));
		return disabled;
	}

	private static List<Boolean> focusableOf(List<JComponent> parts)
	{
		List<Boolean> focusable = new ArrayList<>();
		parts.forEach(part -> focusable.add(part.isFocusable()));
		return focusable;
	}

	static List<JComponent> partsOf(Container container, Class<? extends JComponent> kind)
	{
		List<JComponent> found = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (kind.isInstance(child))
			{
				found.add((JComponent) child);
			}
			if (child instanceof Container)
			{
				found.addAll(partsOf((Container) child, kind));
			}
		}
		return found;
	}

	private static BuyInQuestion question(List<BuyInEvent> events)
	{
		BuyInTrade trade = new BuyInTrade(new CompletedTrade("<html>Muse", 100_000_000), false, new Account("Xalchs", 7L));
		return new BuyInQuestion(new UnansweredTrade(trade, Instant.EPOCH), BuyInChoices.of(trade, new OpenEvents(events, List.of(), List.of())));
	}
}
