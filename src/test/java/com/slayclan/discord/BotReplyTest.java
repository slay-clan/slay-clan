package com.slayclan.discord;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BotReplyTest
{
	@Test
	public void aPbUnderTheMinimumOrNotFasterIsHiddenFromTheMemberByDefault()
	{
		BotReply reply = BotReply.tooSlowForTheBoard("Personal best 1:00.00 at Zulrah not sent to the board: under the minimum.");

		assertTrue(reply.isPbTooSlowForTheBoard(PostKind.PB));
	}

	@Test
	public void aPbTooSlowForTheBoardIsNeverSentAgain()
	{
		BotReply reply = BotReply.tooSlowForTheBoard("Not sent to the board.");

		assertTrue(reply.isDelivered());
		assertTrue(reply.isRecorded());
	}

	@Test
	public void aClanTaskNotSentForReviewIsNeverHiddenFromTheMember()
	{
		BotReply reply = BotReply.tooSlowForTheBoard("Clan task Any raid (Easy) not sent for review: you cannot get points for this task right now.");

		assertFalse(reply.isPbTooSlowForTheBoard(PostKind.TASK));
	}

	@Test
	public void aRefusedPbIsNeverHiddenBecauseTheMemberMustActOnIt()
	{
		BotReply reply = BotReply.refused("Not sent: the screenshot is missing.", "the screenshot is missing.");

		assertFalse(reply.isPbTooSlowForTheBoard(PostKind.PB));
	}

	@Test
	public void aPbTheBotRecordedIsNeverHiddenFromTheMember()
	{
		assertFalse(BotReply.recorded("Recorded.").isPbTooSlowForTheBoard(PostKind.PB));
	}
}
