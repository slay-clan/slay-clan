package com.slayclan.panel;

import com.slayclan.notsent.NotSentPost;
import com.slayclan.notsent.NotSentReason;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class NotSentLineTest
{
	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");

	@Test
	public void aPostSkippedTodayShowsTheClockTime()
	{
		assertEquals("08:05", whenOf("2026-11-28T08:05:00Z", ZoneOffset.UTC));
	}

	@Test
	public void aPostSkippedOnAnEarlierDayShowsTheDate()
	{
		assertEquals("Nov 27", whenOf("2026-11-27T23:59:00Z", ZoneOffset.UTC));
	}

	@Test
	public void todayAndTheDateAreJudgedInTheMembersOwnTimeZone()
	{
		ZoneId stockholm = ZoneId.of("Europe/Stockholm");

		assertEquals("00:30", whenOf("2026-11-27T23:30:00Z", stockholm));
	}

	@Test
	public void aPostWithoutATimeShowsNoWhen()
	{
		assertEquals("", NotSentLine.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE), NOW, ZoneOffset.UTC).getWhen());
	}

	@Test
	public void theLineKeepsTheItemAndTheReasonTheMemberReads()
	{
		NotSentLine line = NotSentLine.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE, NOW), NOW, ZoneOffset.UTC);

		assertEquals("Venator shard", line.getWhat());
		assertEquals("stackable, never counts", line.getReason());
	}

	private static String whenOf(String at, ZoneId zone)
	{
		return NotSentLine.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE, Instant.parse(at)), NOW, zone).getWhen();
	}
}
