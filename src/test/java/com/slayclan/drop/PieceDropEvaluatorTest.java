package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PieceDropEvaluatorTest
{
	private static final long HALBERD_PRICE = 30_000_000;
	private static final ToLongFunction<String> GE_PRICES = name -> Map.of("Noxious halberd", HALBERD_PRICE).getOrDefault(name, 0L);

	private final PieceDropEvaluator evaluator = new PieceDropEvaluator();

	@Test
	public void pieceIsPostedAtItsShareOfTheFinishedItemsGePrice()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(unpriced("Noxious point")), halberdPieces(), GE_PRICES);

		assertEquals(List.of(new ValuableDrop("Noxious point", 1, 10_000_000, 10)), judgement.getDrops());
	}

	@Test
	public void everyCopyOfAPieceIsPostedOnItsOwn()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(new PricedItem("Noxious blade", 2, 0, false)), halberdPieces(), GE_PRICES);

		assertEquals(2, judgement.getDrops().size());
	}

	@Test
	public void pieceWorthLessThanTheEntrysMinimumIsNotPosted()
	{
		TaskDefinition entry = halberdPieces();
		entry.setMinValue(20_000_000);

		DropJudgement judgement = evaluator.evaluate(List.of(unpriced("Noxious point")), entry, GE_PRICES);

		assertTrue(judgement.getDrops().isEmpty());
		assertTrue(judgement.getSkipped().isEmpty());
	}

	@Test
	public void pieceOfAFinishedItemWithoutAGePriceIsReportedAsLeftOutWithTheNameToCheck()
	{
		TaskDefinition entry = halberdPieces();
		entry.setValueOf("Noxious halbred");

		DropJudgement judgement = evaluator.evaluate(List.of(unpriced("Noxious point")), entry, GE_PRICES);

		assertTrue(judgement.getDrops().isEmpty());
		assertEquals(List.of(SkippedDrop.withoutGePrice("Noxious point", "Noxious halbred")), judgement.getSkipped());
		assertEquals("valueOf 'Noxious halbred' has no GE price", judgement.getSkipped().get(0).logReason());
	}

	@Test
	public void finishedItemIsNotLookedUpWhenNoPieceDropped()
	{
		ToLongFunction<String> failingPrices = name ->
		{
			throw new AssertionError("looked up " + name);
		};

		DropJudgement judgement = evaluator.evaluate(List.of(), halberdPieces(), failingPrices);

		assertTrue(judgement.getDrops().isEmpty());
	}

	@Test
	public void anItemWithAGePriceIsNeverAPieceEvenWhenTheEntryNamesIt()
	{
		List<PricedItem> pieces = evaluator.piecesOf(
			List.of(new PricedItem("Noxious point", 1, 12_000_000, false)), "Araxxor", halberdPieces());

		assertTrue(pieces.isEmpty());
	}

	@Test
	public void anItemWithoutAGePriceThatTheEntryNamesIsAPiece()
	{
		PricedItem point = unpriced("Noxious point");

		assertEquals(List.of(point), evaluator.piecesOf(List.of(point, unpriced("Araxyte head")), "Araxxor", halberdPieces()));
	}

	@Test
	public void anItemFromASourceTheEntryDoesNotListIsNotAPiece()
	{
		TaskDefinition entry = halberdPieces();
		entry.setSources(List.of("Araxxor"));

		assertTrue(evaluator.piecesOf(List.of(unpriced("Noxious point")), "Zulrah", entry).isEmpty());
	}

	private static PricedItem unpriced(String name)
	{
		return new PricedItem(name, 1, 0, false);
	}

	private static TaskDefinition halberdPieces()
	{
		TaskDefinition entry = new TaskDefinition();
		entry.setId("halberd-pieces");
		entry.setName("Noxious halberd piece");
		entry.setItems(List.of("Noxious point", "Noxious blade", "Noxious pommel"));
		entry.setValueOf("Noxious halberd");
		entry.setPieces(3);
		entry.setMinValue(1_000_000);
		entry.setValuePerPoint(1_000_000);
		return entry;
	}
}
