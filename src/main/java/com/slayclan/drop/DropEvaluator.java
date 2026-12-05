package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;
import com.slayclan.notsent.NotSentReason;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class DropEvaluator
{
	/**
	 * The drops to post, plus the items worth at least the task's minimum value that the task leaves out, each with
	 * the reason.
	 */
	public DropJudgement evaluate(List<PricedItem> items, TaskDefinition dropTask)
	{
		long minValue = Math.max(1, dropTask.getMinValue());
		List<ValuableDrop> drops = new ArrayList<>();
		List<SkippedDrop> skipped = new ArrayList<>();
		for (PricedItem item : asJudged(items, dropTask))
		{
			Optional<NotSentReason> reasonNotCounted = reasonNotCounted(item, dropTask);
			toDrops(item)
				.filter(drop -> judgedValue(item, drop, dropTask) >= minValue)
				.forEach(drop -> reasonNotCounted.ifPresentOrElse(
					reason -> skipped.add(new SkippedDrop(drop.getItemName(), drop.getValue(), reason)),
					() -> drops.add(withPoints(drop, dropTask.getValuePerPoint()))));
		}
		return new DropJudgement(drops, skipped);
	}

	private static List<PricedItem> asJudged(List<PricedItem> items, TaskDefinition dropTask)
	{
		return onlySingleStackablesCount(dropTask) ? withStackablesMerged(items) : items;
	}

	private static boolean onlySingleStackablesCount(TaskDefinition dropTask)
	{
		return dropTask.isSingleStackableCounts() && !dropTask.isIncludeStackable();
	}

	// The Loot Tracker reports one stack per item on the ground, so two drops of the same stackable in one kill arrive
	// as two stacks and would each look like a single
	private static List<PricedItem> withStackablesMerged(List<PricedItem> reported)
	{
		List<PricedItem> merged = new ArrayList<>();
		Map<List<Object>, Integer> stackableAt = new HashMap<>();
		for (PricedItem item : reported)
		{
			Integer at = item.isStackable() ? stackableAt.get(sameItemKey(item)) : null;
			if (at != null)
			{
				merged.set(at, merged.get(at).withMore(item.getQuantity()));
				continue;
			}
			if (item.isStackable())
			{
				stackableAt.put(sameItemKey(item), merged.size());
			}
			merged.add(item);
		}
		return merged;
	}

	// PricedItem carries no item id, and items sharing a name usually differ in price
	private static List<Object> sameItemKey(PricedItem item)
	{
		return List.of(item.getName(), item.getUnitPrice());
	}

	private static Optional<NotSentReason> reasonNotCounted(PricedItem item, TaskDefinition dropTask)
	{
		if (excludedAsStackable(item, dropTask))
		{
			return Optional.of(dropTask.isSingleStackableCounts() ? NotSentReason.STACKABLE_PILE : NotSentReason.STACKABLE);
		}
		if (dropTask.getValuePerPoint() <= 0)
		{
			return Optional.of(NotSentReason.NO_DROP_POINTS);
		}
		return Optional.empty();
	}

	// Runes and coins from a raid chest add up past the minimum as a stack, so a left-out stack is only worth
	// mentioning when a single unit reaches it
	private static long judgedValue(PricedItem item, ValuableDrop drop, TaskDefinition dropTask)
	{
		return excludedAsStackable(item, dropTask) ? item.getUnitPrice() : drop.getValue();
	}

	private static boolean excludedAsStackable(PricedItem item, TaskDefinition dropTask)
	{
		return item.isStackable() && !dropTask.isIncludeStackable() && !countsAsSingleStackable(item, dropTask);
	}

	private static boolean countsAsSingleStackable(PricedItem item, TaskDefinition dropTask)
	{
		return dropTask.isSingleStackableCounts() && item.getQuantity() == 1;
	}

	private static ValuableDrop withPoints(ValuableDrop drop, long valuePerPoint)
	{
		return new ValuableDrop(drop.getItemName(), drop.getQuantity(), drop.getValue(), roundedPoints(drop.getValue(), valuePerPoint));
	}

	/**
	 * Rounds half up, the way the clan rounds drop values: 4.4M is 4 points, 4.5M and 4.8M are 5.
	 */
	private static long roundedPoints(long value, long valuePerPoint)
	{
		return (value * 2 + valuePerPoint) / (valuePerPoint * 2);
	}

	private static Stream<ValuableDrop> toDrops(PricedItem item)
	{
		if (item.isStackable())
		{
			return Stream.of(new ValuableDrop(item.getName(), item.getQuantity(), item.getUnitPrice() * item.getQuantity(), 0));
		}
		return IntStream.range(0, item.getQuantity())
			.mapToObj(copy -> new ValuableDrop(item.getName(), 1, item.getUnitPrice(), 0));
	}
}
