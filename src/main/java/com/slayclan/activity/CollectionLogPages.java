package com.slayclan.activity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.StructComposition;

/**
 * The names of the collection log pages each item is listed on, such as "Magic Training Arena", read from the cache
 * like {@link CollectionLogSlots}.
 */
public class CollectionLogPages
{
	// Like the ids in CollectionLogSlots, this one has no name in the API and comes from WikiSync and RuneProfile
	static final int PAGE_NAME_PARAM = 689;

	private final Map<Integer, Set<String>> namesOfId;

	private CollectionLogPages(Map<Integer, Set<String>> namesOfId)
	{
		this.namesOfId = namesOfId;
	}

	public static CollectionLogPages unknown()
	{
		return new CollectionLogPages(Map.of());
	}

	/** Unknown when any part of the log is missing from the cache, so half a log never decides what is skipped. */
	public static CollectionLogPages read(Client client)
	{
		List<Integer> pages = CollectionLogSlots.logPages(client);
		if (pages == null)
		{
			return unknown();
		}
		Map<Integer, Integer> replacements = CollectionLogSlots.replacementIds(client);
		Map<Integer, Set<String>> namesOfId = new HashMap<>();
		for (int page : pages)
		{
			int[] itemIds = CollectionLogSlots.enumValues(client, CollectionLogSlots.structParam(client, page, CollectionLogSlots.PAGE_ITEMS_PARAM));
			String name = pageName(client, page);
			if (isMissingFromCache(itemIds, name))
			{
				return unknown();
			}
			for (int itemId : itemIds)
			{
				namesOfId.computeIfAbsent(itemId, id -> new HashSet<>()).add(name);
				namesOfId.computeIfAbsent(replacements.getOrDefault(itemId, itemId), id -> new HashSet<>()).add(name);
			}
		}
		return new CollectionLogPages(namesOfId);
	}

	private static String pageName(Client client, int page)
	{
		StructComposition struct = client.getStructComposition(page);
		return struct == null ? null : struct.getStringValue(PAGE_NAME_PARAM);
	}

	private static boolean isMissingFromCache(int[] itemIds, String pageName)
	{
		return itemIds == null || pageName == null;
	}

	public Set<String> namesFor(int itemId)
	{
		return namesOfId.getOrDefault(itemId, Set.of());
	}

	public boolean isKnown()
	{
		return !namesOfId.isEmpty();
	}
}
