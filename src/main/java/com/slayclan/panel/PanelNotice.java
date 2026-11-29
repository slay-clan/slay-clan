package com.slayclan.panel;

import lombok.Value;

@Value
public class PanelNotice
{
	private static final String LOADING = "Loading your clan numbers...";
	private static final String NOT_SUPPORTED = "The clan bot does not support the panel yet.";
	private static final String TOKEN_REJECTED = "The clan bot did not accept your clan token. Run /plugin token in the clan Discord and paste the new token into the plugin settings.";
	private static final String UNREACHED_WITH_NUMBERS = "The clan bot could not be reached. These are the last numbers it gave.";
	private static final String UNREACHED = "The clan bot could not be reached. The panel tries again by itself.";

	String text;
	boolean numbersShown;

	/**
	 * @param latest the bot's latest answer, null before the first one
	 * @param hasNumbers whether an earlier answer left numbers to show
	 */
	public static PanelNotice of(PanelSetup setup, PanelFetch latest, boolean hasNumbers)
	{
		if (!setup.mayAskTheBot())
		{
			return new PanelNotice(setup.getMessage(), false);
		}
		if (latest == null)
		{
			return new PanelNotice(LOADING, false);
		}
		switch (latest.getOutcome())
		{
			case LOADED:
				return new PanelNotice("", true);
			case REFUSED:
				return new PanelNotice(PanelText.trimmed(latest.getReason()), false);
			case NOT_SUPPORTED:
				return new PanelNotice(NOT_SUPPORTED, false);
			case TOKEN_REJECTED:
				return new PanelNotice(TOKEN_REJECTED, false);
			default:
				return new PanelNotice(hasNumbers ? UNREACHED_WITH_NUMBERS : UNREACHED, hasNumbers);
		}
	}
}
