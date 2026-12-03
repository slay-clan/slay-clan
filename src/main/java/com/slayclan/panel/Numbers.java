package com.slayclan.panel;

import java.math.BigDecimal;
import java.util.Locale;

public final class Numbers
{
	private static final double COMPACT_FROM = 100_000;
	private static final double MILLION = 1_000_000;
	private static final double BILLION = 1_000_000_000;

	private Numbers()
	{
	}

	public static String whole(double value)
	{
		return String.format(Locale.US, "%,d", Math.round(value));
	}

	/** How far along a bar is, never under empty or over full. */
	public static double fraction(double have, double need)
	{
		return need <= 0 ? 0 : Math.max(0, Math.min(1, have / need));
	}

	/**
	 * Like "312k" or "1.33m" from 100,000 on. Cut off, never rounded up, so a gain just under a goal is not
	 * shown as the goal.
	 */
	public static String compact(double value)
	{
		if (value < COMPACT_FROM)
		{
			return whole(value);
		}
		if (value < MILLION)
		{
			return (long) (value / 1_000) + "k";
		}
		if (value >= BILLION)
		{
			return shortened(value, BILLION, "b");
		}
		return shortened(value, MILLION, "m");
	}

	private static String shortened(double value, double unitSize, String unit)
	{
		long hundredths = (long) (value / (unitSize / 100));
		return BigDecimal.valueOf(hundredths, 2).stripTrailingZeros().toPlainString() + unit;
	}
}
