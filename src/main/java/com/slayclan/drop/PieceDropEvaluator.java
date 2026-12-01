package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;
import com.slayclan.task.LootTaskEvaluator;
import java.util.List;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * A piece is an item without a GE price, exactly the items a DROP task can never post, so a piece entry and the
 * DROP task never judge the same item.
 */
public class PieceDropEvaluator
{
	private final LootTaskEvaluator itemMatcher = new LootTaskEvaluator();
	private final DropEvaluator dropEvaluator = new DropEvaluator();

	public List<PricedItem> piecesOf(List<PricedItem> items, String source, TaskDefinition entry)
	{
		return items.stream()
			.filter(item -> isPieceOf(entry, source, item))
			.collect(Collectors.toList());
	}

	/** Prices each piece at its share of the finished item's GE price and judges it like a DROP task would. */
	public DropJudgement evaluate(List<PricedItem> pieces, TaskDefinition entry, ToLongFunction<String> gePriceOfItemNamed)
	{
		if (pieces.isEmpty())
		{
			return new DropJudgement(List.of(), List.of());
		}
		long finishedPrice = gePriceOfItemNamed.applyAsLong(entry.getValueOf());
		if (finishedPrice <= 0)
		{
			return withoutGePrice(pieces, entry.getValueOf());
		}
		long piecePrice = finishedPrice / entry.getPieces();
		List<PricedItem> priced = pieces.stream()
			.map(piece -> new PricedItem(piece.getName(), piece.getQuantity(), piecePrice, piece.isStackable()))
			.collect(Collectors.toList());
		return dropEvaluator.evaluate(priced, entry);
	}

	private boolean isPieceOf(TaskDefinition entry, String source, PricedItem item)
	{
		return item.getUnitPrice() <= 0 && itemMatcher.matches(entry, source, item.getName());
	}

	private static DropJudgement withoutGePrice(List<PricedItem> pieces, String finishedItem)
	{
		String reason = "valueOf '" + finishedItem + "' has no GE price";
		return new DropJudgement(List.of(), pieces.stream()
			.map(piece -> new SkippedDrop(piece.getName(), 0, reason))
			.collect(Collectors.toList()));
	}
}
