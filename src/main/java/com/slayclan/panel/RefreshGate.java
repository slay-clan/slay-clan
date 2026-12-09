package com.slayclan.panel;

import java.util.function.LongSupplier;

/** When the open panel asks the bot again. The bot allows a member ten reads a minute and rereads its data at most once a minute. */
public class RefreshGate
{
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
		return askedAt == null || passedSince(askedAt);
	}

	public boolean answerWaitPassed()
	{
		return answeredAt == null || passedSince(answeredAt);
	}

	public int secondsUntilNextAsk()
	{
		if (askedAt == null)
		{
			return 0;
		}
		long left = OPEN_PANEL_INTERVAL_MILLIS - (clockMillis.getAsLong() - askedAt);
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

	private boolean passedSince(long moment)
	{
		return clockMillis.getAsLong() - moment >= OPEN_PANEL_INTERVAL_MILLIS;
	}
}
