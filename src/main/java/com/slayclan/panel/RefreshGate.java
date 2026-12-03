package com.slayclan.panel;

import java.util.function.LongSupplier;

/**
 * When the panel may ask the bot. The bot allows a member ten reads a minute and reads the clan sheet anew for a
 * Refresh at most every 15 seconds, so pressing it more often than that only returns the same numbers.
 */
public class RefreshGate
{
	static final long REFRESH_WAIT_MILLIS = 15_000;
	static final long OPEN_PANEL_INTERVAL_MILLIS = 60_000;

	private final LongSupplier clockMillis;
	private Long askedAt;
	private Long answeredAt;

	public RefreshGate(LongSupplier clockMillis)
	{
		this.clockMillis = clockMillis;
	}

	/** Whether opening the panel, or keeping it open, should ask the bot. */
	public boolean due()
	{
		return askedAt == null || clockMillis.getAsLong() - askedAt >= OPEN_PANEL_INTERVAL_MILLIS;
	}

	public boolean refreshAllowed()
	{
		return secondsUntilRefresh() == 0;
	}

	public int secondsUntilRefresh()
	{
		if (answeredAt == null)
		{
			return 0;
		}
		long left = REFRESH_WAIT_MILLIS - (clockMillis.getAsLong() - answeredAt);
		return (int) Math.max(0, (left + 999) / 1000);
	}

	public void asked()
	{
		askedAt = clockMillis.getAsLong();
	}

	public void answered()
	{
		answeredAt = clockMillis.getAsLong();
	}

	public void reset()
	{
		askedAt = null;
		answeredAt = null;
	}
}
