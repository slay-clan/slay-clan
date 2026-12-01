package com.slayclan.drop;

import com.slayclan.task.Names;
import java.util.List;
import java.util.OptionalInt;
import net.runelite.http.api.item.ItemPrice;

public final class FinishedItemLookup
{
	private FinishedItemLookup()
	{
	}

	/**
	 * The item named exactly {@code name}, ignoring case and apostrophes, among RuneLite's search results, which
	 * also hold every item whose name only contains it. The lowest id wins, so the choice never depends on the
	 * order of the results.
	 */
	public static OptionalInt idOf(String name, List<ItemPrice> found)
	{
		return found.stream()
			.filter(item -> Names.same(item.getName(), name))
			.mapToInt(ItemPrice::getId)
			.min();
	}
}
