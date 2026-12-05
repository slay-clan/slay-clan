package com.slayclan.panel;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;

public final class TimeLeft
{
	private static final String UNKNOWN_END = "running";

	private TimeLeft()
	{
	}

	/** Such as "3d 20h" or "5h 12m"; "running" when the bot's end time cannot be read. */
	public static String until(String endsAt, Instant now)
	{
		if (endsAt == null)
		{
			return UNKNOWN_END;
		}
		Duration left;
		try
		{
			left = Duration.between(now, Instant.parse(endsAt));
		}
		catch (DateTimeParseException e)
		{
			return UNKNOWN_END;
		}
		if (left.compareTo(Duration.ZERO) <= 0)
		{
			return "ended";
		}
		if (left.toDays() > 0)
		{
			return left.toDays() + "d " + left.toHoursPart() + "h";
		}
		if (left.toHours() > 0)
		{
			return left.toHours() + "h " + left.toMinutesPart() + "m";
		}
		return left.toMinutes() > 0 ? left.toMinutes() + "m" : "under 1m";
	}
}
