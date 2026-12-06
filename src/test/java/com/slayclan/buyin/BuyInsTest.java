package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PostPayload;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

public class BuyInsTest
{
	private static final BotTarget TARGET = new BotTarget("https://bot.example/api/v1/posts", "sc_test");
	private static final BotTarget NEW_TARGET = new BotTarget("https://new.example/api/v1/posts", "sc_new");
	private static final BuyInEvent SWEATFEST = new BuyInEvent("100", "Sweatfest");
	private static final BuyInEvent BINGO = new BuyInEvent("200", "Bingo");
	private static final BuyInTrade MUSE_PAYS = new BuyInTrade(new CompletedTrade("Muse", 100_000_000), false, new Account("Xalchs", 7L));
	private static final BuyInTrade IMVE_PAYS = new BuyInTrade(new CompletedTrade("Imve", 50_000_000), false, new Account("Xalchs", 7L));
	private static final BuyInTrade MUSE_IS_PAID = new BuyInTrade(CompletedTrade.givenTo("Muse", 100_000_000), false, new Account("Xalchs", 7L));
	private static final BuyInTrade WOO_PAYS = new BuyInTrade(new CompletedTrade("Woo", 200_000_000), true, new Account("Xalchs", 7L));
	private static final Instant LAST_WEEK = Instant.parse("2026-11-27T20:15:00Z");
	private static final String POSTING_OFF = "Not sent: plugin turned off. The trade stays here until you answer again.";

	private final FakeAsker asker = new FakeAsker();
	private final FakeMemory memory = new FakeMemory();
	private final FakePosting posting = new FakePosting();
	private WaitingTrades waiting = WaitingTrades.NONE;
	private CompletableFuture<List<BuyInEvent>> openEvents = CompletableFuture.completedFuture(List.of(SWEATFEST));
	private List<BuyInEvent> payoutEvents = List.of();
	private List<BuyInEvent> passOnEvents = List.of();
	private boolean botUnreachable;
	private BuyIns buyIns;

	@Before
	public void setUp()
	{
		start();
	}

	@Test
	public void aTradeWhileAnEventTakesBuyInsAsksWhichEventItWasFor()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(List.of("Sweatfest"), asker.offered());
	}

	@Test
	public void aTradeWhileNoEventTakesBuyInsAsksNothing()
	{
		openEvents = CompletableFuture.completedFuture(List.of());

		buyIns.tradeCompleted(MUSE_PAYS);

		assertTrue(asker.asked.isEmpty());
	}

	@Test
	public void gpGivenAwayWhileAnEventHasAnOpenPayoutListAsksWhichEventThePayoutWasFor()
	{
		payoutEvents = List.of(BINGO);

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of("Bingo"), asker.offered());
	}

	@Test
	public void gpGivenAwayWhileNoEventHasAnOpenPayoutListAsksNothing()
	{
		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertTrue(asker.asked.isEmpty());
		assertEquals(List.of(), waiting.getTrades());
	}

	@Test
	public void choosingAnEventForGpGivenAwaySendsItAsAPayoutForThatEvent()
	{
		payoutEvents = List.of(BINGO);
		buyIns.tradeCompleted(MUSE_IS_PAID);

		asker.chooseFirst();

		assertEquals(List.of("200 payout"), sentEventsAndKinds());
	}

	@Test
	public void gpFromStaffAfterAnEventEndedAsksWhetherTheyPassedOnTheBuyInsTheyHeld()
	{
		openEvents = CompletableFuture.completedFuture(List.of());
		passOnEvents = List.of(BINGO);

		buyIns.tradeCompleted(WOO_PAYS);

		assertEquals(List.of("Buy-ins Woo was holding: Bingo"), asker.offered());
	}

	@Test
	public void gpFromAMemberAfterAnEventEndedAsksNothing()
	{
		openEvents = CompletableFuture.completedFuture(List.of());
		payoutEvents = List.of(BINGO);
		passOnEvents = List.of(BINGO);

		buyIns.tradeCompleted(MUSE_PAYS);

		assertTrue(asker.asked.isEmpty());
	}

	@Test
	public void pressingAnswerOnAPayoutWhileTheBotCannotBeReachedSaysItIsNotKnownWhichPayoutListsAreOpen()
	{
		payoutEvents = List.of(BINGO);
		buyIns.tradeCompleted(MUSE_IS_PAID);
		asker.answer(BuyInAnswer.CLOSED);
		botUnreachable = true;

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals("The clan bot could not be reached, so it is not known which events have an open payout list. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void aTradeWhileTheBotCannotSayWhichEventsAreOpenAsksNothing()
	{
		botUnreachable = true;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertTrue(asker.asked.isEmpty());
		assertEquals(List.of(), waiting.getTrades());
	}

	@Test
	public void choosingAnEventSendsTheBuyInStampedWithTheAccount()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.chooseFirst();

		assertEquals(List.of("100 7"), sentEventsAndAccounts());
	}

	@Test
	public void closingTheQuestionKeepsTheTradeUnansweredInThePanel()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.CLOSED);

		assertEquals(1, waiting.getTrades().size());
		assertTrue(posting.sent.isEmpty());
	}

	@Test
	public void answeringNoForgetsTheTradeWithoutSendingIt()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), waiting.getTrades());
		assertTrue(posting.sent.isEmpty());
	}

	@Test
	public void aTradeAnsweredLaterFromThePanelIsSentAndLeavesThePanelOnceTheBotRecordedIt()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);

		buyIns.ask(waiting.getTrades().get(0));
		asker.chooseFirst();

		assertEquals(List.of(), waiting.getTrades());
		assertEquals(1, posting.sent.size());
	}

	@Test
	public void anEventChosenWhilePostingIsOffIsNotSent()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		posting.target = Optional.empty();

		asker.chooseFirst();

		assertTrue(posting.sent.isEmpty());
	}

	@Test
	public void anEventChosenWhilePostingIsOffKeepsTheTradeInThePanelAndSaysWhy()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		posting.target = Optional.empty();

		asker.chooseFirst();

		assertEquals(1, waiting.getTrades().size());
		assertEquals(POSTING_OFF, waiting.getNotice());
	}

	@Test
	public void pressingAnswerInThePanelWhilePostingIsOffOpensNoQuestionAndSaysWhy()
	{
		memory.kept = List.of(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		start();
		posting.target = Optional.empty();

		buyIns.ask(waiting.getTrades().get(0));

		assertTrue(asker.asked.isEmpty());
		assertEquals(POSTING_OFF, waiting.getNotice());
	}

	@Test
	public void aTradeAnsweredAfterTheBotSettingsChangedGoesToTheBotSetNow()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		posting.target = Optional.of(NEW_TARGET);

		asker.chooseFirst();

		assertEquals(List.of(NEW_TARGET), posting.sentTo);
	}

	@Test
	public void aTradeAnsweredDaysLaterIsSentWithTheTimeOfTheTrade()
	{
		memory.kept = List.of(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		start();

		buyIns.ask(waiting.getTrades().get(0));
		asker.chooseFirst();

		assertEquals(LAST_WEEK.toString(), posting.sent.get(0).getAt());
	}

	@Test
	public void pressingAnswerInThePanelOffersTheEventsTakingBuyInsAtThatMoment()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		openEvents = CompletableFuture.completedFuture(List.of(BINGO));

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals(List.of("Bingo"), asker.offered());
	}

	@Test
	public void pressingAnswerInThePanelWhileNoEventTakesBuyInsStillLetsTheMemberSayNo()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		openEvents = CompletableFuture.completedFuture(List.of());

		buyIns.ask(waiting.getTrades().get(0));
		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), asker.offered());
		assertEquals(List.of(), waiting.getTrades());
	}

	@Test
	public void pressingAnswerInThePanelWhileTheBotCannotBeReachedOpensNoQuestionSoARealBuyInCannotBeDismissedByMistake()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		botUnreachable = true;

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals(1, asker.asked.size());
	}

	@Test
	public void pressingAnswerInThePanelWhileTheBotCannotBeReachedKeepsTheTradeAndSaysWhy()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		botUnreachable = true;

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals(1, waiting.getTrades().size());
		assertEquals("The clan bot could not be reached, so it is not known which events take buy-ins. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void aBuyInTheBotRefusedStaysInThePanelWithTheBotsWordsAndThatItStays()
	{
		posting.reply = CompletableFuture.completedFuture(BotReply.refused("The buy-in list of Sweatfest is closed.", null));
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.chooseFirst();

		assertEquals(1, waiting.getTrades().size());
		assertEquals("Not sent: The buy-in list of Sweatfest is closed. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void aBuyInSentWhileTheBotCannotBeReachedSaysSoAndStaysInThePanel()
	{
		posting.reply = CompletableFuture.completedFuture(BotReply.blocked(BotReply.Blocker.UNREACHABLE, null));
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.chooseFirst();

		assertEquals(1, waiting.getTrades().size());
		assertEquals("Not sent: the clan bot could not be reached. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void sayingNoToTheTradeAReasonWasAboutTakesTheReasonAwayWhileOtherTradesStay()
	{
		posting.reply = CompletableFuture.completedFuture(BotReply.undelivered(null));
		buyIns.tradeCompleted(IMVE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.chooseFirst();

		buyIns.ask(waiting.getTrades().get(1));
		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of("Imve gave you 50m"), gaveYou(waiting.getTrades()));
		assertNull(waiting.getNotice());
	}

	@Test
	public void aBuyInTheBotCouldNotTakeStaysInThePanelToAnswerAgain()
	{
		posting.reply = CompletableFuture.completedFuture(BotReply.undelivered(null));
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.chooseFirst();

		assertEquals(1, waiting.getTrades().size());
		assertEquals("Not sent: the clan bot did not take it. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void aBuyInStaysInThePanelUntilTheBotHasAnswered()
	{
		posting.reply = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.chooseFirst();

		assertEquals(1, waiting.getTrades().size());
	}

	@Test
	public void pressingAnswerAgainWhileTheBuyInIsOnItsWayOpensNoSecondQuestion()
	{
		posting.reply = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.chooseFirst();

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals(1, asker.asked.size());
	}

	@Test
	public void aSecondQuestionAnsweredWhileTheFirstAnswerIsOnItsWayIsNotSentTwice()
	{
		posting.reply = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_PAYS);
		buyIns.ask(waiting.getTrades().get(0));
		asker.chooseFirst();

		asker.answerEarlier(BuyInAnswer.chose(asker.asked.get(0).getChoices().get(0)));

		assertEquals(1, posting.sent.size());
	}

	@Test
	public void aBuyInRecordedOnASecondTryClearsItsEarlierReasonFromThePanel()
	{
		posting.reply = CompletableFuture.completedFuture(BotReply.undelivered(null));
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.chooseFirst();
		posting.reply = CompletableFuture.completedFuture(BotReply.recorded(null));

		buyIns.ask(waiting.getTrades().get(0));
		asker.chooseFirst();

		assertNull(waiting.getNotice());
	}

	@Test
	public void theReasonATradeWasNotSentStaysWhileThatTradeWaitsThoughAnotherBuyInWasRecorded()
	{
		posting.reply = CompletableFuture.completedFuture(BotReply.undelivered(null));
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.chooseFirst();
		posting.reply = CompletableFuture.completedFuture(BotReply.recorded(null));

		buyIns.tradeCompleted(IMVE_PAYS);
		asker.chooseFirst();

		assertEquals(List.of("Muse gave you 100m"), gaveYou(waiting.getTrades()));
		assertEquals("Not sent: the clan bot did not take it. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void aBuyInTheBotRecordedAfterThePluginWasTurnedOffIsNotBackInThePanelAtTheNextStart()
	{
		posting.reply = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.chooseFirst();
		buyIns.stop();

		posting.reply.complete(BotReply.recorded(null));
		start();

		assertEquals(List.of(), waiting.getTrades());
	}

	@Test
	public void turningThePluginOffClosesTheOpenQuestion()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		buyIns.stop();

		assertEquals(1, asker.closedAll);
	}

	@Test
	public void aTradeWhoseEventsArriveAfterThePluginIsTurnedOffAsksNothing()
	{
		openEvents = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_PAYS);

		buyIns.stop();
		openEvents.complete(List.of(SWEATFEST));

		assertTrue(asker.asked.isEmpty());
	}

	@Test
	public void aTradeLeftUnansweredIsKeptForTheNextSession()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.CLOSED);

		assertEquals(1, memory.kept.size());
	}

	@Test
	public void aTradeLeftUnansweredLastSessionIsBackInThePanelAtStart()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);

		start();

		assertEquals(List.of("Muse gave you 100m"), gaveYou(waiting.getTrades()));
	}

	@Test
	public void anAnsweredTradeIsNotKeptForTheNextSession()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), memory.kept);
	}

	private void start()
	{
		waiting = WaitingTrades.NONE;
		buyIns = new BuyIns(target -> botUnreachable ? CompletableFuture.completedFuture(Optional.empty()) : openEvents.thenApply(events -> Optional.of(new OpenEvents(events, payoutEvents, passOnEvents))), asker, Runnable::run, memory);
		buyIns.start(posting, trades -> waiting = trades);
	}

	private List<String> sentEventsAndAccounts()
	{
		List<String> shown = new ArrayList<>();
		posting.sent.forEach(post -> shown.add(post.getFields().get("Event") + " " + post.getAccountHash()));
		return shown;
	}

	private List<String> sentEventsAndKinds()
	{
		List<String> shown = new ArrayList<>();
		posting.sent.forEach(post -> shown.add(post.getFields().get("Event") + " " + post.getFields().get("Kind")));
		return shown;
	}

	private static List<String> gaveYou(List<UnansweredTrade> trades)
	{
		List<String> shown = new ArrayList<>();
		trades.forEach(trade -> shown.add(trade.getTrade().getTrade().summary()));
		return shown;
	}

	private static class FakePosting implements BuyInPosting
	{
		private final List<PostPayload> sent = new ArrayList<>();
		private final List<BotTarget> sentTo = new ArrayList<>();
		private Optional<BotTarget> target = Optional.of(TARGET);
		private CompletableFuture<BotReply> reply = CompletableFuture.completedFuture(BotReply.recorded(null));

		@Override
		public Optional<BotTarget> target()
		{
			return target;
		}

		@Override
		public String whyNothingIsPosted()
		{
			return "plugin turned off";
		}

		@Override
		public CompletableFuture<BotReply> send(BotTarget target, PostPayload payload)
		{
			sentTo.add(target);
			sent.add(payload);
			return reply;
		}
	}

	private static class FakeAsker implements BuyInAsker
	{
		private final List<BuyInQuestion> asked = new ArrayList<>();
		private final List<Consumer<BuyInAnswer>> answers = new ArrayList<>();
		private int closedAll;

		@Override
		public void ask(BuyInQuestion question, Consumer<BuyInAnswer> answered)
		{
			asked.add(question);
			answers.add(answered);
		}

		@Override
		public void closeAll()
		{
			closedAll++;
		}

		private List<String> offered()
		{
			List<String> labels = new ArrayList<>();
			asked.get(asked.size() - 1).getChoices().forEach(choice -> labels.add(choice.getLabel()));
			return labels;
		}

		private void chooseFirst()
		{
			answer(BuyInAnswer.chose(asked.get(asked.size() - 1).getChoices().get(0)));
		}

		private void answer(BuyInAnswer answer)
		{
			answers.get(answers.size() - 1).accept(answer);
		}

		private void answerEarlier(BuyInAnswer answer)
		{
			answers.get(0).accept(answer);
		}
	}

	private static class FakeMemory implements TradeMemory
	{
		private List<UnansweredTrade> kept = List.of();

		@Override
		public List<UnansweredTrade> restore()
		{
			return kept;
		}

		@Override
		public void keep(List<UnansweredTrade> trades)
		{
			kept = trades;
		}
	}
}
