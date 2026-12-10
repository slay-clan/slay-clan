package com.slayclan.panel;

import java.time.Instant;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class TimeLeftTest
{
	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");

	@Test
	public void anEventEndingInDaysShowsDaysAndHours()
	{
		assertEquals("3d 20h", TimeLeft.until("2026-12-02T06:30:00.000Z", NOW));
	}

	@Test
	public void anEventEndingTodayShowsHoursAndMinutes()
	{
		assertEquals("5h 12m", TimeLeft.until("2026-11-28T15:12:40Z", NOW));
		assertEquals("12m", TimeLeft.until("2026-11-28T10:12:00Z", NOW));
		assertEquals("under 1m", TimeLeft.until("2026-11-28T10:00:20Z", NOW));
	}

	@Test
	public void anEventPastItsEndShowsEnded()
	{
		assertEquals("ended", TimeLeft.until("2026-11-28T09:59:00Z", NOW));
	}

	@Test
	public void anEndTimeThatCannotBeReadShowsTheEventAsRunning()
	{
		assertEquals("running", TimeLeft.until("soon", NOW));
		assertEquals("running", TimeLeft.until(null, NOW));
	}
}
