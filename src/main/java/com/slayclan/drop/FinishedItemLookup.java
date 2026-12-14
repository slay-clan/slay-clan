package com.slayclan.drop;

import com.slayclan.task.Names;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.runelite.http.api.item.ItemPrice;

/**
 * RuneLite's search is a plain contains, so a name written without the item's apostrophe would find nothing.
 * Every tradeable item is fetched instead and compared the forgiving way. That is a few thousand names, so they
 * are gone through once and remembered.
 */
public final class FinishedItemLookup
{
	private static final String EVERY_TRADEABLE_ITEM = "";

	private final Function<String, List<ItemPrice>> search;
	private Map<String, Integer> lowestIdByName = Map.of();

	public FinishedItemLookup(Function<String, List<ItemPrice>> search)
	{
		this.search = search;
	}

	public OptionalInt idOf(String name)
	{
		Integer id = name == null ? null : lowestIdByName().get(Names.normalize(name));
		return id == null ? OptionalInt.empty() : OptionalInt.of(id);
	}

	// Nothing found means RuneLite has not loaded its items yet, so that answer is not remembered
	private Map<String, Integer> lowestIdByName()
	{
		if (lowestIdByName.isEmpty())
		{
			lowestIdByName = search.apply(EVERY_TRADEABLE_ITEM).stream()
				.filter(item -> item.getName() != null)
				.collect(Collectors.toMap(item -> Names.normalize(item.getName()), ItemPrice::getId, Math::min));
		}
		return lowestIdByName;
	}
}
