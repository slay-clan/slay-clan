package com.slayclan.panel;

final class PanelText
{
	static final String SEPARATOR = " · ";

	private PanelText()
	{
	}

	/** A missing text reads as an empty one, so a field an older bot leaves out never needs its own check. */
	static String trimmed(String text)
	{
		return text == null ? "" : text.trim();
	}
}
