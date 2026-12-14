package com.slayclan.discord;

import lombok.Value;
import lombok.With;

/**
 * The bot's answer to a post. A delivered post is answered, recorded or refused, and is never sent again as
 * it is; one that was not delivered is kept for retry. A refusal carries the bot's reason, so the caller can
 * tell one that settles the matter from one the member can still put right. The message, when there is one,
 * is shown in the game chat.
 */
@Value
public class BotReply
{
	/**
	 * Why no post can get through until the member fixes a setting or the bot comes back. Every post fails the
	 * same way meanwhile, so a retry round stops at the first one and the chat says it once.
	 */
	public enum Blocker
	{
		TOKEN_REJECTED,
		WRONG_ADDRESS,
		UNREACHABLE
	}

	public enum Verdict
	{
		RECORDED(true),
		PB_TOO_SLOW_FOR_THE_BOARD(true),
		AWAITING_MEMBER(true),
		REFUSED(false),
		UNANSWERED(false);

		private final boolean recorded;

		Verdict(boolean recorded)
		{
			this.recorded = recorded;
		}
	}

	private static final String NOT_SENT = " not sent ";

	boolean delivered;
	String message;
	Blocker blocker;
	Verdict verdict;
	String reason;
	// Set for every delivered answer from the bot to a pb post, refusals included. It does not mean the PB was recorded
	@With
	boolean answerToPbPost;

	public static BotReply recorded(String message)
	{
		return new BotReply(true, message, null, Verdict.RECORDED, null, false);
	}

	public static BotReply pbTooSlowForTheBoard(String message)
	{
		return new BotReply(true, message, null, Verdict.PB_TOO_SLOW_FOR_THE_BOARD, null, true);
	}

	public static BotReply awaitingMember(String message)
	{
		return new BotReply(true, message, null, Verdict.AWAITING_MEMBER, null, false);
	}

	public static BotReply refused(String message, String reason)
	{
		return new BotReply(true, message, null, Verdict.REFUSED, reason, false);
	}

	public static BotReply undelivered(String message)
	{
		return new BotReply(false, message, null, Verdict.UNANSWERED, null, false);
	}

	public static BotReply blocked(Blocker blocker, String message)
	{
		return new BotReply(false, message, blocker, Verdict.UNANSWERED, null, false);
	}

	public boolean isBlocked()
	{
		return blocker != null;
	}

	public boolean isRecorded()
	{
		return verdict.recorded;
	}

	public boolean isCalm()
	{
		return isRecorded() && !carriesANote();
	}

	private boolean carriesANote()
	{
		return message != null && message.contains(NOT_SENT);
	}

	public boolean isRefused()
	{
		return verdict == Verdict.REFUSED;
	}

	// A refusal names what the member has to put right, and an awaiting post needs their answer in Discord
	public boolean asksTheMemberToAct()
	{
		return verdict == Verdict.REFUSED || verdict == Verdict.AWAITING_MEMBER;
	}

	public boolean isPbTooSlowForTheBoard()
	{
		return verdict == Verdict.PB_TOO_SLOW_FOR_THE_BOARD;
	}
}
