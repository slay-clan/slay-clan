package com.slayclan.activity;

import java.util.List;
import net.runelite.api.Item;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class InventoryGainsTest
{
	private static final int GRACEFUL_HOOD = 11850;
	private static final int COINS = 995;
	private static final int BONES = 526;

	private final InventoryGains gains = new InventoryGains();

	@Test
	public void firstInventorySeenIsTheStartingPointAndCountsAsNothingGained()
	{
		assertEquals(List.of(), gains.gained(items(new Item(COINS, 100))));
	}

	@Test
	public void itemThatAppearsOrGrowsInTheInventoryCountsAsGained()
	{
		gains.gained(items(new Item(COINS, 100), new Item(-1, 0)));

		List<Integer> gained = gains.gained(items(new Item(COINS, 150), new Item(GRACEFUL_HOOD, 1)));

		assertEquals(List.of(COINS, GRACEFUL_HOOD), gained);
	}

	@Test
	public void itemThatShrinksOrStaysTheSameCountsAsNothingGained()
	{
		gains.gained(items(new Item(COINS, 100), new Item(BONES, 1), new Item(BONES, 1)));

		assertEquals(List.of(), gains.gained(items(new Item(COINS, 50), new Item(BONES, 1), new Item(-1, 0))));
		assertEquals(List.of(BONES), gains.gained(items(new Item(COINS, 50), new Item(BONES, 1), new Item(BONES, 1))));
	}

	private static Item[] items(Item... items)
	{
		return items;
	}
}
