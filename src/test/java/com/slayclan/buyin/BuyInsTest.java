package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PostPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

public class BuyInsTest
{
	private static final BotTarget TARGET = new BotTarget("https://bot.example/api/v1/posts", "sc_test");
	private static final BuyInEvent SWEATFEST = new BuyInEvent("100", "Sweatfest");
	private static final BuyInTrade MUSE_PAYS = new BuyInTrade(new CompletedTrade("Muse", 100_000_000), false, new Account("Xalchs", 7L), TARGET);

	private final FakeAsker asker = new FakeAsker();
	private final FakeMemory memory = new FakeMemory();
	private final List<PostPayload> sent = new ArrayList<>();
	private List<UnansweredTrade> unanswered = List.of();
	private CompletableFuture<List<BuyInEvent>> openEvents = CompletableFuture.completedFuture(List.of(SWEATFEST));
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

		assertEquals(List.of("Sweatfest"), choiceLabels(asker.asked.get(0)));
	}

	@Test
	public void aTradeWhileNoEventTakesBuyInsAsksNothing()
	{
		openEvents = CompletableFuture.completedFuture(List.of());

		buyIns.tradeCompleted(MUSE_PAYS);

		assertTrue(asker.asked.isEmpty());
	}

	@Test
	public void choosingAnEventSendsTheBuyInStampedWithTheAccount()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.chose(asker.asked.get(0).getChoices().get(0)));

		assertEquals(List.of("100 7"), sentEventsAndAccounts());
	}

	@Test
	public void closingTheQuestionKeepsTheTradeUnansweredInThePanel()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.CLOSED);

		assertEquals(1, unanswered.size());
		assertTrue(sent.isEmpty());
	}

	@Test
	public void answeringNoForgetsTheTradeWithoutSendingIt()
	{
		buyIns.tradeCompleted(MUSE_PAYS);

		asker.answer(BuyInAnswer.NO);

		assertEquals(List.of(), unanswered);
		assertTrue(sent.isEmpty());
	}

	@Test
	public void aTradeAnsweredLaterFromThePanelIsSentAndLeavesThePanel()
	{
		buyIns.tradeCompleted(MUSE_PAYS);
		asker.answer(BuyInAnswer.CLOSED);

		buyIns.ask(unanswered.get(0));
		asker.answer(BuyInAnswer.chose(asker.asked.get(1).getChoices().get(0)));

		assertEquals(List.of(), unanswered);
		assertEquals(1, sent.size());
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

		assertEquals(List.of("Muse gave you 100m"), gaveYou(unanswered));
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
		unanswered = List.of();
		buyIns = new BuyIns(target -> openEvents, asker, Runnable::run, memory);
		buyIns.start((target, payload) -> sent.add(payload), trades -> unanswered = trades);
	}

	private List<String> sentEventsAndAccounts()
	{
		List<String> shown = new ArrayList<>();
		sent.forEach(post -> shown.add(post.getFields().get("Event") + " " + post.getAccountHash()));
		return shown;
	}

	private static List<String> choiceLabels(UnansweredTrade trade)
	{
		List<String> labels = new ArrayList<>();
		trade.getChoices().forEach(choice -> labels.add(choice.getLabel()));
		return labels;
	}

	private static List<String> gaveYou(List<UnansweredTrade> trades)
	{
		List<String> shown = new ArrayList<>();
		trades.forEach(trade -> shown.add(trade.getTrade().getTrade().gaveYou()));
		return shown;
	}

	private static class FakeAsker implements BuyInAsker
	{
		private final List<UnansweredTrade> asked = new ArrayList<>();
		private final List<Consumer<BuyInAnswer>> answers = new ArrayList<>();
		private int closedAll;

		@Override
		public void ask(UnansweredTrade trade, Consumer<BuyInAnswer> answered)
		{
			asked.add(trade);
			answers.add(answered);
		}

		@Override
		public void closeAll()
		{
			closedAll++;
		}

		private void answer(BuyInAnswer answer)
		{
			answers.get(answers.size() - 1).accept(answer);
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
