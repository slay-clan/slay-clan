package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.activity.StoredPersonalBest;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigParser;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class TaskListTest
{
	private static final String CLAN_CONFIG = "{\"clanName\":\"SlayClan\",\"tasks\":{"
		+ "\"Social\":["
		+ "{\"id\":\"fire\",\"name\":\"Trial by Fire\",\"description\":\"Obtain your first Fire Cape\",\"order\":1,"
		+ "\"trigger\":\"CLOG\",\"points\":20,\"once\":true,\"items\":[\"Fire cape\"]},"
		+ "{\"id\":\"slayer\",\"name\":\"Slayer Veteran\",\"description\":\"Obtain 20M Slayer XP\",\"order\":3,"
		+ "\"trigger\":\"XP:Slayer\",\"points\":200,\"minXp\":20000000},"
		+ "{\"id\":\"future\",\"name\":\"From the Future\",\"order\":4,\"trigger\":\"TELEPORT:Home\",\"points\":5,\"once\":true}],"
		+ "\"Speed\":["
		+ "{\"id\":\"zulrah\",\"name\":\"Serpent Sprint\",\"trigger\":\"KILL:Zulrah\",\"points\":100,\"once\":true,\"maxTime\":\"1:00\"},"
		+ "{\"id\":\"toa\",\"name\":\"Desert Dash\",\"trigger\":\"RAID:Tombs of Amascut: Expert Mode\",\"points\":400,"
		+ "\"once\":true,\"maxTime\":\"25:00\",\"timeType\":\"total\",\"teamSize\":1},"
		+ "{\"id\":\"cox3\",\"name\":\"Chambers Crew\",\"trigger\":\"RAID:Chambers of Xeric*\",\"points\":400,"
		+ "\"once\":true,\"maxTime\":\"35:00\",\"teamSize\":3}],"
		+ "\"Clogging\":["
		+ "{\"id\":\"slots\",\"name\":\"Log Enthusiast\",\"trigger\":\"CLOG_COUNT\",\"points\":200,\"minCount\":700},"
		+ "{\"id\":\"fish\",\"name\":\"Gone Fishing\",\"trigger\":\"CLOG\",\"points\":200,\"once\":true,"
		+ "\"items\":[\"Big bass\",\"Big swordfish\",\"Big shark\"],\"required\":3}],"
		+ "\"Repeatable\":["
		+ "{\"id\":\"raid\",\"name\":\"Clan Raid\",\"description\":\"Complete a raid with clan members\",\"order\":1,"
		+ "\"trigger\":\"RAID:*\",\"points\":10,\"minPlayers\":2,\"clanOnly\":true},"
		+ "{\"id\":\"jar\",\"name\":\"Jar Collector\",\"description\":\"Obtain a boss jar\",\"order\":4,"
		+ "\"trigger\":\"LOOT\",\"points\":30,\"items\":[\"Jar of*\"]}],"
		+ "\"Valuable drops\":[{\"id\":\"drops\",\"name\":\"Valuable drop\",\"trigger\":\"DROP\",\"tier\":\"Repeatable\","
		+ "\"minValue\":500000,\"valuePerPoint\":1000000}]},"
		+ "\"botTasks\":{"
		+ "\"Social\":[{\"id\":\"one\",\"name\":\"One of Us\",\"description\":\"Join your first clan event\",\"order\":2,\"points\":50,\"once\":true}],"
		+ "\"Clogging\":[{\"id\":\"legacy\",\"name\":\"Old Style\",\"points\":5}],"
		+ "\"Repeatable\":[{\"id\":\"boost\",\"name\":\"Clan Supporter\",\"description\":\"Boost the Discord server\",\"order\":7,\"points\":50,\"once\":false}]}}";

	private final RemoteConfig config = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG).orElseThrow();
	private final List<MemberPanel.DoneTask> done = PanelJson.member().getDoneTasks();

	@Test
	public void theTiersAreOfferedInTheOrderTheClanWroteThem()
	{
		assertEquals(List.of("Social", "Speed", "Clogging", "Repeatable"), TaskList.tiers(config));
	}

	@Test
	public void aTierListsEveryTaskInTheClansOrderWithItsPoints()
	{
		TaskList.Tier social = tier("Social", GameProgress.UNKNOWN);

		assertEquals(List.of("Trial by Fire 20", "One of Us 50", "Slayer Veteran 200", "From the Future 5"), social.getRows().stream()
			.map(row -> row.getName() + " " + row.getTrailing()).collect(Collectors.toList()));
		assertEquals("Obtain your first Fire Cape", social.getRows().get(0).getDescription());
		assertEquals("", social.getRows().get(3).getDescription());
	}

	@Test
	public void aTaskTheBotApprovedIsTickedAndTheOthersAreNot()
	{
		TaskList.Tier social = tier("Social", GameProgress.UNKNOWN);

		assertTrue(row(social, "Trial by Fire").isDone());
		assertFalse(row(social, "One of Us").isDone());
		assertEquals("1 of 4 done · 20 points", social.getSummary());
	}

	@Test
	public void aTaskTheBotListsAsDoneWithoutSayingHowOftenIsTickedAsDoneOnce()
	{
		List<MemberPanel.DoneTask> approved = PanelJson.panel(PanelJson.MEMBER
			.replace("{\"tier\":\"Social\",\"task\":\"Trial by Fire\",\"count\":1}", "{\"tier\":\"Social\",\"task\":\"Trial by Fire\"}"))
			.getDoneTasks();

		TaskList.Tier social = TaskList.tier(config, "Social", approved, GameProgress.UNKNOWN);

		assertTrue(row(social, "Trial by Fire").isDone());
		assertEquals("1 of 4 done · 20 points", social.getSummary());
	}

	@Test
	public void aTaskWhoseTriggerThisPluginVersionDoesNotKnowStillShowsTheBotsTick()
	{
		List<MemberPanel.DoneTask> approved = PanelJson.panel(PanelJson.MEMBER
			.replace("\"task\":\"Trial by Fire\"", "\"task\":\"from the future\"").replace("\"tier\":\"Social\"", "\"tier\":\"social\""))
			.getDoneTasks();

		TaskList.Tier social = TaskList.tier(config, "Social", approved, GameProgress.UNKNOWN);

		assertTrue(row(social, "From the Future").isDone());
		assertFalse(row(social, "Trial by Fire").isDone());
	}

	@Test
	public void aRepeatableTaskShowsHowManyTimesItWasDoneAndWhatEachGives()
	{
		TaskList.Tier repeatable = tier("Repeatable", GameProgress.UNKNOWN);

		TaskList.Row raid = row(repeatable, "Clan Raid");
		assertTrue(raid.isDone());
		assertEquals("×31", raid.getTrailing());
		assertEquals("Complete a raid with clan members · 10 each", raid.getDescription());
		TaskList.Row jar = row(repeatable, "Jar Collector");
		assertFalse(jar.isDone());
		assertEquals("30", jar.getTrailing());
		assertEquals("done 31 times · 310 points", repeatable.getSummary());
	}

	@Test
	public void aBotTaskIsRepeatableOrOneTimeAsTheClanConfigSays()
	{
		assertEquals("Boost the Discord server · 50 each", row(tier("Repeatable", GameProgress.UNKNOWN), "Clan Supporter").getDescription());
		assertEquals("Join your first clan event", row(tier("Social", GameProgress.UNKNOWN), "One of Us").getDescription());
	}

	@Test
	public void aBotTaskTheClanConfigSaysNothingAboutCountsAsOneTime()
	{
		List<MemberPanel.DoneTask> approvedTwice = PanelJson.panel(PanelJson.MEMBER
			.replace("{\"tier\":\"Social\",\"task\":\"Trial by Fire\",\"count\":1}", "{\"tier\":\"Clogging\",\"task\":\"Old Style\",\"count\":2}"))
			.getDoneTasks();

		TaskList.Row oldStyle = row(TaskList.tier(config, "Clogging", approvedTwice, GameProgress.UNKNOWN), "Old Style");

		assertEquals("5", oldStyle.getTrailing());
		assertEquals("", oldStyle.getDescription());
		assertTrue(oldStyle.isDone());
	}

	@Test
	public void aBotTaskIsNotMadeRepeatableByTheRepeatableTasksAroundIt()
	{
		RemoteConfig daily = new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\","
			+ "\"tasks\":{\"Daily\":[{\"id\":\"raid\",\"name\":\"Clan Raid\",\"trigger\":\"RAID:*\",\"points\":10}]},"
			+ "\"botTasks\":{\"Daily\":[{\"id\":\"vote\",\"name\":\"Voter\",\"description\":\"Vote in a clan poll\",\"points\":5}]}}").orElseThrow();

		TaskList.Tier tier = TaskList.tier(daily, "Daily", List.of(), GameProgress.UNKNOWN);

		assertEquals("Vote in a clan poll", row(tier, "Voter").getDescription());
		assertEquals("0 of 1 done · 0 points", tier.getSummary());
	}

	@Test
	public void aTierOfOnlyRepeatableTasksIsHeadedRepeatableAndOtherTiersHaveNoHeading()
	{
		assertEquals("Repeatable", tier("Repeatable", GameProgress.UNKNOWN).getKind());
		assertEquals("", tier("Social", GameProgress.UNKNOWN).getKind());
	}

	@Test
	public void theValuableDropRuleIsNotListedAsATask()
	{
		assertTrue(tier("Repeatable", GameProgress.UNKNOWN).getRows().stream().noneMatch(row -> row.getName().equals("Valuable drop")));
	}

	@Test
	public void anExperienceTaskShowsABarFromTheSkillsExperience()
	{
		TaskList.Row slayer = row(tier("Social", game(Map.of("Slayer", 14_200_000), 0, Map.of())), "Slayer Veteran");

		assertEquals(0.71, slayer.getBar().getFraction(), 0.0001);
		assertEquals("14.2m", slayer.getBar().getHave());
		assertEquals("20m Slayer xp", slayer.getBar().getNeed());
	}

	@Test
	public void aTaskHasNoBarWhileTheGameHasNotReportedTheNumber()
	{
		assertNull(row(tier("Social", GameProgress.UNKNOWN), "Slayer Veteran").getBar());
		assertNull(row(tier("Clogging", GameProgress.UNKNOWN), "Log Enthusiast").getBar());
	}

	@Test
	public void aCollectionLogSlotTaskShowsABarFromTheSlotsFilled()
	{
		TaskList.Row slots = row(tier("Clogging", game(Map.of(), 612, Map.of())), "Log Enthusiast");

		assertEquals(612 / 700.0, slots.getBar().getFraction(), 0.0001);
		assertEquals("612", slots.getBar().getHave());
		assertEquals("700 slots", slots.getBar().getNeed());
	}

	@Test
	public void aTaskNeedingSeveralLogItemsShowsHowManyAreLogged()
	{
		TaskList.Row fish = row(tier("Clogging", game(Map.of(), 0, Map.of("fish", 2))), "Gone Fishing");

		assertEquals(2 / 3.0, fish.getBar().getFraction(), 0.0001);
		assertEquals("2", fish.getBar().getHave());
		assertEquals("3 items", fish.getBar().getNeed());
	}

	@Test
	public void aTaskTheBotApprovedShowsNoBar()
	{
		List<MemberPanel.DoneTask> approved = PanelJson.panel(PanelJson.MEMBER
			.replace("\"task\":\"Trial by Fire\"", "\"task\":\"Slayer Veteran\"")).getDoneTasks();

		TaskList.Tier social = TaskList.tier(config, "Social", approved, game(Map.of("Slayer", 21_000_000), 0, Map.of()));

		assertNull(row(social, "Slayer Veteran").getBar());
	}

	@Test
	public void aSpeedTaskShowsTheStoredBestTimeAndWhetherItIsFastEnough()
	{
		TaskList.Tier fast = tier("Speed", bests(new StoredPersonalBest("zulrah", 58, "0:58")));
		TaskList.Tier slow = tier("Speed", bests(new StoredPersonalBest("zulrah", 81, "1:21")));

		assertEquals("best 0:58", row(fast, "Serpent Sprint").getBest().getText());
		assertTrue(row(fast, "Serpent Sprint").getBest().isWithinLimit());
		assertEquals("best 1:21", row(slow, "Serpent Sprint").getBest().getText());
		assertFalse(row(slow, "Serpent Sprint").getBest().isWithinLimit());
	}

	@Test
	public void aTaskNeedingSeveralLogItemsHasNoBarWhileTheGameHasReportedNothing()
	{
		assertNull(row(tier("Clogging", GameProgress.UNKNOWN), "Gone Fishing").getBar());
	}

	@Test
	public void aTaskNeedingSeveralLogItemsShowsAnEmptyBarOnceTheCollectionLogWasReadWithoutAnyOfThem()
	{
		TaskList.Row fish = row(tier("Clogging", game(Map.of(), 0, Map.of("fish", 0))), "Gone Fishing");

		assertEquals(0.0, fish.getBar().getFraction(), 0.0001);
		assertEquals("0", fish.getBar().getHave());
		assertEquals("3 items", fish.getBar().getNeed());
	}

	@Test
	public void aSpeedTaskIsAsFarAlongAsTheTimeLimitIsOfTheStoredBestTime()
	{
		TaskList.Row slow = row(tier("Speed", bests(new StoredPersonalBest("zulrah", 80, "1:20"))), "Serpent Sprint");

		assertEquals(TaskList.GoalKind.TIME, slow.getGoal());
		assertEquals(0.75, slow.getBest().getFraction(), 0.001);
		assertEquals("limit 1:00", slow.getBest().getLimitText());
	}

	@Test
	public void aSpeedTaskWithAStoredTimeWithinTheLimitIsAllTheWayAlong()
	{
		assertEquals(1.0, row(tier("Speed", bests(new StoredPersonalBest("zulrah", 58, "0:58"))), "Serpent Sprint").getBest().getFraction(), 0.001);
	}

	@Test
	public void aSpeedTaskWithoutAStoredTimeHasNotStarted()
	{
		assertEquals(0.0, row(tier("Speed", GameProgress.UNKNOWN), "Serpent Sprint").getBest().getFraction(), 0.001);
	}

	@Test
	public void aSpeedTaskWithoutAStoredTimeSaysSo()
	{
		TaskList.Row zulrah = row(tier("Speed", GameProgress.UNKNOWN), "Serpent Sprint");

		assertEquals("no time yet", zulrah.getBest().getText());
		assertFalse(zulrah.getBest().isWithinLimit());
	}

	@Test
	public void aTeamSizeSpeedTaskOnlyCountsTheBestForThatTeamSize()
	{
		TaskList.Tier speed = tier("Speed", bests(
			new StoredPersonalBest("chambers of xeric solo", 1500, "25:00"),
			new StoredPersonalBest("chambers of xeric 3 players", 2290, "38:10"),
			new StoredPersonalBest("chambers of xeric challenge mode 3 players", 2400, "40:00")));

		assertEquals("best 38:10", row(speed, "Chambers Crew").getBest().getText());
	}

	@Test
	public void aTotalTimeTaskIsNotJudgedByAStoredRoomTime()
	{
		TaskList.Tier speed = tier("Speed", bests(new StoredPersonalBest("tombs of amascut expert mode solo", 1400, "23:20")));

		assertEquals("no time yet", row(speed, "Desert Dash").getBest().getText());
	}

	@Test
	public void tasksWithoutATimeLimitShowNoBestTime()
	{
		assertNull(row(tier("Social", GameProgress.UNKNOWN), "Trial by Fire").getBest());
	}

	@Test
	public void eachOneTimeTaskWithANumberToReachHasTheGoalItIsMeasuredBy()
	{
		TaskList.Tier clogging = tier("Clogging", GameProgress.UNKNOWN);

		assertEquals(TaskList.GoalKind.EXPERIENCE, row(tier("Social", GameProgress.UNKNOWN), "Slayer Veteran").getGoal());
		assertEquals(TaskList.GoalKind.LOG_SLOTS, row(clogging, "Log Enthusiast").getGoal());
		assertEquals(TaskList.GoalKind.LOG_ITEMS, row(clogging, "Gone Fishing").getGoal());
	}

	@Test
	public void aOneTimeTaskWithoutANumberToReachIsNeverListedInClosestToDone()
	{
		assertFalse(row(tier("Social", GameProgress.UNKNOWN), "Trial by Fire").isMeasurable());
	}

	@Test
	public void aRepeatableTaskIsNeverListedInClosestToDone()
	{
		assertFalse(row(tier("Repeatable", GameProgress.UNKNOWN), "Clan Raid").isMeasurable());
	}

	@Test
	public void aTimedTaskTheBotHandlesIsListedWithoutABestTimeForAMemberWithStoredTimes()
	{
		RemoteConfig timedBotTask = new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\","
			+ "\"tasks\":{\"Speed\":[{\"id\":\"zulrah\",\"name\":\"Serpent Sprint\",\"trigger\":\"KILL:Zulrah\",\"points\":100,\"maxTime\":\"1:00\"}]},"
			+ "\"botTasks\":{\"Speed\":[{\"id\":\"relay\",\"name\":\"Clan Relay\",\"points\":50,\"maxTime\":\"10:00\"}]}}").orElseThrow();

		TaskList.Tier speed = TaskList.tier(timedBotTask, "Speed", List.of(), bests(new StoredPersonalBest("zulrah", 58, "0:58")));

		assertNull(row(speed, "Clan Relay").getBest());
		assertEquals("best 0:58", row(speed, "Serpent Sprint").getBest().getText());
	}

	private TaskList.Tier tier(String name, GameProgress game)
	{
		return TaskList.tier(config, name, done, game);
	}

	private static TaskList.Row row(TaskList.Tier tier, String name)
	{
		return tier.getRows().stream().filter(row -> row.getName().equals(name)).findFirst().orElseThrow();
	}

	private static GameProgress game(Map<String, Integer> experience, int slots, Map<String, Integer> loggedItems)
	{
		return new GameProgress(experience, slots, List.of(), loggedItems);
	}

	private static GameProgress bests(StoredPersonalBest... bests)
	{
		return new GameProgress(Map.of(), 0, List.of(bests), Map.of());
	}
}
