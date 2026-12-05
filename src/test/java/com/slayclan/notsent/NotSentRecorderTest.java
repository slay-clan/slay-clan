package com.slayclan.notsent;

import com.slayclan.config.TaskDefinition;
import com.slayclan.trigger.PersonalBest;
import com.slayclan.trigger.TimedLine;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import org.junit.Test;

public class NotSentRecorderTest
{
	private static final NotSentPost STACKABLE_SHARD = new NotSentPost("Venator shard", NotSentReason.STACKABLE);
	private static final LootTaskMatch BOW_FOR_RAID_PURPLE = new LootTaskMatch("Twisted bow", "Raid Purple");
	private static final PersonalBest NEW_RECORD = new PersonalBest(TimedLine.Kind.SINGLE, 55, 55, true);
	private static final PersonalBest ORDINARY_KILL = new PersonalBest(TimedLine.Kind.SINGLE, 70, 55, false);

	private final NotSentRecorder recorder = new NotSentRecorder(new NotSentPosts());

	@Test
	public void aSkippedDropShowsWhenNothingBlocksPosting()
	{
		recorder.skippedDrops(PostingBlock.NONE, List.of(STACKABLE_SHARD));

		assertEquals(List.of(STACKABLE_SHARD), recorder.newestFirst());
	}

	@Test
	public void aSkippedDropStillShowsOnAWrongWorld()
	{
		recorder.skippedDrops(PostingBlock.WORLD_TYPE_ONLY, List.of(STACKABLE_SHARD));

		assertEquals(List.of(STACKABLE_SHARD), recorder.newestFirst());
	}

	@Test
	public void aSkippedDropDoesNotShowWhileTheMembersSetupBlocksPosting()
	{
		recorder.skippedDrops(PostingBlock.SETUP, List.of(STACKABLE_SHARD));

		assertEquals(List.of(), recorder.newestFirst());
	}

	@Test
	public void severalStackablesFromOneLootShareOneRowSoOlderRowsStay()
	{
		recorder.tasks(List.of(task("Clan Raid")), NotSentReason.NOT_ALL_CLAN);

		recorder.skippedDrops(PostingBlock.NONE, List.of(stackable("Coins"), stackable("Rune arrow"), stackable("Nature rune"), stackable("Death rune")));

		assertEquals(List.of(stackable("Coins, Rune arrow +2 more"), new NotSentPost("Clan Raid", NotSentReason.NOT_ALL_CLAN)), recorder.newestFirst());
	}

	@Test
	public void dropsFromOneLootSkippedForDifferentReasonsGetARowEach()
	{
		recorder.skippedDrops(PostingBlock.NONE, List.of(stackable("Coins"), new NotSentPost("Noxious point", NotSentReason.NO_GE_PRICE), stackable("Rune arrow")));

		assertEquals(List.of(new NotSentPost("Noxious point", NotSentReason.NO_GE_PRICE), stackable("Coins, Rune arrow")), recorder.newestFirst());
	}

	@Test
	public void severalDropsAndLootTasksFromOneLootOnAWrongWorldShareOneRow()
	{
		recorder.wrongWorldLoot(PostingBlock.WORLD_TYPE_ONLY, List.of("Twisted bow", "Dragon claws"), List.of(new LootTaskMatch("Onyx", "Gem Hunter")));

		assertEquals(List.of(wrongWorld("Twisted bow, Dragon claws +1 more")), recorder.newestFirst());
	}

	@Test
	public void theSameDropSkippedAgainDoesNotRedrawThePanel()
	{
		AtomicInteger redraws = new AtomicInteger();
		recorder.whenChanged(redraws::incrementAndGet);

		recorder.skippedDrops(PostingBlock.NONE, List.of(STACKABLE_SHARD));
		recorder.skippedDrops(PostingBlock.NONE, List.of(STACKABLE_SHARD));

		assertEquals(1, redraws.get());
	}

	@Test
	public void aValuableDropThatIsAlsoALootTaskShowsOnceOnAWrongWorld()
	{
		recorder.wrongWorldLoot(PostingBlock.WORLD_TYPE_ONLY, List.of("Twisted bow"), List.of(BOW_FOR_RAID_PURPLE));

		assertEquals(List.of(wrongWorld("Twisted bow")), recorder.newestFirst());
	}

	@Test
	public void aLootTaskForAnItemThatIsNoValuableDropShowsTheTaskOnAWrongWorld()
	{
		recorder.wrongWorldLoot(PostingBlock.WORLD_TYPE_ONLY, List.of(), List.of(BOW_FOR_RAID_PURPLE));

		assertEquals(List.of(wrongWorld("Raid Purple")), recorder.newestFirst());
	}

	@Test
	public void twoCopiesOfTheSameDropShowAsOneRowOnAWrongWorld()
	{
		recorder.wrongWorldLoot(PostingBlock.WORLD_TYPE_ONLY, List.of("Noxious blade", "Noxious blade"), List.of());

		assertEquals(List.of(wrongWorld("Noxious blade")), recorder.newestFirst());
	}

	@Test
	public void lootBlockedByTheMembersSetupDoesNotShow()
	{
		recorder.wrongWorldLoot(PostingBlock.SETUP, List.of("Twisted bow"), List.of(BOW_FOR_RAID_PURPLE));

		assertEquals(List.of(), recorder.newestFirst());
	}

	@Test
	public void tasksMetOnAWrongWorldShow()
	{
		recorder.wrongWorldTasks(PostingBlock.WORLD_TYPE_ONLY, () -> List.of(task("Any Raid")));

		assertEquals(List.of(wrongWorld("Any Raid")), recorder.newestFirst());
	}

	@Test
	public void theTeamIsNotReadForTasksWhileTheMembersSetupBlocksPosting()
	{
		assertFalse(teamReadForTasks(PostingBlock.SETUP));
		assertEquals(List.of(), recorder.newestFirst());
	}

	@Test
	public void theTeamIsNotReadForTasksWhenNothingBlocksPosting()
	{
		assertFalse(teamReadForTasks(PostingBlock.NONE));
		assertEquals(List.of(), recorder.newestFirst());
	}

	@Test
	public void aNewPersonalBestOnAWrongWorldShowsWithTheBossAndTime()
	{
		recorder.wrongWorldNewRecord(PostingBlock.WORLD_TYPE_ONLY, "Zulrah", List.of(NEW_RECORD));

		assertEquals(List.of(wrongWorld("Zulrah 0:55")), recorder.newestFirst());
	}

	@Test
	public void aNewPersonalBestBlockedByTheMembersSetupDoesNotShow()
	{
		recorder.wrongWorldNewRecord(PostingBlock.SETUP, "Zulrah", List.of(NEW_RECORD));

		assertEquals(List.of(), recorder.newestFirst());
	}

	@Test
	public void anOrdinaryKillTimeNeverShows()
	{
		recorder.newRecord("Zulrah", List.of(ORDINARY_KILL), NotSentReason.NOT_ALL_CLAN);

		assertEquals(List.of(), recorder.newestFirst());
	}

	@Test
	public void aClanOnlyLootTaskShowsWhetherTheTeamHadAnOutsiderOrCouldNotBeRead()
	{
		recorder.lootTaskWithoutClanTeam("Clan Purple", true);
		recorder.lootTaskWithoutClanTeam("Clan Loot", false);

		assertEquals(List.of(new NotSentPost("Clan Loot", NotSentReason.TEAM_UNKNOWN), new NotSentPost("Clan Purple", NotSentReason.NOT_ALL_CLAN)),
			recorder.newestFirst());
	}

	@Test
	public void everyNewRowAndForgettingTheRowsRedrawsThePanel()
	{
		AtomicInteger redraws = new AtomicInteger();
		recorder.whenChanged(redraws::incrementAndGet);

		recorder.tasks(List.of(task("Clan Raid"), task("Clan Raid Duo")), NotSentReason.NOT_ALL_CLAN);
		recorder.forget();

		assertEquals(3, redraws.get());
		assertEquals(List.of(), recorder.newestFirst());
	}

	private boolean teamReadForTasks(PostingBlock block)
	{
		AtomicBoolean teamRead = new AtomicBoolean();
		recorder.wrongWorldTasks(block, () ->
		{
			teamRead.set(true);
			return List.of(task("Any Raid"));
		});
		return teamRead.get();
	}

	private static NotSentPost stackable(String what)
	{
		return new NotSentPost(what, NotSentReason.STACKABLE);
	}

	private static NotSentPost wrongWorld(String what)
	{
		return new NotSentPost(what, NotSentReason.WRONG_WORLD);
	}

	private static TaskDefinition task(String name)
	{
		TaskDefinition task = new TaskDefinition();
		task.setName(name);
		return task;
	}
}
