package com.slayclan.panel;

import java.util.ArrayList;
import java.util.List;

final class WiseOldManLine
{
	private WiseOldManLine()
	{
	}

	static String of(MemberPanel.WiseOldMan stats)
	{
		if (stats == null)
		{
			return "";
		}
		List<String> parts = new ArrayList<>();
		addAmount(parts, stats.getEhb(), "EHB");
		addAmount(parts, stats.getEhp(), "EHP");
		return parts.isEmpty() ? "" : "You have " + String.join(" and ", parts);
	}

	private static void addAmount(List<String> parts, Double amount, String unit)
	{
		if (amount != null)
		{
			parts.add(Numbers.whole(Math.floor(amount)) + " " + unit);
		}
	}
}
