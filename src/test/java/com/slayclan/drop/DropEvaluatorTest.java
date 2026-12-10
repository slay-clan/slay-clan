package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;
import com.slayclan.notsent.NotSentReason;
import java.util.List;
import static com.slayclan.drop.DropTasks.countingSingleStackables;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class DropEvaluatorTest
{
	private final DropEvaluator evaluator = new DropEvaluator();

	@Test
	public void awardsPointsRoundedToNearestStep()
	{
		List<ValuableDrop> drops = drops(List.of(single("Dragon warhammer", 452_312)), dropTask());

		assertEquals(1, drops.size());
		assertEquals("Dragon warhammer", drops.get(0).getItemName());
		assertEquals(452_312, drops.get(0).getValue());
		assertEquals(45, drops.get(0).getPoints());
	}

	@Test
	public void roundsMillionsLikeTheClan()
	{
		TaskDefinition task = dropTask();
		task.setMinValue(1_000_000);
		task.setValuePerPoint(1_000_000);

		List<ValuableDrop> drops = drops(List.of(
			single("Four point four", 4_400_000),
			single("Four point five", 4_500_000),
			single("Four point eight", 4_800_000)), task);

		assertEquals(4, drops.get(0).getPoints());
		assertEquals(5, drops.get(1).getPoints());
		assertEquals(5, drops.get(2).getPoints());
	}

	@Test
	public void includesDropExactlyAtMinimumValue()
	{
		List<ValuableDrop> drops = drops(List.of(single("Rune platebody", 10_000)), dropTask());

		assertEquals(1, drops.get(0).getPoints());
	}

	@Test
	public void skipsDropBelowMinimumValue()
	{
		assertTrue(drops(List.of(single("Rune med helm", 9_999)), dropTask()).isEmpty());
	}

	@Test
	public void skipsStackableItemsRegardlessOfValue()
	{
		List<PricedItem> items = List.of(
			new PricedItem("Coins", 500_000, 1, true),
			new PricedItem("Dragon bones", 50, 2_500, true),
			new PricedItem("Zulrah's scales", 1, 50_000, true));

		assertTrue(drops(items, dropTask()).isEmpty());
	}

	@Test
	public void valuableStackableItemIsReportedAsLeftOutBecauseStackablesDoNotCount()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(new PricedItem("Venator shard", 1, 14_882_505, true)), dropTask());

		assertEquals(List.of(new SkippedDrop("Venator shard", 14_882_505, NotSentReason.STACKABLE)), judgement.getSkipped());
		assertEquals("stackable items do not count", judgement.getSkipped().get(0).logReason());
	}

	@Test
	public void stackWorthTheMinimumOnlyAsAWholeIsNotReportedAsLeftOut()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(new PricedItem("Death rune", 5_000, 200, true)), dropTask());

		assertTrue(judgement.getSkipped().isEmpty());
	}

	@Test
	public void singleVenatorShardIsPostedWhenTheClanCountsSingleStackables()
	{
		List<ValuableDrop> drops = drops(List.of(stack("Venator shard", 1, 14_882_505)), countingSingleStackables(dropTask()));

		assertEquals(List.of(new ValuableDrop("Venator shard", 1, 14_882_505, 1488)), drops);
	}

	@Test
	public void singleStackableWorthExactlyTheMinimumIsPostedWhenTheClanCountsSingleStackables()
	{
		assertEquals(1, drops(List.of(stack("Venator shard", 1, 10_000)), countingSingleStackables(dropTask())).size());
	}

	@Test
	public void singleVenatorShardStaysUnpostedWhileTheClanDoesNotCountSingleStackables()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(stack("Venator shard", 1, 14_882_505)), dropTask());

		assertTrue(judgement.getDrops().isEmpty());
		assertEquals(List.of(new SkippedDrop("Venator shard", 14_882_505, NotSentReason.STACKABLE)), judgement.getSkipped());
	}

	@Test
	public void pileOfStackablesIsNotPostedAndShowsAsMoreThanOneWhenTheClanCountsSingleStackables()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(stack("Venator shard", 2, 14_882_505)), countingSingleStackables(dropTask()));

		assertTrue(judgement.getDrops().isEmpty());
		assertEquals(List.of(new SkippedDrop("Venator shard", 29_765_010, NotSentReason.STACKABLE_PILE)), judgement.getSkipped());
	}

	@Test
	public void twoSingleStacksOfTheSameStackableAreLeftOutAsOnePileWhenTheClanCountsSingleStackables()
	{
		PricedItem oneShard = stack("Venator shard", 1, 14_882_505);

		DropJudgement judgement = evaluator.evaluate(List.of(oneShard, oneShard), countingSingleStackables(dropTask()));

		assertEquals(new DropJudgement(List.of(), List.of(new SkippedDrop("Venator shard", 29_765_010, NotSentReason.STACKABLE_PILE))), judgement);
	}

	@Test
	public void twoSingleStackablesSharingANameButNotAPriceArePostedAsTwoDropsWhenTheClanCountsSingleStackables()
	{
		List<PricedItem> differentItemsOfOneName = List.of(stack("Mysterious shard", 1, 14_882_505), stack("Mysterious shard", 1, 2_000_000));

		assertEquals(2, drops(differentItemsOfOneName, countingSingleStackables(dropTask())).size());
	}

	@Test
	public void pileLeftOutWhileSingleStackablesCountIsLoggedAsOnlyASingleOneCounting()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(stack("Venator shard", 2, 14_882_505)), countingSingleStackables(dropTask()));

		assertEquals("only a single stackable item counts", judgement.getSkipped().get(0).logReason());
	}

	@Test
	public void pileIsPostedAsAWholeStackWhenTheClanCountsEveryStackable()
	{
		TaskDefinition task = countingSingleStackables(dropTask());
		task.setIncludeStackable(true);

		List<ValuableDrop> drops = drops(List.of(stack("Zulrah's scales", 500, 150)), task);

		assertEquals(List.of(new ValuableDrop("Zulrah's scales", 500, 75_000, 8)), drops);
	}

	@Test
	public void singleStackableBelowTheMinimumIsNeitherPostedNorShownAsNotSent()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(stack("Zulrah's scales", 1, 9_999)), countingSingleStackables(dropTask()));

		assertEquals(new DropJudgement(List.of(), List.of()), judgement);
	}

	@Test
	public void valuableItemIsReportedAsLeftOutWhenTheTaskSetsNoValuePerPoint()
	{
		TaskDefinition task = dropTask();
		task.setValuePerPoint(0);

		DropJudgement judgement = evaluator.evaluate(List.of(single("Dragon warhammer", 452_312)), task);

		assertEquals(List.of(new SkippedDrop("Dragon warhammer", 452_312, NotSentReason.NO_DROP_POINTS)), judgement.getSkipped());
		assertEquals("the DROP task sets no valuePerPoint", judgement.getSkipped().get(0).logReason());
	}

	@Test
	public void postedDropIsNotReportedAsLeftOut()
	{
		DropJudgement judgement = evaluator.evaluate(List.of(single("Dragon warhammer", 452_312)), dropTask());

		assertTrue(judgement.getSkipped().isEmpty());
	}

	@Test
	public void countsWholeStackWhenStackablesAreIncluded()
	{
		TaskDefinition task = dropTask();
		task.setIncludeStackable(true);

		List<ValuableDrop> drops = drops(List.of(new PricedItem("Zulrah's scales", 500, 150, true)), task);

		assertEquals(1, drops.size());
		assertEquals(500, drops.get(0).getQuantity());
		assertEquals(75_000, drops.get(0).getValue());
		assertEquals(8, drops.get(0).getPoints());
	}

	@Test
	public void skipsIncludedStackBelowMinimumValue()
	{
		TaskDefinition task = dropTask();
		task.setIncludeStackable(true);

		assertTrue(drops(List.of(new PricedItem("Coins", 9_999, 1, true)), task).isEmpty());
	}

	@Test
	public void handlesStackValuesBeyondIntRange()
	{
		TaskDefinition task = dropTask();
		task.setIncludeStackable(true);

		List<ValuableDrop> drops = drops(List.of(new PricedItem("Coins", 2_000_000_000, 2, true)), task);

		assertEquals(4_000_000_000L, drops.get(0).getValue());
	}

	@Test
	public void countsEachUnstackableCopySeparately()
	{
		List<ValuableDrop> drops = drops(List.of(new PricedItem("Rune platebody", 2, 38_000, false)), dropTask());

		assertEquals(2, drops.size());
		assertEquals(38_000, drops.get(0).getValue());
		assertEquals(4, drops.get(1).getPoints());
	}

	@Test
	public void evaluatesEachItemSeparately()
	{
		List<ValuableDrop> drops = drops(List.of(
			single("Dragon warhammer", 452_312),
			single("Bones", 100),
			single("Rune platebody", 38_000)), dropTask());

		assertEquals(2, drops.size());
		assertEquals(4, drops.get(1).getPoints());
	}

	@Test
	public void skipsUntradeableItemsWorthNothing()
	{
		assertTrue(drops(List.of(single("Clue scroll (elite)", 0)), dropTask()).isEmpty());
	}

	@Test
	public void ignoresTaskWithoutValuePerPoint()
	{
		TaskDefinition task = dropTask();
		task.setValuePerPoint(0);

		assertTrue(drops(List.of(single("Dragon warhammer", 452_312)), task).isEmpty());
	}

	@Test
	public void handlesPricesBeyondIntRange()
	{
		List<ValuableDrop> drops = drops(List.of(single("Twisted bow", 3_000_000_000L)), dropTask());

		assertEquals(300_000, drops.get(0).getPoints());
	}

	private List<ValuableDrop> drops(List<PricedItem> items, TaskDefinition task)
	{
		return evaluator.evaluate(items, task).getDrops();
	}

	private static PricedItem single(String name, long price)
	{
		return new PricedItem(name, 1, price, false);
	}

	private static PricedItem stack(String name, int quantity, long unitPrice)
	{
		return new PricedItem(name, quantity, unitPrice, true);
	}


	private static TaskDefinition dropTask()
	{
		TaskDefinition task = new TaskDefinition();
		task.setId("drops");
		task.setName("Valuable drop");
		task.setTrigger("DROP");
		task.setTier("Repeatable");
		task.setMinValue(10_000);
		task.setValuePerPoint(10_000);
		return task;
	}
}
