package com.slayclan.panel;

import lombok.Value;

/** What a panel answer from the bot says about the member's rank-up request, and when that answer was asked for. */
@Value
class BotRankUpRequest
{
	enum Status
	{
		OPEN, CLOSED, NOT_SAID
	}

	private static final String OPEN = "open";
	private static final String CLOSED = "closed";

	static final BotRankUpRequest NOT_SAID = new BotRankUpRequest(Status.NOT_SAID, 0L);

	Status status;
	long askedAtMillis;

	static BotRankUpRequest in(MemberPanel panel, long askedAtMillis)
	{
		Status status = statusIn(panel);
		return status == Status.NOT_SAID ? NOT_SAID : new BotRankUpRequest(status, askedAtMillis);
	}

	static Status statusIn(MemberPanel panel)
	{
		String said = panel == null ? null : panel.getRankUpRequest();
		if (OPEN.equals(said))
		{
			return Status.OPEN;
		}
		return CLOSED.equals(said) ? Status.CLOSED : Status.NOT_SAID;
	}

	/** Empty unless the bot says the request is closed and staff gave a reason. */
	static String rejectReasonIn(MemberPanel panel)
	{
		return statusIn(panel) == Status.CLOSED ? PanelText.trimmed(panel.getRankUpRejectReason()) : "";
	}
}
