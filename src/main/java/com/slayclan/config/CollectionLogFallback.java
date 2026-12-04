package com.slayclan.config;

import com.slayclan.task.Names;
import java.util.Collection;
import java.util.List;
import lombok.Value;

/**
 * What a new collection log item must not be posted for when the Loot Tracker stays silent about it: items that
 * reach the log without being a drop, such as shop rewards, and content whose loot the Loot Tracker reports long
 * after the log line. Names match like triggers, with a trailing {@code *} wildcard.
 */
@Value
public class CollectionLogFallback
{
	List<String> skipContent;
	List<String> skipItems;

	public static CollectionLogFallback skippingNothing()
	{
		return new CollectionLogFallback(List.of(), List.of());
	}

	/** An item on several log pages is skipped when any one of them is listed: a missed post costs less than a wrong one. */
	public boolean skips(String itemName, Collection<String> logPagesOfItem)
	{
		return listed(skipItems, itemName) || logPagesOfItem.stream().anyMatch(page -> listed(skipContent, page));
	}

	public boolean needsLogPages()
	{
		return !skipContent.isEmpty();
	}

	private static boolean listed(List<String> patterns, String name)
	{
		return patterns.stream().anyMatch(pattern -> Names.matches(pattern, name));
	}
}
