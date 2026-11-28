package com.slayclan.config;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RemoteConfigParserTest
{
	private final RemoteConfigParser parser = new RemoteConfigParser(new Gson());

	@Test
	public void parsesValidConfig()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertEquals("SlayClan", config.getClanName());
		assertEquals(1, config.getTasks().size());
		TaskDefinition task = config.getTasks().get(0);
		assertEquals("cox", task.getId());
		assertEquals("Clan Raid", task.getName());
		assertEquals("RAID:Chambers of Xeric", task.getTrigger());
		assertEquals("Repeatable", task.getTier());
		assertEquals(10, task.getPoints());
		assertEquals(2, task.getMinPlayers());
	}

	@Test
	public void readsTheContentTheClanHasSwitchedOff()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"ignoredContent\":[\"Fractured Archive\",\"Yama*\"],"
			+ "\"tasks\":[{\"id\":\"cox\",\"name\":\"Clan Raid\",\"trigger\":\"RAID:Chambers of Xeric\",\"tier\":\"Repeatable\",\"points\":10}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.ignores("fractured archive"));
		assertTrue(config.ignores("Yama (Awakened)"));
		assertFalse(config.ignores("Chambers of Xeric"));
	}

	@Test
	public void acceptsASingleSwitchedOffNameWrittenWithoutBrackets()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"ignoredContent\":\"Fractured Archive\",\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.ignores("Fractured Archive"));
		assertFalse(config.ignores("Chambers of Xeric"));
	}

	@Test
	public void ignoresNothingWhenTheListIsMissing()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertFalse(config.ignores("Fractured Archive"));
	}

	@Test
	public void readsThePbSeasonStartAndLeavesItUnsetWhenMissing()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pbSeasonStart\":\"2026-11-16\",\"tasks\"");

		assertEquals("2026-11-16", parser.parse(json).orElseThrow().getPbSeasonStart());
		assertNull(parser.parse(TestConfigs.VALID_JSON).orElseThrow().getPbSeasonStart());
	}

	@Test
	public void aSeasonStartThatIsNotTextCountsAsNoSeasonInsteadOfBreakingTheConfig()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pbSeasonStart\":[\"2026-11-16\"],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertNull(config.getPbSeasonStart());
		assertEquals("SlayClan", config.getClanName());
	}

	@Test
	public void defaultsMinPlayersToOneWhenMissing()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"cox\",\"name\":\"Clan Raid\",\"trigger\":\"RAID:Chambers of Xeric\",\"tier\":\"Repeatable\",\"points\":10}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(1, config.getTasks().get(0).getMinPlayers());
		assertFalse(config.getTasks().get(0).isIncludeStackable());
	}

	@Test
	public void parsesDropValueFields()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"drops\",\"name\":\"Valuable drop\",\"trigger\":\"DROP\",\"tier\":\"Repeatable\","
			+ "\"minValue\":10000,\"valuePerPoint\":10000,\"includeStackable\":true}]}";

		TaskDefinition task = parser.parse(json).orElseThrow().getTasks().get(0);

		assertEquals(10_000, task.getMinValue());
		assertEquals(10_000, task.getValuePerPoint());
		assertTrue(task.isIncludeStackable());
	}

	@Test
	public void parsesCollectionLogTaskFields()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"dust\",\"name\":\"Dust to Dust\",\"trigger\":\"CLOG\",\"tier\":\"PvM\",\"points\":200,"
			+ "\"once\":true,\"items\":[\"Sanguine dust\",\"Metamorphic dust\"],\"required\":2}]}";

		TaskDefinition task = parser.parse(json).orElseThrow().getTasks().get(0);

		assertTrue(task.isOnce());
		assertFalse(task.isClanOnly());
		assertEquals(2, task.getItems().size());
		assertEquals(2, task.getRequired());
	}

	@Test
	public void parsesTheExampleConfigShippedInDocs() throws Exception
	{
		String json = new String(Files.readAllBytes(Paths.get("docs", "example-config.json")), StandardCharsets.UTF_8);

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(53, config.getTasks().size());
		assertTrue(config.getTasks().stream().allMatch(task -> task.getTier() != null));
	}

	@Test
	public void readsTasksGroupedByTier()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":{"
			+ "\"Social\":[{\"id\":\"trial-by-fire\",\"trigger\":\"CLOG\"}],"
			+ "\"Valuable drops\":[{\"id\":\"drops\",\"trigger\":\"DROP\",\"tier\":\"Repeatable\"}]"
			+ "}}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(2, config.getTasks().size());
		assertEquals("Social", config.getTasks().get(0).getTier());
		assertEquals("Repeatable", config.getTasks().get(1).getTier());
	}

	@Test
	public void rejectsGroupThatIsNotAList()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":{\"Social\":{\"id\":\"trial-by-fire\"}}}";

		assertFalse(parser.parse(json).isPresent());
	}

	@Test
	public void allowsLineCommentsAsSectionHeadings()
	{
		String json = "{\n"
			+ "  \"clanName\": \"SlayClan\",\n"
			+ "  \"tasks\": [\n"
			+ "    // Social\n"
			+ "    { \"id\": \"trial-by-fire\", \"trigger\": \"CLOG\" },\n"
			+ "    // Valuable drops\n"
			+ "    { \"id\": \"drops\", \"trigger\": \"DROP\" }\n"
			+ "  ]\n"
			+ "}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(2, config.getTasks().size());
		assertEquals("drops", config.getTasks().get(1).getId());
	}

	@Test
	public void rejectsMalformedJson()
	{
		assertFalse(parser.parse("{not json").isPresent());
	}

	@Test
	public void rejectsEmptyBody()
	{
		assertFalse(parser.parse("").isPresent());
	}

	@Test
	public void rejectsMissingClanName()
	{
		String json = TestConfigs.VALID_JSON.replace("\"clanName\":\"SlayClan\",", "");

		assertFalse(parser.parse(json).isPresent());
	}

	@Test
	public void stillReadsAnOldClanConfigThatContainsTheBotAddress()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"apiUrl\":\"https://bot.example/api/v1/posts\",\"tasks\"");

		assertEquals("SlayClan", parser.parse(json).orElseThrow().getClanName());
	}

	@Test
	public void rejectsTaskWithoutId()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"name\":\"Clan Raid\",\"trigger\":\"RAID:*\"}]}";

		assertFalse(parser.parse(json).isPresent());
	}

	@Test
	public void rejectsTaskIdWithColon()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"ca:safe\",\"trigger\":\"CA:Just To Be Safe\"}]}";

		assertFalse(parser.parse(json).isPresent());
	}

	@Test
	public void rejectsDuplicateTaskIds()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":{\"Social\":[{\"id\":\"cox\",\"trigger\":\"RAID:*\"}],\"PvM\":[{\"id\":\"cox\",\"trigger\":\"KILL:Yama\"}]}}";

		assertFalse(parser.parse(json).isPresent());
	}

	@Test
	public void rejectsMissingTasks()
	{
		String json = "{\"clanName\":\"SlayClan\"}";

		Optional<RemoteConfig> result = parser.parse(json);

		assertFalse(result.isPresent());
	}
	@Test
	public void keepsTheDescriptionAndSheetPositionOfATask()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"slayer-veteran\",\"trigger\":\"XP:Slayer\",\"tier\":\"Social\","
			+ "\"description\":\"Obtain 20M Slayer XP\",\"order\":12}]}";

		TaskDefinition task = parser.parse(json).orElseThrow().getTasks().get(0);

		assertEquals("Obtain 20M Slayer XP", task.getDescription());
		assertEquals(12, task.getOrder());
	}

	@Test
	public void aTaskWithoutDescriptionIsStillDetected()
	{
		TaskDefinition task = parser.parse(TestConfigs.VALID_JSON).orElseThrow().getTasks().get(0);

		assertNull(task.getDescription());
		assertFalse(task.isHandledByBot());
	}

	@Test
	public void aDescriptionThatIsNotTextIsLeftOffTheTaskWhileTheTaskIsStillDetected()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":["
			+ "{\"id\":\"listed\",\"trigger\":\"KILL:Zulrah\",\"description\":[\"Kill Zulrah\",\"fast\"]},"
			+ "{\"id\":\"nested\",\"trigger\":\"KILL:Vorkath\",\"description\":{\"en\":\"Kill Vorkath\"},\"points\":100}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("listed", "nested"), ids(config.getTasks()));
		assertNull(config.getTasks().get(0).getDescription());
		assertNull(config.getTasks().get(1).getDescription());
		assertEquals(100, config.getTasks().get(1).getPoints());
	}

	@Test
	public void aTaskNumberThatIsNotAWholeNumberIsLeftOffTheTaskWhileTheTaskIsStillDetected()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":["
			+ "{\"id\":\"letters\",\"trigger\":\"KILL:Zulrah\",\"order\":\"6a\"},"
			+ "{\"id\":\"fraction\",\"trigger\":\"KILL:Vorkath\",\"order\":6.5},"
			+ "{\"id\":\"list\",\"trigger\":\"KILL:Yama\",\"order\":[6]},"
			+ "{\"id\":\"whole\",\"trigger\":\"KILL:Nex\",\"order\":6}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("letters", "fraction", "list", "whole"), ids(config.getTasks()));
		assertEquals(0, config.getTasks().get(0).getOrder());
		assertEquals(0, config.getTasks().get(1).getOrder());
		assertEquals(0, config.getTasks().get(2).getOrder());
		assertEquals(6, config.getTasks().get(3).getOrder());
	}

	@Test
	public void aBotTaskWhoseIdContainsAColonIsLeftOutInsteadOfRejectingTheConfig()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"",
			"\"botTasks\":[{\"id\":\"event:first\"},{\"id\":\"one-of-us\"}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertEquals(List.of("one-of-us"), ids(config.getListedOnlyTasks()));
	}

	@Test
	public void tasksSharingANumberAreListedInTheOrderWrittenWithBotTasksAfterTheOthers()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"botTasks\":{\"PvM\":[{\"id\":\"bot-two\",\"order\":2},{\"id\":\"bot-unnumbered\"}]},"
			+ "\"tasks\":{\"PvM\":["
			+ "{\"id\":\"newer-two\",\"trigger\":\"VOYAGE:Port Sarim\",\"order\":2},"
			+ "{\"id\":\"unnumbered\",\"trigger\":\"KILL:A\"},"
			+ "{\"id\":\"two\",\"trigger\":\"KILL:B\",\"order\":2},"
			+ "{\"id\":\"one\",\"trigger\":\"KILL:C\",\"order\":1}]}}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("one", "newer-two", "two", "bot-two", "unnumbered", "bot-unnumbered"), ids(config.getAllTasks()));
		assertEquals(config.getAllTasks(), config.tasksInTier("PvM"));
	}

	@Test
	public void tasksHandedOutByTheBotAreListedButNeverAmongTheTasksThePluginDetects()
	{
		RemoteConfig config = parser.parse(WITH_BOT_TASKS).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertEquals(List.of("one-of-us", "clan-supporter"), ids(config.getListedOnlyTasks()));
		TaskDefinition oneOfUs = config.getListedOnlyTasks().get(0);
		assertTrue(oneOfUs.isHandledByBot());
		assertEquals("Social", oneOfUs.getTier());
		assertEquals("Join your first clan event", oneOfUs.getDescription());
		assertEquals(50, oneOfUs.getPoints());
	}

	@Test
	public void aBotTaskCarryingATriggerThePluginKnowsIsStillNeverDetected()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"",
			"\"botTasks\":[{\"id\":\"event-raid\",\"trigger\":\"RAID:*\",\"tier\":\"Social\"}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertEquals(List.of("event-raid"), ids(config.getListedOnlyTasks()));
	}

	@Test
	public void aTaskMarkedAsHandledByTheBotInsideTheTaskListIsListedButNeverDetected()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":["
			+ "{\"id\":\"cox\",\"trigger\":\"RAID:Chambers of Xeric\"},"
			+ "{\"id\":\"bring-a-friend\",\"trigger\":\"RAID:*\",\"handledBy\":\"bot\"}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertEquals(List.of("bring-a-friend"), ids(config.getListedOnlyTasks()));
		assertTrue(config.getListedOnlyTasks().get(0).isHandledByBot());
	}

	@Test
	public void aTaskWithATriggerTypeFromANewerPluginIsListedWithoutBreakingTheOtherTasks()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":{\"PvM\":["
			+ "{\"id\":\"sailing-trip\",\"name\":\"Sailing Trip\",\"trigger\":\"VOYAGE:Port Sarim\",\"points\":100},"
			+ "{\"id\":\"zulrah\",\"trigger\":\"KILL:Zulrah\"}]}}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("zulrah"), ids(config.getTasks()));
		assertEquals(List.of("sailing-trip"), ids(config.getListedOnlyTasks()));
		TaskDefinition sailing = config.getListedOnlyTasks().get(0);
		assertFalse(sailing.isHandledByBot());
		assertEquals("Sailing Trip", sailing.getName());
		assertEquals("PvM", sailing.getTier());
		assertEquals(100, sailing.getPoints());
	}

	@Test
	public void aTaskWhoseTriggerIsNotTextIsListedWithoutBreakingTheOtherTasks()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":["
			+ "{\"id\":\"sailing-trip\",\"trigger\":{\"type\":\"VOYAGE\",\"port\":\"Port Sarim\"}},"
			+ "{\"id\":\"combo\",\"trigger\":[\"KILL:Zulrah\",\"KILL:Vorkath\"]},"
			+ "{\"id\":\"zulrah\",\"trigger\":\"KILL:Zulrah\"}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("zulrah"), ids(config.getTasks()));
		assertEquals(List.of("sailing-trip", "combo"), ids(config.getListedOnlyTasks()));
	}

	@Test
	public void aTaskWithoutTriggerIsListedButNeverDetected()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":[{\"id\":\"mystery\"},{\"id\":\"zulrah\",\"trigger\":\"KILL:Zulrah\"}]}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("zulrah"), ids(config.getTasks()));
		assertEquals(List.of("mystery"), ids(config.getListedOnlyTasks()));
	}

	@Test
	public void theExampleConfigListsEveryClanTaskAndRankWhileDetectingTheSameTasksAsBefore() throws Exception
	{
		String json = new String(Files.readAllBytes(Paths.get("docs", "example-config.json")), StandardCharsets.UTF_8);

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(53, config.getTasks().size());
		assertEquals(12, config.getListedOnlyTasks().size());
		assertTrue(config.getListedOnlyTasks().stream().allMatch(TaskDefinition::isHandledByBot));
		assertEquals(List.of("Social", "PvM", "Speed-chaser", "Clogging", "Repeatable"), config.getTiers());
		assertEquals(14, config.tasksInTier("Social").size());
		assertEquals("one-of-us", config.tasksInTier("Social").get(5).getId());
		assertEquals("drops", config.getAllTasks().get(64).getId());
		assertEquals(23, config.getRanks().size());
		assertEquals("Serenist", config.rank("Alt Account").orElseThrow().getIcon());
	}

	@Test
	public void aBrokenBotTaskListLeavesTheDetectedTasksWorking()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"botTasks\":{\"Social\":\"One of Us\"},\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertTrue(config.getListedOnlyTasks().isEmpty());
	}

	@Test
	public void aTrailingCommaInTheBotTaskListLeavesTheDetectedTasksWorking()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"botTasks\":[{\"id\":\"one-of-us\"},],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertTrue(config.getListedOnlyTasks().isEmpty());
	}

	@Test
	public void rejectsATaskListWithATrailingCommaInsteadOfFailingHalfway()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":[{\"id\":\"cox\",\"trigger\":\"RAID:*\"},]}";

		assertFalse(parser.parse(json).isPresent());
	}

	@Test
	public void aBotTaskWithoutIdOrRepeatingAnIdIsLeftOutInsteadOfRejectingTheConfig()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"botTasks\":["
			+ "{\"name\":\"No id\"},{\"id\":\"cox\"},{\"id\":\"one-of-us\"},{\"id\":\"one-of-us\"}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertEquals(List.of("one-of-us"), ids(config.getListedOnlyTasks()));
	}

	@Test
	public void listsTheTasksOfATierInTheOrderTheClanNumberedThemWhoeverHandsThemOut()
	{
		RemoteConfig config = parser.parse(WITH_BOT_TASKS).orElseThrow();

		assertEquals(List.of("Repeatable", "Social"), config.getTiers());
		assertEquals(List.of("clan-supporter", "cox"), ids(config.tasksInTier("Repeatable")));
		assertEquals(List.of("clan-supporter", "cox", "one-of-us"), ids(config.getAllTasks()));
	}

	@Test
	public void tasksWithoutANumberComeAfterTheNumberedOnesInTheOrderWritten()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":{\"PvM\":["
			+ "{\"id\":\"b\",\"trigger\":\"KILL:B\"},{\"id\":\"a\",\"trigger\":\"KILL:A\"},"
			+ "{\"id\":\"second\",\"trigger\":\"KILL:C\",\"order\":2},{\"id\":\"first\",\"trigger\":\"KILL:D\",\"order\":1}]}}";

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("first", "second", "b", "a"), ids(config.tasksInTier("pvm")));
	}

	@Test
	public void readsTheClanRanksWithTheirInGameIconFromLowestToHighest()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"ranks\":["
			+ "{\"name\":\"Pathfinder\",\"icon\":\"Adventurer\"},{\"name\":\"Alt Account\",\"icon\":\"Serenist\"}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(2, config.getRanks().size());
		assertEquals("Pathfinder", config.getRanks().get(0).getName());
		assertEquals("Adventurer", config.getRanks().get(0).getIcon());
		assertEquals("Serenist", config.rank("alt account").orElseThrow().getIcon());
		assertFalse(config.rank("Grandmaster").isPresent());
	}

	@Test
	public void hasNoRanksWhenTheListIsMissing()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertTrue(config.getRanks().isEmpty());
		assertFalse(config.rank("Hero").isPresent());
	}

	@Test
	public void aBrokenRankListLeavesTheTasksWorking()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"ranks\":{\"Hero\":\"Champion\"},\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.getRanks().isEmpty());
		assertEquals(List.of("cox"), ids(config.getTasks()));
	}

	@Test
	public void aRankWithoutNameIsLeftOutAndARankWithoutIconIsKept()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"ranks\":["
			+ "{\"icon\":\"Serenist\"},\"Hero\",{\"name\":\"Legend\"}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(1, config.getRanks().size());
		assertEquals("Legend", config.getRanks().get(0).getName());
		assertNull(config.getRanks().get(0).getIcon());
	}

	private static final String WITH_BOT_TASKS = "{\"clanName\":\"SlayClan\","
		+ "\"tasks\":[{\"id\":\"cox\",\"trigger\":\"RAID:Chambers of Xeric\",\"tier\":\"Repeatable\",\"order\":2}],"
		+ "\"botTasks\":{"
		+ "\"Social\":[{\"id\":\"one-of-us\",\"name\":\"One of Us\",\"description\":\"Join your first clan event\",\"points\":50,\"order\":6}],"
		+ "\"Repeatable\":[{\"id\":\"clan-supporter\",\"name\":\"Clan Supporter\",\"points\":50,\"order\":1}]"
		+ "}}";

	private static List<String> ids(List<TaskDefinition> tasks)
	{
		return tasks.stream().map(TaskDefinition::getId).collect(Collectors.toList());
	}
}
