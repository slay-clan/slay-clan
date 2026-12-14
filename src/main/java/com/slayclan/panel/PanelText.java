package com.slayclan.panel;

final class PanelText
{
	static final String SEPARATOR = " · ";

	private PanelText()
	{
	}

	/** A member name as shown to people; the sheet keeps it as typed. */
	static String displayName(String name)
	{
		String trimmed = trimmed(name);
		return trimmed.isEmpty() ? trimmed : Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
	}

	/** A missing text reads as an empty one, so a field an older bot leaves out never needs its own check. */
	static String trimmed(String text)
	{
		return text == null ? "" : text.trim();
	}
}
