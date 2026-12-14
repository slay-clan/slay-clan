package com.slayclan.drop;

import com.slayclan.config.RemoteConfig;
import com.slayclan.config.TaskDefinition;
import com.slayclan.notsent.NotSentPost;
import com.slayclan.notsent.NotSentReason;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import static com.slayclan.drop.DropTasks.countingSingleStackables;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class LootRouterTest
{
	private static final ToLongFunction<String> GE_PRICES = name -> Map.of(
		"Noxious halberd", 30_000_000L,
		"Ultor ring", 150_000_000L).getOrDefault(name, 0L);
	private static final Predicate<TaskDefinition> EVERY_TASK_OPEN = task -> true;

	private final LootRouter router = new LootRouter(GE_PRICES);

	@Test
	public void withoutPieceDropsADropTaskAndALootTaskEachPostTheirOwnItem()
	{
		RemoteConfig config = config(List.of(dropTask(), lootTask("pet", "Pet snakeling")), List.of());

		LootRouting routing = route(config, List.of(priced("Tanzanite fang", 4_200_000), priced("Pet snakeling", 0)));

		assertEquals(List.of("Tanzanite fang"), dropNames(routing));
		assertEquals(List.of("pet:Pet snakeling"), matches(routing));
	}

	@Test
	public void ownGearPickedUpAfterPolishingATarnishedItemIsNotPostedAndShowsAsNotSentBecauseTheSourceNeverCounts()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of());
		config.setIgnoredLootSources(List.of("Tarnished necklace"));

		LootRouting routing = router.route(config, "Tarnished necklace", List.of(priced("Bandos tassets", 12_000_000)), EVERY_TASK_OPEN);

		assertTrue(routing.getDrops().isEmpty());
		assertEquals(List.of(new NotSentPost("Bandos tassets", NotSentReason.SOURCE_NEVER_COUNTS)), routing.leftOutAsNotSent());
	}

	@Test
	public void aStackableInTheSameLootFromASourceThatNeverCountsStillShowsAsNotSentBecauseItIsStackable()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of());
		config.setIgnoredLootSources(List.of("Tarnished necklace"));
		PricedItem oneShard = new PricedItem("Venator shard", 1, 14_882_505, true);

		LootRouting routing = router.route(config, "Tarnished necklace", List.of(oneShard, priced("Bandos tassets", 12_000_000)), EVERY_TASK_OPEN);

		assertEquals(List.of(
			new NotSentPost("Venator shard", NotSentReason.STACKABLE),
			new NotSentPost("Bandos tassets", NotSentReason.SOURCE_NEVER_COUNTS)), routing.leftOutAsNotSent());
	}

	@Test
	public void aLootTaskItemFromASourceThatNeverCountsIsNotPosted()
	{
		RemoteConfig config = config(List.of(lootTask("pet", "Pet snakeling")), List.of());
		config.setIgnoredLootSources(List.of("Tarnished necklace"));

		LootRouting routing = router.route(config, "Tarnished necklace", List.of(priced("Pet snakeling", 0)), EVERY_TASK_OPEN);

		assertTrue(routing.getLootMatches().isEmpty());
	}

	@Test
	public void aValuableDropFromAnotherSourceIsStillPostedWhenSomeSourcesNeverCount()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of());
		config.setIgnoredLootSources(List.of("Tarnished necklace"));

		LootRouting routing = route(config, List.of(priced("Araxyte fang", 40_000_000)));

		assertEquals(List.of("Araxyte fang"), dropNames(routing));
		assertTrue(routing.leftOutAsNotSent().isEmpty());
	}

	@Test
	public void anUnpricedPieceIsPostedAsADropWorthItsShareOfTheFinishedItem()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of(valued("halberd", "Noxious halberd", 3, "Noxious point")));

		LootRouting routing = route(config, List.of(priced("Noxious point", 0)));

		assertEquals(List.of(new ValuableDrop("Noxious point", 1, 10_000_000, 10)), drops(routing));
	}

	@Test
	public void aPricedItemThatAPieceEntryNamesIsPostedOnceByTheDropTask()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of(valued("halberd", "Noxious halberd", 3, "Noxious point")));

		LootRouting routing = route(config, List.of(priced("Noxious point", 12_000_000)));

		assertEquals(List.of(new ValuableDrop("Noxious point", 1, 12_000_000, 12)), drops(routing));
		assertTrue(routing.getLootMatches().isEmpty());
	}

	@Test
	public void aPieceNamedByTwoEntriesIsPricedOnlyByTheFirst()
	{
		RemoteConfig config = config(List.of(), List.of(
			valued("halberd", "Noxious halberd", 3, "Noxious point"),
			valued("ring", "Ultor ring", 1, "Noxious point"),
			fixed("point-task", 25, "Noxious point")));

		LootRouting routing = route(config, List.of(priced("Noxious point", 0)));

		assertEquals(List.of(new ValuableDrop("Noxious point", 1, 10_000_000, 10)), drops(routing));
		assertTrue(routing.getLootMatches().isEmpty());
	}

	@Test
	public void eachCopyOfAPieceDroppedTwiceIsClaimedOnce()
	{
		RemoteConfig config = config(List.of(), List.of(
			valued("halberd", "Noxious halberd", 3, "Noxious point"),
			valued("ring", "Ultor ring", 1, "Noxious point")));

		LootRouting routing = route(config, List.of(priced("Noxious point", 0), priced("Noxious point", 0)));

		assertEquals(List.of(10_000_000L, 10_000_000L), drops(routing).stream().map(ValuableDrop::getValue).collect(Collectors.toList()));
	}

	@Test
	public void twoSingleStacksOfTheSameStackableInOneLootAreJudgedAsOnePile()
	{
		PricedItem oneShard = new PricedItem("Venator shard", 1, 14_882_505, true);

		LootRouting routing = route(config(List.of(countingSingleStackables(dropTask())), List.of()), List.of(oneShard, oneShard));

		assertEquals(List.of(new DropJudgement(List.of(), List.of(new SkippedDrop("Venator shard", 29_765_010, NotSentReason.STACKABLE_PILE)))),
			routing.getJudgements());
	}

	@Test
	public void twoStacksOfTheSameStackableInOneLootArePostedAsTwoDropsWhenTheClanCountsEveryStackable()
	{
		TaskDefinition everyStackableCounts = dropTask();
		everyStackableCounts.setIncludeStackable(true);
		PricedItem scales = new PricedItem("Zulrah's scales", 300, 5_000, true);

		LootRouting routing = route(config(List.of(everyStackableCounts), List.of()), List.of(scales, scales));

		assertEquals(List.of(1_500_000L, 1_500_000L), drops(routing).stream().map(ValuableDrop::getValue).collect(Collectors.toList()));
	}

	@Test
	public void twoStacksOfTheSameStackableInOneLootAreLeftOutOneByOneWhenTheClanCountsNoStackables()
	{
		PricedItem oneShard = new PricedItem("Venator shard", 1, 14_882_505, true);
		SkippedDrop leftOut = new SkippedDrop("Venator shard", 14_882_505, NotSentReason.STACKABLE);

		LootRouting routing = route(config(List.of(dropTask()), List.of()), List.of(oneShard, oneShard));

		assertEquals(List.of(new DropJudgement(List.of(), List.of(leftOut, leftOut))), routing.getJudgements());
	}

	@Test
	public void aRepeatableLootTaskIsPostedOncePerStackOfItsStackableItem()
	{
		RemoteConfig config = config(List.of(countingSingleStackables(dropTask()), lootTask("shard", "Venator shard")), List.of());
		PricedItem oneShard = new PricedItem("Venator shard", 1, 14_882_505, true);

		LootRouting routing = route(config, List.of(oneShard, oneShard));

		assertEquals(List.of("shard:Venator shard", "shard:Venator shard"), matches(routing));
	}

	@Test
	public void aFixedPointsPieceEntryIsPostedOncePerStackOfItsStackablePiece()
	{
		RemoteConfig config = config(List.of(countingSingleStackables(dropTask())), List.of(fixed("vestige", 40, "Ultor vestige")));
		PricedItem onePiece = new PricedItem("Ultor vestige", 1, 0, true);

		LootRouting routing = route(config, List.of(onePiece, onePiece));

		assertEquals(List.of("vestige:Ultor vestige", "vestige:Ultor vestige"), matches(routing));
	}

	@Test
	public void twoStacksOfAStackablePieceAreLeftOutAsPlainStackablesWhenItsEntryCountsNoStackables()
	{
		RemoteConfig config = config(List.of(countingSingleStackables(dropTask())), List.of(valued("halberd", "Noxious halberd", 3, "Noxious point")));
		PricedItem onePiece = new PricedItem("Noxious point", 1, 0, true);
		SkippedDrop leftOut = new SkippedDrop("Noxious point", 10_000_000, NotSentReason.STACKABLE);

		LootRouting routing = route(config, List.of(onePiece, onePiece));

		assertEquals(List.of(leftOut, leftOut), routing.getJudgements().get(1).getSkipped());
	}

	@Test
	public void anUnpricedPieceOfAFixedPointsEntryIsPostedAsThatTaskAndNotAsADrop()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of(fixed("vestige", 40, "Ultor vestige")));

		LootRouting routing = route(config, List.of(priced("Ultor vestige", 0)));

		assertTrue(routing.getJudgements().stream().allMatch(judgement -> judgement.getDrops().isEmpty()));
		assertEquals(List.of("vestige:Ultor vestige"), matches(routing));
	}

	@Test
	public void aPricedItemThatAFixedPointsEntryNamesIsPostedOnlyByTheDropTask()
	{
		RemoteConfig config = config(List.of(dropTask()), List.of(fixed("vestige", 40, "Ultor vestige")));

		LootRouting routing = route(config, List.of(priced("Ultor vestige", 2_000_000)));

		assertEquals(List.of("Ultor vestige"), dropNames(routing));
		assertTrue(routing.getLootMatches().isEmpty());
	}

	@Test
	public void aLootTaskAndAPieceEntryForTheSamePieceGiveATaskPostAndADropPost()
	{
		RemoteConfig config = config(List.of(lootTask("first-vestige", "Ultor vestige")),
			List.of(valued("vestige", "Ultor ring", 1, "Ultor vestige")));

		LootRouting routing = route(config, List.of(priced("Ultor vestige", 0)));

		assertEquals(List.of("first-vestige:Ultor vestige"), matches(routing));
		assertEquals(List.of(new ValuableDrop("Ultor vestige", 1, 150_000_000, 150)), drops(routing));
	}

	@Test
	public void aLootTaskAlreadyPostedOnceIsNotMatchedAgain()
	{
		TaskDefinition pet = lootTask("pet", "Pet snakeling");
		pet.setOnce(true);

		LootRouting routing = router.route(config(List.of(pet), List.of()), "Zulrah", List.of(priced("Pet snakeling", 0)),
			task -> false);

		assertTrue(routing.getLootMatches().isEmpty());
	}

	@Test
	public void lootIsWorthJudgingWhenTheGistHasOnlyPieceDrops()
	{
		assertTrue(router.judgesLoot(config(List.of(), List.of(fixed("vestige", 40, "Ultor vestige")))));
		assertFalse(router.judgesLoot(config(List.of(), List.of())));
	}

	@Test
	public void dropsAreValuedWhenTheGistHasPieceDropsButNoDropTask()
	{
		assertTrue(router.valuesDrops(config(List.of(), List.of(valued("halberd", "Noxious halberd", 3, "Noxious point")))));
		assertFalse(router.valuesDrops(config(List.of(lootTask("pet", "Pet snakeling")), List.of())));
	}

	@Test
	public void aGistWithOnlyPieceDropsHasNoDropTask()
	{
		assertFalse(router.hasDropTask(config(List.of(), List.of(valued("halberd", "Noxious halberd", 3, "Noxious point")))));
	}

	private LootRouting route(RemoteConfig config, List<PricedItem> items)
	{
		return router.route(config, "Araxxor", items, EVERY_TASK_OPEN);
	}

	private static List<ValuableDrop> drops(LootRouting routing)
	{
		return routing.getJudgements().stream().flatMap(judgement -> judgement.getDrops().stream()).collect(Collectors.toList());
	}

	private static List<String> dropNames(LootRouting routing)
	{
		return drops(routing).stream().map(ValuableDrop::getItemName).collect(Collectors.toList());
	}

	private static List<String> matches(LootRouting routing)
	{
		return routing.getLootMatches().stream()
			.map(match -> match.getTask().getId() + ":" + match.getItemName())
			.collect(Collectors.toList());
	}

	private static PricedItem priced(String name, long price)
	{
		return new PricedItem(name, 1, price, false);
	}

	private static RemoteConfig config(List<TaskDefinition> tasks, List<TaskDefinition> pieceDrops)
	{
		RemoteConfig config = new RemoteConfig();
		config.setClanName("SlayClan");
		config.setTasks(new ArrayList<>(tasks));
		config.setPieceDrops(pieceDrops);
		return config;
	}

	private static TaskDefinition dropTask()
	{
		TaskDefinition task = new TaskDefinition();
		task.setId("drops");
		task.setTrigger("DROP");
		task.setMinValue(1_000_000);
		task.setValuePerPoint(1_000_000);
		return task;
	}

	private static TaskDefinition lootTask(String id, String item)
	{
		TaskDefinition task = new TaskDefinition();
		task.setId(id);
		task.setTrigger("LOOT");
		task.setItems(List.of(item));
		return task;
	}

	private static TaskDefinition valued(String id, String finishedItem, int pieces, String item)
	{
		TaskDefinition entry = new TaskDefinition();
		entry.setId(id);
		entry.setItems(List.of(item));
		entry.setValueOf(finishedItem);
		entry.setPieces(pieces);
		entry.setMinValue(1_000_000);
		entry.setValuePerPoint(1_000_000);
		return entry;
	}

	private static TaskDefinition fixed(String id, int points, String item)
	{
		TaskDefinition entry = new TaskDefinition();
		entry.setId(id);
		entry.setName(id);
		entry.setTier("Repeatable");
		entry.setItems(List.of(item));
		entry.setPoints(points);
		return entry;
	}
}
