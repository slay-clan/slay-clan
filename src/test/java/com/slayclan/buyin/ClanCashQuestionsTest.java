package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PostPayload;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

public class ClanCashQuestionsTest
{
	private static final String LOST = "Slay Clan: The clan cash answer did not reach the clan bot. Add it by hand with /clan-cash in Discord.";
	private static final BotTarget TARGET = new BotTarget("https://bot.example/api/v1/posts", "sc_test");
	private static final Account XALCHS = new Account("Xalchs", 7L);
	private static final BuyInTrade GAVE_A_MEMBER = new BuyInTrade(CompletedTrade.givenTo("Muse", 50_000_000), false, XALCHS);
	private static final BuyInTrade GAVE_A_BUY_IN_HOLDER = new BuyInTrade(CompletedTrade.givenTo("Woo", 120_000_000), true, XALCHS);
	private static final BuyInTrade GOT_FROM_A_BUY_IN_HOLDER = new BuyInTrade(new CompletedTrade("Woo", 120_000_000), true, XALCHS);

	private final List<BuyInQuestion> asked = new ArrayList<>();
	private final List<Consumer<BuyInAnswer>> answers = new ArrayList<>();
	private final List<PostPayload> sent = new ArrayList<>();
	private final List<BotTarget> sentTo = new ArrayList<>();
	private Optional<BotTarget> target = Optional.of(TARGET);
	private long clanCashHeld = 240_000_000;
	private final Set<String> ownAccounts = new HashSet<>();
	private CompletableFuture<BotReply> reply = CompletableFuture.completedFuture(BotReply.recorded(null));
	private final List<String> warnings = new ArrayList<>();
	private ClanCashQuestions questions;

	@Before
	public void setUp()
	{
		questions = new ClanCashQuestions(new BuyInAsker()
		{
			@Override
			public void ask(BuyInQuestion question, Consumer<BuyInAnswer> answered)
			{
				asked.add(question);
				answers.add(answered);
			}

			@Override
			public void closeAll()
			{
			}
		}, Runnable::run);
		questions.start(new BuyInPosting()
		{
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
				return 0;
			}

			@Override
			public CompletableFuture<BotReply> send(BotTarget to, PostPayload payload)
			{
				sentTo.add(to);
				sent.add(payload);
				return reply;
			}
		}, () -> clanCashHeld, name -> ownAccounts.contains(name), warnings::add);
	}

	@Test
	public void gpGivenToAClanMemberWhileHoldingClanCashIsAskedAboutOnceAsClanCashToThem()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		assertEquals(1, asked.size());
		assertTrue(asked.get(0).isAboutClanCash());
		assertEquals(GAVE_A_MEMBER, asked.get(0).getTrade().getTrade());
		assertEquals(List.of("Clan cash to Muse"), labelsOffered());
	}

	@Test
	public void gpGivenToTheMembersOwnAltIsNotAskedAboutAsClanCash()
	{
		ownAccounts.add("Muse");

		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		assertEquals(List.of(), asked);
	}

	@Test
	public void gpGivenToTheMembersOwnMainFromAnAltIsNotAskedAboutAsClanCash()
	{
		ownAccounts.add("Woo");

		questions.tradedOutsideAnyEvent(GAVE_A_BUY_IN_HOLDER);

		assertEquals(List.of(), asked);
	}

	@Test
	public void gpGivenToSomeoneElseIsStillAskedAboutWhenTheMemberHasOtherAccounts()
	{
		ownAccounts.add("Woo");

		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		assertEquals(List.of("Clan cash to Muse"), labelsOffered());
	}

	@Test
	public void gpGivenAwayByAMemberWhoHoldsNoClanCashIsNotAskedAbout()
	{
		clanCashHeld = 0;

		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		assertEquals(List.of(), asked);
	}

	@Test
	public void gpReceivedIsNeverAskedAboutAsClanCash()
	{
		questions.tradedOutsideAnyEvent(GOT_FROM_A_BUY_IN_HOLDER);

		assertEquals(List.of(), asked);
	}

	@Test
	public void answeringClanCashToAMemberSendsItToTheBotAsClanCashPaidOutWithTheTradesAmount()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answerClanCash();

		assertEquals(List.of("clan-cash"), kindsSent());
		assertEquals(Map.of("Member", "Muse", "Gp", "50000000", "Kind", "paid-out"), sent.get(0).getFields());
		assertEquals(List.of(TARGET), sentTo);
	}

	@Test
	public void clanCashGivenToAnotherBuyInHolderIsSentAsPassedOn()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_BUY_IN_HOLDER);

		answerClanCash();

		assertEquals(Map.of("Member", "Woo", "Gp", "120000000", "Kind", "passed-on"), sent.get(0).getFields());
	}

	@Test
	public void theClanCashPostGoesUnderTheAccountThatMadeTheTrade()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answerClanCash();

		assertEquals("Xalchs", sent.get(0).getAccount());
		assertEquals("7", sent.get(0).getAccountHash());
	}

	@Test
	public void answeringNotClanCashSendsNothing()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answers.get(0).accept(BuyInAnswer.NO);

		assertEquals(List.of(), sent);
	}

	@Test
	public void closingTheClanCashQuestionSendsNothingAndItIsNotAskedAgain()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answers.get(0).accept(BuyInAnswer.CLOSED);

		assertEquals(List.of(), sent);
		assertEquals(1, asked.size());
	}

	@Test
	public void aClanCashAnswerGivenAfterPostingWasTurnedOffIsNotSent()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);
		target = Optional.empty();

		answerClanCash();

		assertEquals(List.of(), sent);
	}

	@Test
	public void afterThePluginIsTurnedOffNothingIsAskedOrSent()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);
		questions.stop();

		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);
		answerClanCash();

		assertEquals(1, asked.size());
		assertEquals(List.of(), sent);
	}

	@Test
	public void aClanCashAnswerTheBotNeverGotWarnsInChatToAddItByHandInDiscord()
	{
		reply = CompletableFuture.completedFuture(null);
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answerClanCash();

		assertEquals(List.of(LOST), warnings);
	}

	@Test
	public void aClanCashAnswerWhoseRequestFailedWarnsInChat()
	{
		reply = CompletableFuture.failedFuture(new IOException("connection reset"));
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answerClanCash();

		assertEquals(List.of(LOST), warnings);
	}

	@Test
	public void aClanCashAnswerThatTimedOutOnTheWayWarnsInChat()
	{
		reply = CompletableFuture.completedFuture(BotReply.undelivered(null));
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answerClanCash();

		assertEquals(List.of(LOST), warnings);
	}

	@Test
	public void aClanCashAnswerTheBotRecordedOrRefusedGivesNoExtraWarning()
	{
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);
		answerClanCash();
		reply = CompletableFuture.completedFuture(BotReply.refused("You hold no clan cash.", "no-clan-cash"));
		questions.tradedOutsideAnyEvent(GAVE_A_MEMBER);

		answers.get(1).accept(BuyInAnswer.chose(asked.get(1).getChoices().get(0)));

		assertEquals(List.of(), warnings);
	}

	private void answerClanCash()
	{
		answers.get(0).accept(BuyInAnswer.chose(asked.get(0).getChoices().get(0)));
	}

	private List<String> labelsOffered()
	{
		List<String> labels = new ArrayList<>();
		asked.get(0).getChoices().forEach(choice -> labels.add(choice.getLabel()));
		return labels;
	}

	private List<String> kindsSent()
	{
		List<String> kinds = new ArrayList<>();
		sent.forEach(post -> kinds.add(post.getKind()));
		return kinds;
	}
}
