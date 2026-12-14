package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PostPayload;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

public class BuyInsTest
{
	private static final long MAIN = 7L;
	private static final long ALT = 8L;
	private static final BotTarget TARGET = new BotTarget("https://bot.example/api/v1/posts", "sc_test");
	private static final BotTarget NEW_TARGET = new BotTarget("https://new.example/api/v1/posts", "sc_new");
	private static final BuyInEvent SWEATFEST = new BuyInEvent("100", "Sweatfest");
	private static final BuyInEvent BINGO = new BuyInEvent("200", "Bingo");
	private static final BuyInTrade MUSE_PAYS = new BuyInTrade(new CompletedTrade("Muse", 100_000_000), false, new Account("Xalchs", 7L));
	private static final BuyInTrade IMVE_PAYS = new BuyInTrade(new CompletedTrade("Imve", 50_000_000), false, new Account("Xalchs", 7L));
	private static final BuyInTrade IMVE_PAYS_THE_ALT = new BuyInTrade(new CompletedTrade("Imve", 50_000_000), false, new Account("Xalchs alt", 8L));
	private static final BuyInTrade MUSE_IS_PAID = new BuyInTrade(CompletedTrade.givenTo("Muse", 100_000_000), false, new Account("Xalchs", 7L));
	private static final BuyInTrade WOO_PAYS = new BuyInTrade(new CompletedTrade("Woo", 200_000_000), true, new Account("Xalchs", 7L));
	private static final Instant LAST_WEEK = Instant.parse("2026-11-27T20:15:00Z");
	private static final String POSTING_OFF = "Not sent: plugin turned off. The trade stays here until you answer again.";
	private static final String NOT_ASKED = "The clan bot could not be reached after this trade, so nothing was asked. The trade stays here until you answer.";

	private final FakeAsker asker = new FakeAsker();
	private final FakeProfile profile = new FakeProfile();
	private FakeMemory memory;
	private final FakePosting posting = new FakePosting();
	private WaitingTrades waiting = WaitingTrades.NONE;
	private CompletableFuture<List<BuyInEvent>> openEvents = CompletableFuture.completedFuture(List.of(SWEATFEST));
	private List<BuyInEvent> payoutEvents = List.of();
	private List<BuyInEvent> passOnEvents = List.of();
	private boolean botUnreachable;
	private boolean botWithoutBuyIns;
	private EventsNotAnswered.Why botRefuses;
	private int reminders;
	private final List<BuyInTrade> clanCashQuestions = new ArrayList<>();
	private long clanCashHeld;
	private final Set<String> ownAccounts = new HashSet<>();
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
	public void aTradeWhileTheBotCannotBeReachedOpensNoQuestionButKeepsTheTradeInThePanelAndSaysWhy()
	{
		botUnreachable = true;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertTrue(asker.asked.isEmpty());
		assertEquals(List.of("Muse gave you 100m"), gaveYou(waiting.getTrades()));
		assertEquals(NOT_ASKED, waiting.getNotice());
	}

	@Test
	public void aTradeWhileTheBotCannotBeReachedIsKeptForTheNextSession()
	{
		botUnreachable = true;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(1, profile.all().size());
	}

	@Test
	public void aTradeWhileTheBotIsFromBeforeBuyInsAsksNothingAndKeepsNothing()
	{
		botWithoutBuyIns = true;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertTrue(asker.asked.isEmpty());
		assertEquals(List.of(), waiting.getTrades());
	}

	@Test
	public void aTradeWhileTheBotRefusesTheTokenIsKeptAndSaysTheTokenWasNotAccepted()
	{
		botRefuses = EventsNotAnswered.Why.TOKEN_REFUSED;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(1, waiting.getTrades().size());
		assertEquals("The clan bot did not accept your clan token after this trade, so nothing was asked. The trade stays here until you answer.",
			waiting.getNotice());
	}

	@Test
	public void aTradeWhileTheBotIsBusyIsKeptAndSaysTheBotWasBusy()
	{
		botRefuses = EventsNotAnswered.Why.BUSY;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(1, waiting.getTrades().size());
		assertEquals("The clan bot was busy after this trade, so nothing was asked. The trade stays here until you answer.", waiting.getNotice());
	}

	@Test
	public void pressingAnswerInThePanelWhileTheBotRefusesTheTokenOpensNoQuestionAndSaysTheTokenWasNotAccepted()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		botRefuses = EventsNotAnswered.Why.TOKEN_REFUSED;

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals(1, asker.asked.size());
		assertEquals("The clan bot did not accept your clan token, so it is not known which events take buy-ins. The trade stays here until you answer again.",
			waiting.getNotice());
	}

	@Test
	public void gpGivenAwayAtTheBuyInMinimumWhileTheBotCannotBeReachedIsKeptInThePanel()
	{
		botUnreachable = true;
		posting.minimum = 100_000_000;

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of("You gave Muse 100m"), gaveYou(waiting.getTrades()));
		assertEquals(NOT_ASKED, waiting.getNotice());
	}

	@Test
	public void gpGivenAwayBelowTheBuyInMinimumWhileTheBotCannotBeReachedIsNotKeptAndRemindsOfNothing()
	{
		botUnreachable = true;
		posting.minimum = 100_000_001;

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of(), waiting.getTrades());
		assertEquals(List.of(), profile.all());
		assertEquals(0, reminders);
	}

	@Test
	public void gpReceivedWhileTheBotCannotBeReachedIsKeptWhateverTheBuyInMinimumSinceOnlyBuyInSizedGpIsAskedAbout()
	{
		botUnreachable = true;
		posting.minimum = 200_000_000;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(List.of("Muse gave you 100m"), gaveYou(waiting.getTrades()));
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
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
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
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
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

		assertEquals(1, profile.all().size());
	}

	@Test
	public void aTradeLeftUnansweredLastSessionIsBackInThePanelAtLogin()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);

		start();

		assertEquals(List.of("Muse gave you 100m"), gaveYou(waiting.getTrades()));
	}

	@Test
	public void closingTheQuestionRemindsThatTheTradeWaits()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.CLOSED);

		assertEquals(1, reminders);
	}

	@Test
	public void answeringNoRemindsOfNothing()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.NO);

		assertEquals(0, reminders);
	}

	@Test
	public void aTradeWhileTheBotCannotBeReachedRemindsThatTheTradeWaits()
	{
		botUnreachable = true;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(1, reminders);
	}

	@Test
	public void tradesLeftUnansweredLastSessionRemindThatTheyWaitAtLogin()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);
		reminders = 0;

		start();

		assertEquals(1, reminders);
	}

	@Test
	public void aLoginWithoutWaitingTradesRemindsOfNothing()
	{
		start();

		assertEquals(0, reminders);
	}

	@Test
	public void aTradeTheAltClientOnTheSameProfileKeptSurvivesAnsweringATradeOnTheMain()
	{
		UnansweredTrade altsTrade = new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK);
		FakeMemory altClient = profile.clientView();
		buyIns.tradeCompleted(MUSE_PAYS);
		altClient.keep(8L, List.of(altsTrade));

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(altsTrade), profile.all());
	}

	@Test
	public void aTradeTheAltClientOnTheSameProfileKeptSurvivesANewTradeOnTheMain()
	{
		UnansweredTrade altsTrade = new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK);
		profile.clientView().keep(8L, List.of(altsTrade));

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(List.of("Muse gave you 100m", "Imve gave you 50m"), gaveYou(profile.all()));
	}

	@Test
	public void aTradeTheAltClientAnsweredDoesNotComeBackWhenTheMainKeepsANewTrade()
	{
		UnansweredTrade altsTrade = new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK);
		profile.holds(altsTrade);
		FakeMemory altClient = profile.clientView();
		start();
		altClient.keep(8L, List.of());

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(List.of("Muse gave you 100m"), gaveYou(profile.all()));
	}

	@Test
	public void anAnsweredTradeIsNotKeptForTheNextSession()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), profile.all());
	}

	@Test
	public void beforeAnyAccountLogsInThePanelShowsNoTradeOfTheMainOrTheAlt()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		profile.holds(new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK));

		startBeforeLogin();

		assertEquals(List.of(), waiting.getTrades());
		assertEquals(0, reminders);
	}

	@Test
	public void theAltLoggingInSeesOnlyItsOwnTradesAndNotTheMains()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		profile.holds(new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK));
		startBeforeLogin();

		buyIns.loggedIn(ALT);

		assertEquals(List.of("Imve gave you 50m"), gaveYou(waiting.getTrades()));
	}

	@Test
	public void theAltLoggingInWithoutTradesOfItsOwnSeesAnEmptyPanelAndNoReminder()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		startBeforeLogin();

		buyIns.loggedIn(ALT);

		assertEquals(List.of(), waiting.getTrades());
		assertEquals(0, reminders);
	}

	@Test
	public void loggingOutEmptiesThePanelButKeepsTheTradeForTheNextLogin()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		start();

		buyIns.loggedOut();

		assertEquals(List.of(), waiting.getTrades());
		assertEquals(List.of("Muse gave you 100m"), gaveYou(profile.all()));
	}

	@Test
	public void loggingOutClosesTheOpenQuestion()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		buyIns.loggedOut();

		assertEquals(1, asker.closedAll);
	}

	@Test
	public void switchingToTheAltWhileAQuestionIsOpenGivesNoExtraChatReminderForTheMainsTrade()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		int remindersBefore = reminders;

		buyIns.loggedOut();
		buyIns.loggedIn(ALT);

		assertEquals(remindersBefore, reminders);
	}

	@Test
	public void switchingFromTheMainToTheAltInOneClientShowsTheAltsTradesInstead()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		profile.holds(new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK));
		start();

		buyIns.loggedOut();
		buyIns.loggedIn(ALT);

		assertEquals(List.of("Imve gave you 50m"), gaveYou(waiting.getTrades()));
	}

	@Test
	public void switchingBackToTheMainShowsTheMainsTradeAgain()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		start();
		buyIns.loggedOut();
		buyIns.loggedIn(ALT);

		buyIns.loggedOut();
		buyIns.loggedIn(MAIN);

		assertEquals(List.of("Muse gave you 100m"), gaveYou(waiting.getTrades()));
	}

	@Test
	public void hoppingWorldsKeepsTheOpenQuestionOpenAndRemindsOnlyOnce()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		start();
		buyIns.ask(waiting.getTrades().get(0));

		buyIns.loggedIn(MAIN);

		assertEquals(0, asker.closedAll);
		assertEquals(1, reminders);
	}

	@Test
	public void loggingInAgainAfterLoggingOutRemindsOfTheWaitingTradeAgain()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		start();

		buyIns.loggedOut();
		buyIns.loggedIn(MAIN);

		assertEquals(2, reminders);
	}

	@Test
	public void aTradeMadeOnTheAltWhileTheBotCannotBeReachedShowsInTheAltsPanelOnly()
	{
		profile.holds(new UnansweredTrade(MUSE_PAYS, LAST_WEEK));
		startBeforeLogin();
		buyIns.loggedIn(ALT);
		botUnreachable = true;

		buyIns.tradeCompleted(IMVE_PAYS_THE_ALT);

		assertEquals(List.of("Imve gave you 50m"), gaveYou(waiting.getTrades()));
		assertEquals(NOT_ASKED, waiting.getNotice());
	}

	@Test
	public void aTradeWhoseEventsArriveAfterLoggingOutIsKeptButNotShownOrAsked()
	{
		openEvents = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_PAYS);

		buyIns.loggedOut();
		openEvents.complete(List.of(SWEATFEST));

		assertTrue(asker.asked.isEmpty());
		assertEquals(List.of(), waiting.getTrades());
		assertEquals(List.of("Muse gave you 100m"), gaveYou(profile.all()));
	}

	@Test
	public void aBuyInTheBotRefusesAfterSwitchingToTheAltLeavesTheAltsPanelWithoutAReason()
	{
		posting.reply = new CompletableFuture<>();
		profile.holds(new UnansweredTrade(IMVE_PAYS_THE_ALT, LAST_WEEK));
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.chooseFirst();
		buyIns.loggedOut();
		buyIns.loggedIn(ALT);

		posting.reply.complete(BotReply.undelivered(null));

		assertNull(waiting.getNotice());
	}

	@Test
	public void gpGivenAwayWhileNoEventHasAnOpenPayoutListGoesOnToTheClanCashQuestion()
	{
		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of(MUSE_IS_PAID), clanCashQuestions);
	}

	@Test
	public void gpGivenAwayThatIsAskedAboutAsAPayoutDoesNotAlsoGetTheClanCashQuestion()
	{
		payoutEvents = List.of(BINGO);

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of(), clanCashQuestions);
	}

	@Test
	public void gpGivenAwayOfBuyInSizeWhileTheBotCannotSayWhichEventsAreOpenWaitsInThePanelInsteadOfGoingToTheClanCashQuestion()
	{
		botUnreachable = true;

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of(), clanCashQuestions);
	}

	@Test
	public void gpGivenAwayWhoseEventsArriveAfterThePluginWasTurnedOffGetsNoClanCashQuestion()
	{
		openEvents = new CompletableFuture<>();
		buyIns.tradeCompleted(MUSE_IS_PAID);
		buyIns.stop();

		openEvents.complete(List.of());

		assertEquals(List.of(), clanCashQuestions);
	}

	@Test
	public void gpGivenAwayBelowTheBuyInMinimumWhileTheBotCannotBeReachedGoesOnToTheClanCashQuestion()
	{
		botUnreachable = true;
		posting.minimum = 200_000_000;

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of(MUSE_IS_PAID), clanCashQuestions);
	}

	@Test
	public void gpGivenAwayWhileHoldingClanCashAndAPayoutListIsOpenOffersClanCashToTheMemberBesideThePayout()
	{
		clanCashHeld = 240_000_000;
		payoutEvents = List.of(BINGO);

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of("Bingo", "Clan cash to Muse"), asker.offered());
	}

	@Test
	public void gpGivenToTheMembersOwnAccountWhileAPayoutListIsOpenOffersOnlyThePayout()
	{
		clanCashHeld = 240_000_000;
		payoutEvents = List.of(BINGO);
		ownAccounts.add("Muse");

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of("Bingo"), asker.offered());
	}

	@Test
	public void gpGivenToAnotherPlayerWhileAPayoutListIsOpenStillOffersClanCashWhenTheMemberHasOtherAccounts()
	{
		clanCashHeld = 240_000_000;
		payoutEvents = List.of(BINGO);
		ownAccounts.add("Woo");

		buyIns.tradeCompleted(MUSE_IS_PAID);

		assertEquals(List.of("Bingo", "Clan cash to Muse"), asker.offered());
	}

	@Test
	public void gpReceivedWhileHoldingClanCashIsNeverOfferedAsClanCash()
	{
		clanCashHeld = 240_000_000;

		buyIns.tradeCompleted(MUSE_PAYS);

		assertEquals(List.of("Sweatfest"), asker.offered());
	}

	@Test
	public void choosingClanCashInThePayoutQuestionSendsClanCashPaidOutToTheMemberAndTheTradeLeavesThePanel()
	{
		clanCashHeld = 240_000_000;
		payoutEvents = List.of(BINGO);
		buyIns.tradeCompleted(MUSE_IS_PAID);

		asker.answer(BuyInAnswer.chose(asker.asked.get(0).getChoices().get(1)));

		assertEquals("clan-cash", posting.sent.get(0).getKind());
		assertEquals(Map.of("Member", "Muse", "Gp", "100000000", "Kind", "paid-out"), posting.sent.get(0).getFields());
		assertEquals(List.of(), waiting.getTrades());
	}

	@Test
	public void clanCashChosenInThePayoutQuestionWhileTheBotCannotBeReachedStaysInThePanelAndSaysSo()
	{
		clanCashHeld = 240_000_000;
		payoutEvents = List.of(BINGO);
		posting.reply = CompletableFuture.completedFuture(null);
		buyIns.tradeCompleted(MUSE_IS_PAID);

		asker.answer(BuyInAnswer.chose(asker.asked.get(0).getChoices().get(1)));

		assertEquals(List.of("You gave Muse 100m"), gaveYou(waiting.getTrades()));
		assertEquals("Not sent: the clan bot could not be reached. The trade stays here until you answer again.", waiting.getNotice());
	}

	@Test
	public void answeringNoToAPayoutQuestionWithoutAClanCashChoiceGoesOnToTheClanCashQuestion()
	{
		payoutEvents = List.of(BINGO);
		buyIns.tradeCompleted(MUSE_IS_PAID);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(MUSE_IS_PAID), clanCashQuestions);
	}

	@Test
	public void answeringNoToAPayoutQuestionThatOfferedClanCashAsksNothingMore()
	{
		clanCashHeld = 240_000_000;
		payoutEvents = List.of(BINGO);
		buyIns.tradeCompleted(MUSE_IS_PAID);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), clanCashQuestions);
		assertEquals(List.of(), posting.sent);
	}

	@Test
	public void answeringNoToABuyInQuestionNeverLeadsToTheClanCashQuestion()
	{
		clanCashHeld = 240_000_000;
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), clanCashQuestions);
	}

	@Test
	public void pressingAnswerInThePanelOnGpGivenAwayWhileHoldingClanCashOffersClanCashAlsoWithNoPayoutListOpen()
	{
		clanCashHeld = 240_000_000;
		botUnreachable = true;
		buyIns.tradeCompleted(MUSE_IS_PAID);
		botUnreachable = false;

		buyIns.ask(waiting.getTrades().get(0));

		assertEquals(List.of("Clan cash to Muse"), asker.offered());
	}

	private void start()
	{
		startBeforeLogin();
		buyIns.loggedIn(MAIN);
	}

	private void startBeforeLogin()
	{
		waiting = WaitingTrades.NONE;
		memory = profile.clientView();
		buyIns = new BuyIns(target -> openEventsAsTheBotAnswers(), asker, Runnable::run, memory);
		buyIns.start(posting, trades -> waiting = trades, () -> reminders++);
		buyIns.whenNoEventFits(clanCashQuestions::add);
		buyIns.knowsClanCashHeld(() -> clanCashHeld);
		buyIns.knowsOwnAccounts(name -> ownAccounts.contains(name));
	}

	private CompletableFuture<Optional<OpenEvents>> openEventsAsTheBotAnswers()
	{
		if (botUnreachable)
		{
			return CompletableFuture.failedFuture(new IOException("connection refused"));
		}
		if (botRefuses != null)
		{
			return CompletableFuture.failedFuture(new EventsNotAnswered(botRefuses));
		}
		return botWithoutBuyIns ? CompletableFuture.completedFuture(Optional.empty())
			: openEvents.thenApply(events -> Optional.of(new OpenEvents(events, payoutEvents, passOnEvents)));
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
		private long minimum;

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
		public long buyInMinimum()
		{
			return minimum;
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
			new ArrayList<>(answers).forEach(answer -> answer.accept(BuyInAnswer.CLOSED));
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

	// The synced RuneLite profile: each client reads it once at start and only writes the keys it changes
	private static class FakeProfile
	{
		private final Map<Long, List<UnansweredTrade>> byAccount = new TreeMap<>();

		FakeMemory clientView()
		{
			return new FakeMemory(this, new TreeMap<>(byAccount));
		}

		void holds(UnansweredTrade trade)
		{
			byAccount.put(trade.getTrade().getAccount().getHash(), List.of(trade));
		}

		List<UnansweredTrade> all()
		{
			return byAccount.values().stream().flatMap(List::stream).collect(Collectors.toList());
		}
	}

	private static class FakeMemory implements TradeMemory
	{
		private final FakeProfile profile;
		private final Map<Long, List<UnansweredTrade>> seen;

		FakeMemory(FakeProfile profile, Map<Long, List<UnansweredTrade>> seen)
		{
			this.profile = profile;
			this.seen = seen;
		}

		@Override
		public List<UnansweredTrade> restore()
		{
			return seen.values().stream().flatMap(List::stream).collect(Collectors.toList());
		}

		@Override
		public void keep(long accountHash, List<UnansweredTrade> trades)
		{
			seen.put(accountHash, List.copyOf(trades));
			profile.byAccount.put(accountHash, List.copyOf(trades));
		}
	}
}
