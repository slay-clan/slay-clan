package com.slayclan.discord;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BotReplyTest
{
	@Test
	public void aPbUnderTheMinimumOrNotFasterIsHiddenFromTheMemberByDefault()
	{
		BotReply reply = BotReply.pbTooSlowForTheBoard("Personal best 1:00.00 at Zulrah not sent to the board: under the minimum.");

		assertTrue(reply.isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbTooSlowForTheBoardIsNeverSentAgain()
	{
		BotReply reply = BotReply.pbTooSlowForTheBoard("Not sent to the board.");

		assertTrue(reply.isDelivered());
		assertTrue(reply.isRecorded());
	}

	@Test
	public void aRefusedPbIsNeverHiddenBecauseTheMemberMustActOnIt()
	{
		BotReply reply = BotReply.refused("Not sent: the screenshot is missing.", "the screenshot is missing.");

		assertFalse(reply.isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbTheBotRecordedIsNeverHiddenFromTheMember()
	{
		assertFalse(BotReply.recorded("Recorded.").isPbTooSlowForTheBoard());
	}

	@Test
	public void aReplyIsNeverKeptOutOfTheChatByThePbAnswersSettingUnlessItAnswersAPb()
	{
		assertFalse(BotReply.recorded("Recorded.").isAnswerToPbPost());
		assertFalse(BotReply.refused("Refused.", null).isAnswerToPbPost());
	}

	@Test
	public void aRefusalOfAPbKeepsItsMessageAndReasonWhenItCanBeKeptOutOfTheChat()
	{
		BotReply reply = BotReply.refused("Not sent.", "the screenshot is missing.").withAnswerToPbPost(true);

		assertTrue(reply.isAnswerToPbPost());
		assertTrue(reply.isRefused());
		assertEquals("Not sent.", reply.getMessage());
		assertEquals("the screenshot is missing.", reply.getReason());
	}

	@Test
	public void aPbTooSlowForTheBoardCanBeKeptOutOfTheChatByThePbAnswersSetting()
	{
		assertTrue(BotReply.pbTooSlowForTheBoard("Not sent to the board.").isAnswerToPbPost());
	}

	@Test
	public void aPostTheBotRecordedWithoutANoteIsSaidInTheNormalChatColour()
	{
		assertTrue(BotReply.recorded("Drop Abyssal whip recorded.").isCalm());
	}

	@Test
	public void aPostWaitingForTheMembersAnswerInDiscordIsSaidInTheNormalChatColour()
	{
		assertTrue(BotReply.recorded("Clan task Tempoross (Easy): answer the bot's question in Discord to finish.").isCalm());
	}

	@Test
	public void aPostHeldUntilTheMemberRanksUpIsSaidInTheNormalChatColour()
	{
		assertTrue(BotReply.recorded("Clan task Tempoross (Easy) held until you rank up, staff will review it then.").isCalm());
	}

	@Test
	public void aRecordedPostThatCarriesANoteAboutTheBoardIsSaidInRed()
	{
		assertFalse(BotReply.recorded("Personal best 1:02 at Zulrah not sent to the board: the time is slower than your stored best.").isCalm());
	}

	@Test
	public void aRecordedTaskThatCarriesANoteAboutTheReviewIsSaidInRed()
	{
		assertFalse(BotReply.recorded("Clan task Tempoross (Easy) not sent for review: it is already approved.").isCalm());
	}

	@Test
	public void aRefusedPostIsSaidInRed()
	{
		assertFalse(BotReply.refused("Not recorded: already completed.", "already completed.").isCalm());
	}

	@Test
	public void aPostThatWasNotDeliveredIsSaidInRed()
	{
		assertFalse(BotReply.undelivered("The clan bot could not be reached.").isCalm());
	}

	@Test
	public void aBlockedPostIsSaidInRed()
	{
		assertFalse(BotReply.blocked(BotReply.Blocker.UNREACHABLE, "The clan bot could not be reached.").isCalm());
	}
}
