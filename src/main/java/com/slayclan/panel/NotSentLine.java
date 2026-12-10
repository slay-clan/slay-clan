package com.slayclan.panel;

import com.slayclan.notsent.NotSentPost;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lombok.Value;

@Value
class NotSentLine
{
	private static final DateTimeFormatter CLOCK_TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

	String what;
	String reason;
	/** The time for a post skipped today, the date for an earlier day, empty when the time is not known. */
	String when;

	static NotSentLine of(NotSentPost post, Instant now, ZoneId zone)
	{
		return new NotSentLine(post.getWhat(), post.getReason().getMemberText(), whenText(post.getAt(), now, zone));
	}

	private static String whenText(Instant at, Instant now, ZoneId zone)
	{
		if (at == null)
		{
			return "";
		}
		ZonedDateTime skipped = at.atZone(zone);
		return (skippedToday(skipped, now, zone) ? CLOCK_TIME : DAY).format(skipped);
	}

	private static boolean skippedToday(ZonedDateTime skipped, Instant now, ZoneId zone)
	{
		return now != null && skipped.toLocalDate().equals(now.atZone(zone).toLocalDate());
	}
}
