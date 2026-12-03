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
			goal("Slayer 99", 0.2), goal("Combat 99", 0.9), goal("Log 500", 0.5), goal("Mining 99", 0.7))));

		assertEquals(List.of("Combat 99", "Mining 99", "Log 500"), names(closest));
		assertEquals(ClosestToDone.Empty.NONE, closest.getEmpty());
	}

	@Test
	public void lowProgressStillShowsWhenFewTasksHaveAnyProgress()
	{
		assertEquals(List.of("Slayer 99"), names(ClosestToDone.of(tiers(tier(goal("Slayer 99", 0.01))))));
	}

	@Test
	public void tasksWithTheSameProgressKeepTheClansOrderAcrossTiers()
	{
		Map<String, TaskList.Tier> tiers = new LinkedHashMap<>();
		tiers.put("Easy", tier(goal("First", 0.5), goal("Second", 0.5)));
		tiers.put("Hard", tier(goal("Third", 0.5), goal("Fourth", 0.5)));

		assertEquals(List.of("First", "Second", "Third"), names(ClosestToDone.of(tiers)));
	}

	@Test
	public void aFinishedTaskNeverShows()
	{
		assertEquals(List.of("Mining 99"), names(ClosestToDone.of(tiers(tier(finished("Combat 99"), goal("Mining 99", 0.1))))));
	}

	@Test
	public void aSpeedTaskCountsByTheTimeLimitOverTheBestTimeAndShowsTheTimes()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(goal("Mining 99", 0.5), timed("Serpent Sprint", 0.83, false), timed("No time", 0.0, false))));

		assertEquals(List.of("Serpent Sprint", "Mining 99"), names(closest));
		assertEquals("best 6:00", closest.getLines().get(0).getHave());
		assertEquals("limit 5:00", closest.getLines().get(0).getNeed());
	}

	@Test
	public void aSpeedTaskWithinTheLimitButNotYetApprovedShowsAtFullBar()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(timed("Serpent Sprint", 1.0, true))));

		assertEquals(List.of("Serpent Sprint"), names(closest));
		assertEquals(1.0, closest.getLines().get(0).getFraction(), 0.001);
	}

	@Test
	public void whenOnlyTimedTasksLackAStoredTimeTheMemberIsToldToFinishOne()
	{
		assertEquals(ClosestToDone.Empty.NO_STORED_TIME, ClosestToDone.of(tiers(tier(timed("No time", 0.0, false)))).getEmpty());
	}

	@Test
	public void aRepeatableTaskNeverShows()
	{
		assertTrue(names(ClosestToDone.of(tiers(tier(repeatable("Clan Raid", 0.9))))).isEmpty());
	}

	@Test
	public void aTaskWithoutAGoalNeverShows()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(noGoal("Get a pet"))));

		assertTrue(names(closest).isEmpty());
		assertEquals(ClosestToDone.Empty.NO_GOALS, closest.getEmpty());
	}

	@Test
	public void whileTheGameHasNotReportedProgressTheMemberIsToldToLogInAndOpenTheLog()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(unknown("Combat 99"), unknown("Log 500"))));

		assertTrue(closest.getLines().isEmpty());
		assertEquals(ClosestToDone.Empty.NO_PROGRESS_KNOWN, closest.getEmpty());
	}

	@Test
	public void aSpeedTaskWithinTheLimitButNotYetApprovedDoesNotCountAsDone()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(finished("Combat 99"), timed("Serpent Sprint", 1.0, true))));

		assertEquals(List.of("Serpent Sprint"), names(closest));
		assertEquals(ClosestToDone.Empty.NONE, closest.getEmpty());
	}

	@Test
	public void aTimedTaskWithoutAStoredTimeAlongsideATaskWaitingForTheGameStillAsksToLogIn()
	{
		assertEquals(ClosestToDone.Empty.NO_PROGRESS_KNOWN,
			ClosestToDone.of(tiers(tier(timed("No time", 0.0, false), unknown("Combat 99")))).getEmpty());
	}

	@Test
	public void whenEveryTaskWithAGoalIsDoneTheMemberIsToldTheRestAreOnTheTasksTab()
	{
		ClosestToDone closest = ClosestToDone.of(tiers(tier(finished("Combat 99"), finished("Log 500"), noGoal("Get a pet"))));

		assertTrue(closest.getLines().isEmpty());
		assertEquals(ClosestToDone.Empty.ALL_DONE, closest.getEmpty());
	}

	@Test
	public void withoutAnyTaskTheBoxSaysThereIsNoTaskWithAGoalYet()
	{
		assertEquals(ClosestToDone.Empty.NO_GOALS, ClosestToDone.of(new LinkedHashMap<>()).getEmpty());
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

	private static TaskList.Row goal(String name, double fraction)
	{
		return new TaskList.Row(name, "", "10", false, false, true, new TaskList.Bar(fraction, "1", "2"), null);
	}

	private static TaskList.Row timed(String name, double fraction, boolean withinLimit)
	{
		String text = fraction == 0 ? "no time yet" : "best 6:00";
		return new TaskList.Row(name, "", "10", false, false, true, null, new TaskList.Best(text, withinLimit, fraction, "limit 5:00"));
	}

	private static TaskList.Row unknown(String name)
	{
		return new TaskList.Row(name, "", "10", false, false, true, null, null);
	}

	private static TaskList.Row finished(String name)
	{
		return new TaskList.Row(name, "", "10", true, false, true, null, null);
	}

	private static TaskList.Row repeatable(String name, double fraction)
	{
		return new TaskList.Row(name, "", "x1", false, true, false, new TaskList.Bar(fraction, "1", "2"), null);
	}

	private static TaskList.Row noGoal(String name)
	{
		return new TaskList.Row(name, "", "10", false, false, false, null, null);
	}
}
