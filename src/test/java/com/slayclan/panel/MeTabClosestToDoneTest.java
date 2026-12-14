package com.slayclan.panel;

import com.slayclan.activity.StoredPersonalBest;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabClosestToDoneTest
{
	private static final String NO_LOG_PROGRESS = "Log in and open the collection log to see your progress.";
	private static final String NO_PROGRESS = "Log in to see your progress.";
	private static final String ALL_DONE = "Every task with a goal is done. The rest are on the Tasks tab.";
	private static final String CONFIG = "{\"clanName\":\"SlayClan\",\"tasks\":{\"Easy\":["
		+ "{\"id\":\"mining\",\"order\":2,\"name\":\"Mining 99\",\"points\":5,\"trigger\":\"XP:Mining\",\"minXp\":1000},"
		+ "{\"id\":\"fishing\",\"order\":1,\"name\":\"Fishing 99\",\"points\":5,\"trigger\":\"XP:Fishing\",\"minXp\":1000}]}}";
	private static final String TIMED_CONFIG = "{\"clanName\":\"SlayClan\",\"tasks\":{\"Speed\":[{\"id\":\"zulrah\",\"name\":\"Serpent Sprint\","
		+ "\"trigger\":\"KILL:Zulrah\",\"points\":100,\"once\":true,\"maxTime\":\"1:00\"}]}}";
	private static final String LOG_ITEMS_CONFIG = "{\"clanName\":\"SlayClan\",\"tasks\":{\"Easy\":[{\"id\":\"fish\",\"name\":\"Gone Fishing\","
		+ "\"trigger\":\"CLOG\",\"points\":5,\"once\":true,\"items\":[\"Big bass\",\"Big shark\",\"Big swordfish\"],\"required\":3}]}}";
	private static final GameProgress SOME_XP = new GameProgress(Map.of("Mining", 250, "Fishing", 500), 0, List.of(), Map.of());

	@Test
	public void closestToDoneShowsATaskWithTheXpReachedAndTheXpNeeded()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), SOME_XP));

		assertTrue(texts.contains("Mining 99"));
		assertTrue(texts.contains("250"));
		assertTrue(texts.contains("1,000 Mining xp"));
	}

	@Test
	public void closestToDoneSitsBetweenRecentDecisionsAndPointsByCategory()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions("[]"), SOME_XP));

		assertTrue(texts.indexOf("Recent decisions") < texts.indexOf("Closest to done"));
		assertTrue(texts.indexOf("Closest to done") < texts.indexOf("Points by category"));
	}

	@Test
	public void theTaskFurthestAlongIsListedFirst()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), SOME_XP));

		assertTrue(texts.indexOf("Fishing 99") < texts.indexOf("Mining 99"));
	}

	@Test
	public void whileTheGameHasNotReportedXpTheBoxOnlyAsksToLogIn()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), GameProgress.UNKNOWN));

		assertTrue(texts.contains("Closest to done"));
		assertTrue(texts.contains(NO_PROGRESS));
		assertFalse(texts.contains("Mining 99"));
	}

	@Test
	public void whenEveryTaskWithAGoalIsDoneTheBoxSaysTheRestAreOnTheTasksTab()
	{
		MemberPanel member = PanelJson.panel(PanelJson.MEMBER.replace("\"doneTasks\":[",
			"\"doneTasks\":[{\"tier\":\"Easy\",\"task\":\"Mining 99\",\"count\":1},{\"tier\":\"Easy\",\"task\":\"Fishing 99\",\"count\":1},"));
		List<String> texts = PanelTexts.of(tabShowing(member, GameProgress.UNKNOWN));

		assertTrue(texts.contains(ALL_DONE));
		assertFalse(texts.contains(NO_PROGRESS));
	}

	@Test
	public void aTaskNeedingSeveralLogItemsDoesNotShowAZeroBarWhileTheGameHasReportedNothing()
	{
		List<String> texts = PanelTexts.of(tabShowing(LOG_ITEMS_CONFIG, PanelJson.member(), GameProgress.UNKNOWN));

		assertTrue(texts.contains(NO_LOG_PROGRESS));
		assertFalse(texts.contains("Gone Fishing"));
	}

	@Test
	public void withoutAnyTaskWithAGoalTheBoxSaysThereIsNoneYet()
	{
		String config = "{\"clanName\":\"SlayClan\",\"tasks\":{\"Easy\":[{\"id\":\"pet\",\"name\":\"Get a pet\",\"trigger\":\"CLOG\",\"points\":5,\"once\":true}]}}";

		assertTrue(PanelTexts.of(tabShowing(config, PanelJson.member(), GameProgress.UNKNOWN)).contains("No tasks with a goal yet."));
	}

	@Test
	public void whileTheClanConfigHasNotLoadedTheBoxSaysTheTaskListHasNotLoadedInsteadOfNoGoals()
	{
		List<String> texts = PanelTexts.of(MeTabs.showing(MeTabs.sources(PanelJson.member()).clanConfig(null).game(SOME_XP)));

		assertTrue(texts.contains("The clan's task list has not loaded yet."));
		assertFalse(texts.contains("No tasks with a goal yet."));
	}

	@Test
	public void whenOnlyTimedTasksLackAStoredTimeTheBoxSaysToFinishOne()
	{
		List<String> texts = PanelTexts.of(tabShowing(TIMED_CONFIG, PanelJson.member(), GameProgress.UNKNOWN));

		assertTrue(texts.contains("Finish a timed task to see it here."));
		assertFalse(texts.contains(NO_PROGRESS));
	}

	@Test
	public void aTimedTaskShowsTheBestTimeAgainstTheLimit()
	{
		GameProgress game = new GameProgress(Map.of(), 0, List.of(new StoredPersonalBest("zulrah", 80, "1:20")), Map.of());
		List<String> texts = PanelTexts.of(tabShowing(TIMED_CONFIG, PanelJson.member(), game));

		assertTrue(texts.contains("Serpent Sprint"));
		assertTrue(texts.contains("best 1:20"));
		assertTrue(texts.contains("limit 1:00"));
	}

	@Test
	public void aTimedTaskWhoseStoredTimeIsWithinTheLimitIsNotListedAndTheBoxSaysItWaitsForAnApprovedRun()
	{
		GameProgress game = new GameProgress(Map.of(), 0, List.of(new StoredPersonalBest("zulrah", 58, "0:58")), Map.of());
		List<String> texts = PanelTexts.of(tabShowing(TIMED_CONFIG, PanelJson.member(), game));

		assertFalse(texts.contains("Serpent Sprint"));
		assertTrue(texts.contains("Your stored times are already within the limits. A timed task is done once staff approve a posted run."));
		assertFalse(texts.contains(ALL_DONE));
	}

	private static MeTab tabShowing(MemberPanel member, GameProgress game)
	{
		return tabShowing(CONFIG, member, game);
	}

	private static MeTab tabShowing(String config, MemberPanel member, GameProgress game)
	{
		return MeTabs.showing(MeTabs.sources(member).clanConfig(MeTabs.clanConfig(config)).game(game));
	}
}
