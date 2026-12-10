package com.slayclan.panel;

import java.util.function.Consumer;
import lombok.Value;

final class RankUpRequest
{
	@Value
	static class Replies
	{
		Consumer<String> openLink;
		Consumer<String> say;
		Consumer<String> warn;
	}

	private RankUpRequest()
	{
	}

	static void handle(RankUpAnswer answer, RankUp rankUp, Replies replies)
	{
		if (answer.isSent())
		{
			replies.getSay().accept(answer.getMessage());
		}
		else if (!answer.isFromABotWithoutRankUpRequests())
		{
			replies.getWarn().accept(answer.getMessage());
		}
		else if (rankUp.getFallbackUrl() != null)
		{
			replies.getOpenLink().accept(rankUp.getFallbackUrl());
		}
		else
		{
			replies.getSay().accept(rankUp.getFallbackLine());
		}
	}
}
