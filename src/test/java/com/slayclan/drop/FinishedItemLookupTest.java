package com.slayclan.drop;

import java.util.List;
import java.util.OptionalInt;
import net.runelite.http.api.item.ItemPrice;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class FinishedItemLookupTest
{
	@Test
	public void finishedItemIsFoundByItsWholeNameIgnoringCaseAndApostrophes()
	{
		List<ItemPrice> found = List.of(price(27_275, "Tumeken's shadow (uncharged)"), price(27_277, "Tumekens shadow"));

		assertEquals(OptionalInt.of(27_277), FinishedItemLookup.idOf("tumeken's Shadow", found));
	}

	@Test
	public void anItemWhoseNameOnlyContainsTheFinishedItemIsNotIt()
	{
		List<ItemPrice> found = List.of(price(28_307, "Ultor ring (i)"));

		assertEquals(OptionalInt.empty(), FinishedItemLookup.idOf("Ultor ring", found));
	}

	@Test
	public void theLowestIdIsTakenWhenSeveralItemsShareTheName()
	{
		List<ItemPrice> found = List.of(price(29_796, "Noxious halberd"), price(29_794, "Noxious halberd"));

		assertEquals(OptionalInt.of(29_794), FinishedItemLookup.idOf("Noxious halberd", found));
	}

	private static ItemPrice price(int id, String name)
	{
		ItemPrice price = new ItemPrice();
		price.setId(id);
		price.setName(name);
		return price;
	}
}
