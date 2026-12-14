package com.slayclan.panel;

import lombok.Value;

@Value
public class PanelFetch
{
	public enum Outcome
	{
		LOADED,
		/** The bot knows the token but has no numbers for its owner, for the reason it gives. */
		REFUSED,
		/** The bot is a version from before the panel existed. */
		NOT_SUPPORTED,
		TOKEN_REJECTED,
		/** Not reached, busy, broken or answering something unreadable; worth asking again later. */
		UNAVAILABLE
	}

	Outcome outcome;
	MemberPanel panel;
	String reason;

	static PanelFetch loaded(MemberPanel panel)
	{
		return new PanelFetch(Outcome.LOADED, panel, null);
	}

	static PanelFetch refused(String reason)
	{
		return new PanelFetch(Outcome.REFUSED, null, reason);
	}

	static PanelFetch failed(Outcome outcome)
	{
		return new PanelFetch(outcome, null, null);
	}
}
