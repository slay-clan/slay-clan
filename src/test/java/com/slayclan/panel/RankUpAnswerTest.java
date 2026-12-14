package com.slayclan.panel;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RankUpAnswerTest
{
	@Test
	public void aRefusalSayingTheRequestIsStillWaitingForStaffCountsAsARequestAlreadyWaiting()
	{
		assertTrue(RankUpAnswer.refused("Your rank-up request is still waiting for staff in #request-to-rankup.").isRequestAlreadyWaiting());
	}

	@Test
	public void aRefusalAboutMissingPointsIsNotARequestAlreadyWaiting()
	{
		assertFalse(RankUpAnswer.refused("You have 1400 points and Legend needs 1500, so 100 to go.").isRequestAlreadyWaiting());
	}

	@Test
	public void aRequestSentToStaffIsNotARequestAlreadyWaiting()
	{
		assertFalse(RankUpAnswer.sent("Your rank-up request to Legend was sent to staff.").isRequestAlreadyWaiting());
	}
}
