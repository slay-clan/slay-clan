package com.slayclan.panel;

import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RankUpRequestsTest
{
	private static final long MAIN = 1L;
	private static final long ALT = 2L;
	private static final long HALF_AN_HOUR = 30 * 60 * 1000;

	private final AtomicLong now = new AtomicLong(1_000_000);
	private final RankUpRequests requests = new RankUpRequests(now::get);

	@Test
	public void anAccountThatNeverAskedCanAsk()
	{
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void whileTheRequestIsGoingOutTheAccountShowsSending()
	{
		requests.sending(MAIN);

		assertEquals(RankUp.Progress.SENDING, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void afterTheBotTookTheRequestTheAccountShowsWaitingUntilItsRankChanges()
	{
		requests.sending(MAIN);
		requests.sent(MAIN, "Hero");

		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Legend", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void onceTheRankChangedTheWaitingStateDoesNotComeBackWhenTheOldRankIsReadAgain()
	{
		requests.sent(MAIN, "Hero");
		requests.progressOf(MAIN, "Legend", BotRankUpRequest.NOT_SAID);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void aFailedRequestBringsTheButtonBack()
	{
		requests.sending(MAIN);
		requests.failed(MAIN);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void anAltDoesNotSeeTheRequestOfTheMainAccount()
	{
		requests.sent(MAIN, "Hero");

		assertEquals(RankUp.Progress.ASK, requests.progressOf(ALT, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void aRequestSentWithoutAKnownRankKeepsWaitingWhateverRankIsReadNext()
	{
		requests.sent(MAIN, null);

		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Legend", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void aRequestWaitingForHalfAnHourWithNoRankChangeLetsTheMemberAskAgain()
	{
		requests.sent(MAIN, "Hero");

		now.addAndGet(HALF_AN_HOUR - 1);
		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
		now.addAndGet(1);
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void aRequestSentWithoutAKnownRankAlsoLetsTheMemberAskAgainAfterHalfAnHour()
	{
		requests.sent(MAIN, null);

		now.addAndGet(HALF_AN_HOUR);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void theBotSayingARequestIsOpenShowsWaitingOnAClientThatNeverSentIt()
	{
		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero", botSays(BotRankUpRequest.Status.OPEN)));
	}

	@Test
	public void theBotSayingARequestIsOpenKeepsItWaitingPastHalfAnHour()
	{
		requests.sent(MAIN, "Hero");

		now.addAndGet(HALF_AN_HOUR);

		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero", botSays(BotRankUpRequest.Status.OPEN)));
	}

	@Test
	public void theBotSayingTheRequestIsClosedBringsTheButtonBackAtOnce()
	{
		requests.sent(MAIN, "Hero");
		now.addAndGet(1_000);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", botSays(BotRankUpRequest.Status.CLOSED)));
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", BotRankUpRequest.NOT_SAID));
	}

	@Test
	public void aClosedAnswerAskedForBeforeTheRequestWasSentKeepsTheRequestWaiting()
	{
		BotRankUpRequest askedBeforeTheSend = botSays(BotRankUpRequest.Status.CLOSED);
		now.addAndGet(1_000);
		requests.sending(MAIN);
		requests.sent(MAIN, "Hero");

		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero", askedBeforeTheSend));
	}

	@Test
	public void aClosedAnswerAskedForBeforeTheRequestWasSentStillLetsTheMemberAskAgainAfterHalfAnHour()
	{
		BotRankUpRequest askedBeforeTheSend = botSays(BotRankUpRequest.Status.CLOSED);
		now.addAndGet(1_000);
		requests.sent(MAIN, "Hero");

		now.addAndGet(HALF_AN_HOUR);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero", askedBeforeTheSend));
	}

	@Test
	public void whileTheRequestIsGoingOutTheAccountShowsSendingWhateverTheBotSays()
	{
		requests.sending(MAIN);

		assertEquals(RankUp.Progress.SENDING, requests.progressOf(MAIN, "Hero", botSays(BotRankUpRequest.Status.OPEN)));
		assertEquals(RankUp.Progress.SENDING, requests.progressOf(MAIN, "Hero", botSays(BotRankUpRequest.Status.CLOSED)));
	}

	private BotRankUpRequest botSays(BotRankUpRequest.Status status)
	{
		return new BotRankUpRequest(status, now.get());
	}
}
