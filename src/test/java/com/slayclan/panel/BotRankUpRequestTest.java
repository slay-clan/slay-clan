package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class BotRankUpRequestTest
{
	@Test
	public void aBotSayingTheRequestIsOpenKeepsTheBoxWaiting()
	{
		assertEquals(BotRankUpRequest.Status.OPEN, statusIn("\"rankUpRequest\":\"open\""));
	}

	@Test
	public void aBotSayingTheRequestIsClosedBringsTheAskButtonBack()
	{
		assertEquals(BotRankUpRequest.Status.CLOSED, statusIn("\"rankUpRequest\":\"closed\""));
	}

	@Test
	public void anOlderBotWithoutTheRequestFieldKeepsTheHalfHourWait()
	{
		assertEquals(BotRankUpRequest.Status.NOT_SAID, BotRankUpRequest.statusIn(PanelJson.withRankUp("", null, true)));
	}

	@Test
	public void aRequestValueThePluginDoesNotKnowKeepsTheHalfHourWait()
	{
		assertEquals(BotRankUpRequest.Status.NOT_SAID, statusIn("\"rankUpRequest\":\"pending\""));
		assertEquals(BotRankUpRequest.Status.NOT_SAID, statusIn("\"rankUpRequest\":null"));
	}

	@Test
	public void withoutAPanelAnswerTheHalfHourWaitStillApplies()
	{
		assertEquals(BotRankUpRequest.Status.NOT_SAID, BotRankUpRequest.statusIn(null));
	}

	private static BotRankUpRequest.Status statusIn(String requestFieldsJson)
	{
		return BotRankUpRequest.statusIn(PanelJson.readyWithRankUpRequest(requestFieldsJson));
	}
}
