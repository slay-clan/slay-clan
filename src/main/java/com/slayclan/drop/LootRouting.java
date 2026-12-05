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
	List<ValuableDrop> drops;
	/** Items worth the minimum that no DROP task posts, once each even when several tasks left them out. */
	List<SkippedDrop> leftOut;

	public LootRouting(List<DropJudgement> judgements, List<LootMatch> lootMatches)
	{
		this.judgements = judgements;
		this.lootMatches = lootMatches;
		this.drops = judgements.stream()
			.flatMap(judgement -> judgement.getDrops().stream())
			.collect(Collectors.toList());
		this.leftOut = notPostedByAnyTask(judgements, Set.copyOf(itemNames(drops)));
	}

	private static List<SkippedDrop> notPostedByAnyTask(List<DropJudgement> judgements, Set<String> postedItems)
	{
		return judgements.stream()
			.flatMap(judgement -> judgement.getSkipped().stream())
			.filter(skipped -> !postedItems.contains(skipped.getItemName()))
			.distinct()
			.collect(Collectors.toList());
	}

	private static List<String> itemNames(List<ValuableDrop> drops)
	{
		return drops.stream().map(ValuableDrop::getItemName).collect(Collectors.toList());
	}

	public List<NotSentPost> leftOutAsNotSent()
	{
		return leftOut.stream().map(SkippedDrop::asNotSent).collect(Collectors.toList());
	}

	public List<String> dropItems()
	{
		return itemNames(drops);
	}

	public List<LootTaskMatch> lootTasksAsNotSent()
	{
		return lootMatches.stream().map(LootMatch::asNotSent).collect(Collectors.toList());
	}
}
