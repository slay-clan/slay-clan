package com.slayclan.panel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ClosestToDoneTest
{
	@Test
	public void theThreeTasksFurthestAlongShowWithTheFurthestFirst()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(
			task("Slayer 99").goal(0.2), task("Combat 99").goal(0.9), task("Log 500").goal(0.5), task("Mining 99").goal(0.7))));

		assertEquals(List.of("Combat 99", "Mining 99", "Log 500"), names(closest));
		assertEquals(ClosestToDone.Empty.NONE, closest.getEmpty());
	}

	@Test
	public void lowProgressStillShowsWhenFewTasksHaveAnyProgress()
	{
		assertEquals(List.of("Slayer 99"), names(ClosestToDone.of(tiers(tier(task("Slayer 99").goal(0.01))))));
	}

	@Test
	public void tasksWithTheSameProgressKeepTheClansOrderAcrossTiers()
	{
		Map<String, TaskList.Tier> tiers = new LinkedHashMap<>();
		tiers.put("Easy", tier(task("First").goal(0.5), task("Second").goal(0.5)));
		tiers.put("Hard", tier(task("Third").goal(0.5), task("Fourth").goal(0.5)));

		assertEquals(List.of("First", "Second", "Third"), names(ClosestToDone.of(tiers)));
	}

	@Test
	public void aFinishedTaskNeverShows()
	{
		assertEquals(List.of("Mining 99"), names(ClosestToDone.of(tiers(tier(task("Combat 99").finished(), task("Mining 99").goal(0.1))))));
	}

	@Test
	public void aSpeedTaskCountsByTheTimeLimitOverTheBestTimeAndShowsTheTimes()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(task("Mining 99").goal(0.5), task("Serpent Sprint").timed(0.83, false), task("No time").timed(0.0, false))));

		assertEquals(List.of("Serpent Sprint", "Mining 99"), names(closest));
		assertEquals("best 6:00", closest.getLines().get(0).getHave());
		assertEquals("limit 5:00", closest.getLines().get(0).getNeed());
	}

	@Test
	public void aSpeedTaskWhoseStoredTimeIsAlreadyWithinTheLimitIsLeftOutSoItCannotHideOtherGoals()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(task("Serpent Sprint").timed(1.0, true), task("Desert Dash").timed(1.0, true),
			task("Chambers Crew").timed(1.0, true), task("Mining 99").goal(0.4))));

		assertEquals(List.of("Mining 99"), names(closest));
	}

	@Test
	public void aTaskWithNothingLoggedYetShowsWithAnEmptyBarOnceTheCollectionLogWasRead()
	{
		assertEquals(List.of("Gone Fishing"), names(ClosestToDone.of(tiers(tier(task("Gone Fishing").goal(0.0))))));
	}

	@Test
	public void whenOnlyTimedTasksLackAStoredTimeTheMemberIsToldToFinishOne()
	{
		assertEquals(ClosestToDone.Empty.NO_STORED_TIME, ClosestToDone.of(tiers(tier(task("No time").timed(0.0, false)))).getEmpty());
	}

	@Test
	public void aRepeatableTaskNeverShows()
	{
		assertTrue(names(ClosestToDone.of(tiers(tier(task("Clan Raid").repeatable(0.9))))).isEmpty());
	}

	@Test
	public void aTaskWithoutAGoalNeverShows()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(task("Get a pet").noGoal())));

		assertTrue(names(closest).isEmpty());
		assertEquals(ClosestToDone.Empty.NO_GOALS, closest.getEmpty());
	}

	@Test
	public void whileTheGameHasNotReportedACollectionLogGoalTheMemberIsToldToLogInAndOpenTheLog()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(task("Combat 99").unknown(), task("Log 500").unknown(TaskList.GoalKind.LOG_SLOTS))));

		assertTrue(closest.getLines().isEmpty());
		assertEquals(ClosestToDone.Empty.NO_LOG_PROGRESS_KNOWN, closest.getEmpty());
	}

	@Test
	public void withOnlyXpGoalsLeftAndNothingKnownFromTheGameTheMemberIsOnlyToldToLogIn()
	{
		assertEquals(ClosestToDone.Empty.NO_PROGRESS_KNOWN,
			ClosestToDone.of(tiers(tier(task("Combat 99").unknown(), task("Mining 99").unknown()))).getEmpty());
	}

	@Test
	public void whenOnlySpeedTasksWithAStoredTimeWithinTheLimitAreLeftTheMemberIsToldTheyWaitForAnApprovedRun()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(task("Combat 99").finished(), task("Serpent Sprint").timed(1.0, true))));

		assertTrue(closest.getLines().isEmpty());
		assertEquals(ClosestToDone.Empty.ONLY_TIMES_WITHIN_LIMIT, closest.getEmpty());
	}

	@Test
	public void aTimedTaskWithoutAStoredTimeBesideOneWithinTheLimitStillAsksToFinishATimedTask()
	{
		assertEquals(ClosestToDone.Empty.NO_STORED_TIME,
			ClosestToDone.of(tiers(tier(task("No time").timed(0.0, false), task("Serpent Sprint").timed(1.0, true)))).getEmpty());
	}

	@Test
	public void aTimedTaskWithoutAStoredTimeAlongsideATaskWaitingForTheGameStillAsksToLogIn()
	{
		assertEquals(ClosestToDone.Empty.NO_PROGRESS_KNOWN,
			ClosestToDone.of(tiers(tier(task("No time").timed(0.0, false), task("Combat 99").unknown()))).getEmpty());
	}

	@Test
	public void whenEveryTaskWithAGoalIsDoneTheMemberIsToldTheRestAreOnTheTasksTab()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(task("Combat 99").finished(), task("Log 500").finished(), task("Get a pet").noGoal())));

		assertTrue(closest.getLines().isEmpty());
		assertEquals(ClosestToDone.Empty.ALL_DONE, closest.getEmpty());
	}

	@Test
	public void whileTheClanTaskListHasNotLoadedTheBoxSaysSoInsteadOfClaimingThereAreNoGoals()
	{
		assertEquals(ClosestToDone.Empty.TASKS_NOT_LOADED, ClosestToDone.of(new LinkedHashMap<>()).getEmpty());
	}

	private static List<String> names(ClosestToDone closest)
	{
		return closest.getLines().stream().map(ClosestToDone.Line::getName).collect(Collectors.toList());
	}

	private static Map<String, TaskList.Tier> tiers(TaskList.Tier tier)
	{
		Map<String, TaskList.Tier> tiers = new LinkedHashMap<>();
		tiers.put("Easy", tier);
		return tiers;
	}

	private static TaskList.Tier tier(TaskList.Row... rows)
	{
		return new TaskList.Tier("", "", List.of(rows));
	}

	private static Task task(String name)
	{
		return new Task(name);
	}

	private static final class Task
	{
		private final String name;

		private Task(String name)
		{
			this.name = name;
		}

		TaskList.Row goal(double fraction)
		{
			return row(TaskList.GoalKind.EXPERIENCE).bar(new TaskList.Bar(fraction, "1", "2")).build();
		}

		TaskList.Row timed(double fraction, boolean withinLimit)
		{
			String text = fraction == 0 ? "no time yet" : "best 6:00";
			return row(TaskList.GoalKind.TIME).best(new TaskList.Best(text, withinLimit, fraction, "limit 5:00")).build();
		}

		TaskList.Row unknown()
		{
			return unknown(TaskList.GoalKind.EXPERIENCE);
		}

		TaskList.Row unknown(TaskList.GoalKind goal)
		{
			return row(goal).build();
		}

		TaskList.Row finished()
		{
			return row(TaskList.GoalKind.EXPERIENCE).done(true).build();
		}

		TaskList.Row repeatable(double fraction)
		{
			return row(null).trailing("x1").repeatable(true).bar(new TaskList.Bar(fraction, "1", "2")).build();
		}

		TaskList.Row noGoal()
		{
			return row(null).build();
		}

		private TaskList.Row.RowBuilder row(TaskList.GoalKind goal)
		{
			return TaskList.Row.builder().name(name).trailing("10").goal(goal);
		}
	}
}
