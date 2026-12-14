package com.slayclan.discord;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BotReplyTest
{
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
