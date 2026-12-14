package com.slayclan.panel;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public final class Numbers
{
	private static final List<Scale> SCALES = List.of(
		new Scale(100_000, 1_000, 0, "k"),
		new Scale(1_000_000, 1_000_000, 2, "m"),
		new Scale(1_000_000_000, 1_000_000_000, 2, "b"));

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
		Scale scale = scaleOf(value);
		return scale == null ? whole(value) : scale.shown(value);
	}

	/** The short form only when it loses no gp, otherwise the whole amount, so it can be traded to the gp. */
	public static String tradeGp(double value)
	{
		Scale scale = scaleOf(value);
		boolean shortFormLosesNothing = scale == null || value % scale.step() == 0;
		return shortFormLosesNothing ? compact(value) : whole(value);
	}

	private static Scale scaleOf(double value)
	{
		Scale found = null;
		for (Scale scale : SCALES)
		{
			if (value >= scale.from)
			{
				found = scale;
			}
		}
		return found;
	}

	private static final class Scale
	{
		private final double from;
		private final double unitSize;
		private final int decimals;
		private final String unit;

		private Scale(double from, double unitSize, int decimals, String unit)
		{
			this.from = from;
			this.unitSize = unitSize;
			this.decimals = decimals;
			this.unit = unit;
		}

		private double step()
		{
			return unitSize / Math.pow(10, decimals);
		}

		private String shown(double value)
		{
			long steps = (long) (value / step());
			return BigDecimal.valueOf(steps, decimals).stripTrailingZeros().toPlainString() + unit;
		}
	}
}
