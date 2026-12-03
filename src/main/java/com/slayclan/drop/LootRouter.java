package com.slayclan.drop;

import com.slayclan.config.RemoteConfig;
import com.slayclan.config.TaskDefinition;
import com.slayclan.task.LootTaskEvaluator;
import com.slayclan.task.TaskMatcher;
import com.slayclan.trigger.Triggers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * Decides what one loot report posts: DROP tasks judge every item at its own price, LOOT tasks match by name, and
 * each piece entry claims the pieces no earlier entry claimed, posting them as drops at their share of the
 * finished item or, with fixed points, as a task.
 */
public class LootRouter
{
	private final TaskMatcher taskMatcher = new TaskMatcher();
	private final LootTaskEvaluator lootTaskEvaluator = new LootTaskEvaluator();
	private final DropEvaluator dropEvaluator = new DropEvaluator();
	private final PieceDropEvaluator pieceDropEvaluator = new PieceDropEvaluator();

	public boolean judgesLoot(RemoteConfig config)
	{
		return valuesDrops(config) || !taskMatcher.byTrigger(config, Triggers.LOOT).isEmpty();
	}

	public boolean valuesDrops(RemoteConfig config)
	{
		return !taskMatcher.byTrigger(config, Triggers.DROP).isEmpty() || !config.getPieceDrops().isEmpty();
	}

	/**
	 * @param open whether a one-time LOOT task may still be posted
	 */
	public LootRouting route(RemoteConfig config, String source, List<PricedItem> reported, Predicate<TaskDefinition> open,
		ToLongFunction<String> gePriceOfItemNamed)
	{
		List<PricedItem> items = withStackablesMerged(reported);
		List<DropJudgement> judgements = new ArrayList<>(taskMatcher.byTrigger(config, Triggers.DROP).stream()
			.map(task -> dropEvaluator.evaluate(items, task))
			.collect(Collectors.toList()));
		List<TaskDefinition> lootTasks = taskMatcher.byTrigger(config, Triggers.LOOT).stream()
			.filter(open)
			.collect(Collectors.toList());
		List<LootMatch> lootMatches = new ArrayList<>(lootMatches(lootTasks, source, items));

		List<PricedItem> unclaimed = new ArrayList<>(items);
		for (TaskDefinition entry : config.getPieceDrops())
		{
			List<PricedItem> pieces = pieceDropEvaluator.piecesOf(unclaimed, source, entry);
			unclaimed.removeIf(item -> pieces.stream().anyMatch(piece -> piece == item));
			if (entry.scoresPiecesByValue())
			{
				judgements.add(pieceDropEvaluator.evaluate(pieces, entry, gePriceOfItemNamed));
			}
			else
			{
				lootMatches.addAll(lootMatches(List.of(entry), source, pieces));
			}
		}
		return new LootRouting(judgements, lootMatches);
	}

	// The Loot Tracker reports one stack per item on the ground, so two drops of the same stackable in one kill arrive
	// as two stacks and would each look like a single
	private static List<PricedItem> withStackablesMerged(List<PricedItem> reported)
	{
		List<PricedItem> merged = new ArrayList<>();
		Map<String, Integer> stackableAt = new HashMap<>();
		for (PricedItem item : reported)
		{
			Integer at = item.isStackable() ? stackableAt.get(item.getName()) : null;
			if (at != null)
			{
				merged.set(at, merged.get(at).withMore(item.getQuantity()));
				continue;
			}
			if (item.isStackable())
			{
				stackableAt.put(item.getName(), merged.size());
			}
			merged.add(item);
		}
		return merged;
	}

	// A one-time task is completed by its first matching item, a repeatable task by every one
	private List<LootMatch> lootMatches(List<TaskDefinition> lootTasks, String source, List<PricedItem> items)
	{
		List<LootMatch> matches = new ArrayList<>();
		for (TaskDefinition task : lootTasks)
		{
			for (PricedItem item : items)
			{
				if (!lootTaskEvaluator.matches(task, source, item.getName()))
				{
					continue;
				}
				matches.add(new LootMatch(task, item.getName()));
				if (task.isOnce())
				{
					break;
				}
			}
		}
		return matches;
	}
}
