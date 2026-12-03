package com.slayclan.drop;

import com.slayclan.notsent.LootTaskMatch;
import com.slayclan.notsent.NotSentPost;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Value;

@Value
public class LootRouting
{
	List<DropJudgement> judgements;
	List<LootMatch> lootMatches;

	public List<ValuableDrop> drops()
	{
		return judgements.stream()
			.flatMap(judgement -> judgement.getDrops().stream())
			.collect(Collectors.toList());
	}

	/** Items worth the minimum that no DROP task posts, once each even when several tasks left them out. */
	public List<SkippedDrop> leftOut()
	{
		Set<String> postedItems = Set.copyOf(dropItems());
		return judgements.stream()
			.flatMap(judgement -> judgement.getSkipped().stream())
			.filter(skipped -> !postedItems.contains(skipped.getItemName()))
			.distinct()
			.collect(Collectors.toList());
	}

	public List<NotSentPost> leftOutAsNotSent()
	{
		return leftOut().stream().map(SkippedDrop::asNotSent).collect(Collectors.toList());
	}

	public List<String> dropItems()
	{
		return drops().stream().map(ValuableDrop::getItemName).collect(Collectors.toList());
	}

	public List<LootTaskMatch> lootTasksAsNotSent()
	{
		return lootMatches.stream().map(LootMatch::asNotSent).collect(Collectors.toList());
	}
}
