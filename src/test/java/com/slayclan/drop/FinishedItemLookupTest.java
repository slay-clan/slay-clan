package com.slayclan.drop;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.runelite.http.api.item.ItemPrice;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class FinishedItemLookupTest
{
	private final List<ItemPrice> tradeable = new ArrayList<>();
	private int searches;
	private final FinishedItemLookup lookup = new FinishedItemLookup(runeLiteSearch());

	@Test
	public void finishedItemIsFoundByItsWholeNameIgnoringCaseAndApostrophes()
	{
		tradeable.addAll(List.of(price(27_275, "Tumeken's shadow (uncharged)"), price(27_277, "Tumekens shadow")));

		assertEquals(OptionalInt.of(27_277), lookup.idOf("tumeken's Shadow"));
	}

	@Test
	public void anItemWhoseNameOnlyContainsTheFinishedItemIsNotIt()
	{
		tradeable.add(price(28_307, "Ultor ring (i)"));

		assertEquals(OptionalInt.empty(), lookup.idOf("Ultor ring"));
	}

	@Test
	public void theLowestIdIsTakenWhenSeveralItemsShareTheName()
	{
		tradeable.addAll(List.of(price(29_796, "Noxious halberd"), price(29_794, "Noxious halberd")));

		assertEquals(OptionalInt.of(29_794), lookup.idOf("Noxious halberd"));
	}

	@Test
	public void finishedItemWrittenWithoutItsApostropheIsFoundAmongRuneLitesItems()
	{
		tradeable.add(price(27_277, "Tumeken's shadow"));

		assertEquals(OptionalInt.of(27_277), lookup.idOf("Tumekens shadow"));
	}

	@Test
	public void finishedItemWrittenWithSpacesAroundItIsFoundAmongRuneLitesItems()
	{
		tradeable.add(price(29_796, "Noxious halberd"));

		assertEquals(OptionalInt.of(29_796), lookup.idOf(" Noxious halberd "));
	}

	@Test
	public void runeLitesItemsAreGoneThroughOnceHoweverManyPiecesArePriced()
	{
		tradeable.addAll(List.of(price(29_796, "Noxious halberd"), price(27_277, "Tumeken's shadow")));

		lookup.idOf("Noxious halberd");
		lookup.idOf("Tumekens shadow");

		assertEquals(1, searches);
	}

	@Test
	public void aPiecePricedBeforeRuneLiteHasLoadedItsItemsIsFoundOnceTheyAreThere()
	{
		lookup.idOf("Noxious halberd");
		tradeable.add(price(29_796, "Noxious halberd"));

		assertEquals(OptionalInt.of(29_796), lookup.idOf("Noxious halberd"));
	}

	// ItemManager.search keeps every item whose lower-cased name contains the lower-cased term, nothing more
	private Function<String, List<ItemPrice>> runeLiteSearch()
	{
		return term ->
		{
			searches++;
			return tradeable.stream()
				.filter(item -> item.getName().toLowerCase().contains(term.toLowerCase()))
				.collect(Collectors.toList());
		};
	}

	private static ItemPrice price(int id, String name)
	{
		ItemPrice price = new ItemPrice();
		price.setId(id);
		price.setName(name);
		return price;
	}
}
