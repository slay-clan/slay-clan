package com.slayclan.panel;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RankUpAnswer
{
	// The bot sends no status for this refusal, so it is told apart by its wording
	private static final String ALREADY_WAITING = "Your rank-up request is still waiting for staff";

	static final RankUpAnswer UNREACHABLE = refused("The clan bot could not be reached, try again later.");

	// The bot may well have taken the request, so the chat does not claim it could not be reached
	static final RankUpAnswer TIMED_OUT = new RankUpAnswer(false, false, true,
		"The clan bot is slow to answer, the panel shows if your rank-up request went through.");

	// A bot from before rank-up requests answers 404, so the panel falls back to the clan's rank up channel
	static final RankUpAnswer WITHOUT_RANK_UP_REQUESTS = new RankUpAnswer(true, false, false, "");

	boolean fromABotWithoutRankUpRequests;
	boolean sent;
	boolean timedOut;
	String message;

	boolean isRequestAlreadyWaiting()
	{
		return !sent && message.startsWith(ALREADY_WAITING);
	}

	static RankUpAnswer sent(String message)
	{
		return new RankUpAnswer(false, true, false, message);
	}

	static RankUpAnswer refused(String message)
	{
		return new RankUpAnswer(false, false, false, message);
	}
}
