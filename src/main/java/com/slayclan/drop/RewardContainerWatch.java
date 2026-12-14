package com.slayclan.drop;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.runelite.api.Item;

/**
 * Only an opened reward container makes new inventory items count, since banks, trades, shops and pickups would
 * otherwise post as drops.
 */
public class RewardContainerWatch
{
	// Covers walking over twenty tiles to the container plus its opening animation. A longer wait costs little, since
	// every click that could bring items in ends the watch first
	static final int WATCH_TICKS = 25;

	private String container;
	private int clickedAt;
	private Map<Integer, Integer> before = Map.of();
	private Map<Integer, Integer> wornBefore = Map.of();

	public void clicked(String container, Item[] inventory, int tick)
	{
		this.container = container;
		clickedAt = tick;
		before = counts(inventory);
	}

	public void clickedSomethingElse()
	{
		container = null;
	}

	public Optional<ContainerReward> inventoryChanged(Item[] inventory, int tick)
	{
		if (!watching(tick))
		{
			container = null;
			return Optional.empty();
		}
		Map<Integer, Integer> after = counts(inventory);
		List<Item> gained = after.entrySet().stream()
			.filter(entry -> entry.getValue() > before.getOrDefault(entry.getKey(), 0))
			.map(entry -> new Item(entry.getKey(), entry.getValue() - before.getOrDefault(entry.getKey(), 0)))
			.collect(Collectors.toList());
		before = after;
		return gained.isEmpty() ? Optional.empty() : Optional.of(new ContainerReward(container, gained));
	}

	private boolean watching(int tick)
	{
		return container != null && tick - clickedAt <= WATCH_TICKS;
	}

	// Wielding from the inventory in the same tick as opening a container brings the old weapon back as a gain
	public List<Integer> takenOff(Item[] worn)
	{
		Map<Integer, Integer> now = counts(worn);
		List<Integer> gone = wornBefore.keySet().stream()
			.filter(id -> !now.containsKey(id))
			.collect(Collectors.toList());
		wornBefore = now;
		return gone;
	}

	public void clear()
	{
		container = null;
		before = Map.of();
		wornBefore = Map.of();
	}

	private static Map<Integer, Integer> counts(Item[] inventory)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		for (Item item : inventory)
		{
			if (item.getId() >= 0)
			{
				counts.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		return counts;
	}
}
