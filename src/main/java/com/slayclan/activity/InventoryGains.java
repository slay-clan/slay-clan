package com.slayclan.activity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Item;

/**
 * Which item ids grew in the inventory since it was last seen. The first inventory seen is only the starting
 * point, so the items it holds already never count as gained.
 */
public class InventoryGains
{
	private Map<Integer, Integer> previous;

	public List<Integer> gained(Item[] items)
	{
		Map<Integer, Integer> current = countsById(items);
		List<Integer> gained = previous == null ? List.of() : grownSince(previous, current);
		previous = current;
		return gained;
	}

	private static List<Integer> grownSince(Map<Integer, Integer> before, Map<Integer, Integer> now)
	{
		List<Integer> grown = new ArrayList<>();
		now.forEach((id, count) ->
		{
			if (count > before.getOrDefault(id, 0))
			{
				grown.add(id);
			}
		});
		return grown;
	}

	private static Map<Integer, Integer> countsById(Item[] items)
	{
		Map<Integer, Integer> counts = new LinkedHashMap<>();
		for (Item item : items)
		{
			if (item.getId() > 0)
			{
				counts.merge(item.getId(), Math.max(1, item.getQuantity()), Integer::sum);
			}
		}
		return counts;
	}
}
