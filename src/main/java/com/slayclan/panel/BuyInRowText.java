package com.slayclan.panel;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Value;

/** Splits the one text the bot sends per buy-in row into the payer and the amount, which the row shows apart. */
@Value
class BuyInRowText
{
	private static final Pattern GAVE = Pattern.compile("^(.+?) gave .+ (\\S+)$");
	private static final Pattern PASSED_ON = Pattern.compile("^(.+?) passed on (\\S+) in buy-ins to .+$");
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

	/** The whole text when it has a shape this does not know. */
	String payer;
	/** Empty when the text has an unknown shape. */
	String amount;

	static BuyInRowText of(String text)
	{
		for (Pattern shape : new Pattern[] {GAVE, PASSED_ON})
		{
			Matcher match = shape.matcher(text);
			if (match.matches())
			{
				return new BuyInRowText(match.group(1), match.group(2));
			}
		}
		return new BuyInRowText(text, "");
	}

	/** The text with the day it was recorded after it, such as "Muse gave Xalchs 200m · Dec 11"; the text alone when the day is unknown. */
	static String withDay(String text, String recordedAt, ZoneId zone)
	{
		try
		{
			return text + PanelText.SEPARATOR + DAY.format(OffsetDateTime.parse(PanelText.trimmed(recordedAt)).atZoneSameInstant(zone));
		}
		catch (DateTimeParseException unreadable)
		{
			return text;
		}
	}
}
