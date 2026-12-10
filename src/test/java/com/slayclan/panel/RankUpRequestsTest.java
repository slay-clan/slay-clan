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
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero"));
	}

	@Test
	public void whileTheRequestIsGoingOutTheAccountShowsSending()
	{
		requests.sending(MAIN);

		assertEquals(RankUp.Progress.SENDING, requests.progressOf(MAIN, "Hero"));
	}

	@Test
	public void afterTheBotTookTheRequestTheAccountShowsWaitingUntilItsRankChanges()
	{
		requests.sending(MAIN);
		requests.sent(MAIN, "Hero");

		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero"));
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Legend"));
	}

	@Test
	public void onceTheRankChangedTheWaitingStateDoesNotComeBackWhenTheOldRankIsReadAgain()
	{
		requests.sent(MAIN, "Hero");
		requests.progressOf(MAIN, "Legend");

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero"));
	}

	@Test
	public void aFailedRequestBringsTheButtonBack()
	{
		requests.sending(MAIN);
		requests.failed(MAIN);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero"));
	}

	@Test
	public void anAltDoesNotSeeTheRequestOfTheMainAccount()
	{
		requests.sent(MAIN, "Hero");

		assertEquals(RankUp.Progress.ASK, requests.progressOf(ALT, "Hero"));
	}

	@Test
	public void aRequestSentWithoutAKnownRankKeepsWaitingWhateverRankIsReadNext()
	{
		requests.sent(MAIN, null);

		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero"));
		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Legend"));
	}

	@Test
	public void aRequestWaitingForHalfAnHourWithNoRankChangeLetsTheMemberAskAgain()
	{
		requests.sent(MAIN, "Hero");

		now.addAndGet(HALF_AN_HOUR - 1);
		assertEquals(RankUp.Progress.WAITING, requests.progressOf(MAIN, "Hero"));
		now.addAndGet(1);
		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero"));
	}

	@Test
	public void aRequestSentWithoutAKnownRankAlsoLetsTheMemberAskAgainAfterHalfAnHour()
	{
		requests.sent(MAIN, null);

		now.addAndGet(HALF_AN_HOUR);

		assertEquals(RankUp.Progress.ASK, requests.progressOf(MAIN, "Hero"));
	}
}
