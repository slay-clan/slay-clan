package com.slayclan.drop;

import com.slayclan.config.RemoteConfig;
import com.slayclan.config.TaskDefinition;
import com.slayclan.task.LootTaskEvaluator;
import com.slayclan.task.TaskMatcher;
import com.slayclan.trigger.Triggers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LootRouter
{
	private final TaskMatcher taskMatcher = new TaskMatcher();
	private final LootTaskEvaluator lootTaskEvaluator = new LootTaskEvaluator();
	private final DropEvaluator dropEvaluator = new DropEvaluator();
	private final PieceDropEvaluator pieceDropEvaluator = new PieceDropEvaluator();
	private final ToLongFunction<String> gePriceOfItemNamed;

	public LootRouter(ToLongFunction<String> gePriceOfItemNamed)
	{
		this.gePriceOfItemNamed = gePriceOfItemNamed;
	}

	public boolean judgesLoot(RemoteConfig config)
	{
		return valuesDrops(config) || !taskMatcher.byTrigger(config, Triggers.LOOT).isEmpty();
	}

	public boolean valuesDrops(RemoteConfig config)
	{
		return hasDropTask(config) || !config.getPieceDrops().isEmpty();
	}

	public boolean hasDropTask(RemoteConfig config)
	{
		return !taskMatcher.byTrigger(config, Triggers.DROP).isEmpty();
	}

	/**
	 * @param open whether a one-time LOOT task may still be posted
	 */
	public LootRouting route(RemoteConfig config, String source, List<PricedItem> items, Predicate<TaskDefinition> open)
	{
		List<DropJudgement> judgements = new ArrayList<>(taskMatcher.byTrigger(config, Triggers.DROP).stream()
			.map(task -> dropEvaluator.evaluate(items, task))
			.collect(Collectors.toList()));
		List<TaskDefinition> lootTasks = taskMatcher.byTrigger(config, Triggers.LOOT).stream()
			.filter(open)
			.collect(Collectors.toList());
		List<LootMatch> lootMatches = new ArrayList<>(lootMatches(lootTasks, source, items));

		// An item claimed by an earlier piece entry is never seen by a later one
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
		LootRouting routing = new LootRouting(judgements, lootMatches);
		if (config.neverCountsLootFrom(source))
		{
			log.debug("Ignoring loot from {}: the clan config says this source never counts", source);
			return routing.fromSourceThatNeverCounts();
		}
		return routing;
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
