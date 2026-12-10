package com.slayclan.panel;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RankUpAnswer
{
	static final RankUpAnswer UNREACHABLE = refused("The clan bot could not be reached, try again later.");

	// A bot from before rank-up requests answers 404, so the panel falls back to the clan's rank up channel
	static final RankUpAnswer WITHOUT_RANK_UP_REQUESTS = new RankUpAnswer(true, false, "");

	boolean fromABotWithoutRankUpRequests;
	boolean sent;
	String message;

	static RankUpAnswer sent(String message)
	{
		return new RankUpAnswer(false, true, message);
	}

	static RankUpAnswer refused(String message)
	{
		return new RankUpAnswer(false, false, message);
	}
}
