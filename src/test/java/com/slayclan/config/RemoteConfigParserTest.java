package com.slayclan.config;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.Set;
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
	public void objectsStaffListedAsRewardContainersAreWatchedByFullNameOrWildcard()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"rewardContainers\":[\"Grand Hallowed Coffin\",\"Reward Chest*\"],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.isRewardContainer("grand hallowed coffin"));
		assertTrue(config.isRewardContainer("Reward Chest (Corrupted)"));
		assertFalse(config.isRewardContainer("Bank chest"));
	}

	@Test
	public void theCollectionLogFallbackSkipsTheItemsStaffListed()
	{
		RemoteConfig config = parser.parse(withFallback("{\"skipItems\":[\"Swift blade\",\"Master wand\"]}")).orElseThrow();

		assertTrue(config.getCollectionLogFallback().skips("swift blade", Set.of()));
		assertFalse(config.getCollectionLogFallback().skips("Ring of endurance", Set.of()));
	}

	@Test
	public void theCollectionLogFallbackSkipsEveryItemOnALogPageStaffListed()
	{
		RemoteConfig config = parser.parse(withFallback("{\"skipContent\":[\"Magic Training Arena\",\"Fractured*\"]}")).orElseThrow();

		assertTrue(config.getCollectionLogFallback().skips("Master wand", Set.of("Magic Training Arena")));
		assertTrue(config.getCollectionLogFallback().skips("Dragon pickaxe", Set.of("Callisto and Artio", "Fractured Archive")));
		assertFalse(config.getCollectionLogFallback().skips("Dragon pickaxe", Set.of("Callisto and Artio")));
	}

	@Test
	public void aLoneStarAsSkippedItemSwitchesTheCollectionLogFallbackOff()
	{
		RemoteConfig config = parser.parse(withFallback("{\"skipItems\":\"*\"}")).orElseThrow();

		assertTrue(config.getCollectionLogFallback().skips("Ring of endurance", Set.of()));
	}

	@Test
	public void clanConfigWithoutCollectionLogFallbackRulesSkipsNothing()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertFalse(config.getCollectionLogFallback().skips("Swift blade", Set.of("Last Man Standing")));
	}

	@Test
	public void collectionLogFallbackRulesWrittenAsAListInsteadOfAnObjectStillLoadTheClanConfigAndSkipNothing()
	{
		RemoteConfig config = parser.parse(withFallback("[\"Swift blade\"]")).orElseThrow();

		assertFalse(config.getCollectionLogFallback().skips("Swift blade", Set.of()));
	}

	private static String withFallback(String rules)
	{
		return TestConfigs.VALID_JSON.replace("\"tasks\"", "\"collectionLogFallback\":" + rules + ",\"tasks\"");
	}

	@Test
	public void rewardContainerPatternsThatWouldMatchAlmostAnyObjectAreIgnored()
	{
		RemoteConfig config = parser.parse(withRewardContainers("\"*\",\"Ch*\",\"Cra*\"")).orElseThrow();

		assertFalse(config.isRewardContainer("Chest"));
		assertFalse(config.isRewardContainer("Crate"));
		assertFalse(config.isRewardContainer("Herb patch"));
	}

	@Test
	public void aRewardContainerWildcardWithFourLettersBeforeItIsWatched()
	{
		RemoteConfig config = parser.parse(withRewardContainers("\"Coff*\"")).orElseThrow();

		assertTrue(config.isRewardContainer("Coffin"));
	}

	@Test
	public void aRewardContainerWildcardPaddedWithSpacesOrApostrophesToFourCharactersIsIgnored()
	{
		RemoteConfig config = parser.parse(withRewardContainers("\"a   *\",\"C'''*\"")).orElseThrow();

		assertFalse(config.isRewardContainer("Ash pile"));
		assertFalse(config.isRewardContainer("Crate"));
	}

	private static String withRewardContainers(String patterns)
	{
		return TestConfigs.VALID_JSON.replace("\"tasks\"", "\"rewardContainers\":[" + patterns + "],\"tasks\"");
	}

	@Test
	public void rewardContainerListWithATrailingCommaStillLoadsTheClanConfig()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"rewardContainers\":[\"Grand Hallowed Coffin\",],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.isRewardContainer("Grand Hallowed Coffin"));
		assertFalse(config.isRewardContainer("Bank chest"));
	}

	@Test
	public void switchedOffContentWithATrailingCommaStillLoadsTheClanConfig()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"ignoredContent\":[\"Fractured Archive\",],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.ignores("Fractured Archive"));
		assertFalse(config.ignores("Chambers of Xeric"));
	}

	@Test
	public void taskListWithATrailingCommaIsReportedAsAnInvalidConfigInsteadOfBreakingTheRefresh()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":{\"Repeatable\":["
			+ "{\"id\":\"cox\",\"name\":\"Clan Raid\",\"trigger\":\"RAID:Chambers of Xeric\",\"points\":10},]}}";

		assertEquals(Optional.empty(), parser.parse(json));
	}

	@Test
	public void rewardContainersWrittenAsAnObjectStillLoadTheClanConfigAndWatchNoContainer()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"rewardContainers\":{},\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertFalse(config.isRewardContainer("Grand Hallowed Coffin"));
	}

	@Test
	public void rewardContainersWrittenAsAListOfObjectsStillLoadTheClanConfigAndWatchNoContainer()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"rewardContainers\":[{\"name\":\"Grand Hallowed Coffin\"}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertFalse(config.isRewardContainer("Grand Hallowed Coffin"));
	}

	@Test
	public void skippedItemsHoldingANestedListStillLoadTheClanConfigAndKeepTheSkippedLogPages()
	{
		RemoteConfig config = parser.parse(withFallback("{\"skipContent\":[\"Magic Training Arena\"],\"skipItems\":[\"Swift blade\",[\"Master wand\"]]}")).orElseThrow();

		assertTrue(config.getCollectionLogFallback().skips("Master wand", Set.of("Magic Training Arena")));
		assertFalse(config.getCollectionLogFallback().skips("Swift blade", Set.of()));
	}

	@Test
	public void skippedLogPagesWrittenAsAnObjectStillLoadTheClanConfigAndKeepTheSkippedItems()
	{
		RemoteConfig config = parser.parse(withFallback("{\"skipContent\":{},\"skipItems\":[\"Swift blade\"]}")).orElseThrow();

		assertTrue(config.getCollectionLogFallback().skips("Swift blade", Set.of()));
		assertFalse(config.getCollectionLogFallback().skips("Master wand", Set.of("Magic Training Arena")));
	}

	@Test
	public void skippedItemsWrittenAsAnObjectStillLoadTheClanConfigAndKeepTheSkippedLogPages()
	{
		RemoteConfig config = parser.parse(withFallback("{\"skipContent\":[\"Magic Training Arena\"],\"skipItems\":{}}")).orElseThrow();

		assertTrue(config.getCollectionLogFallback().skips("Master wand", Set.of("Magic Training Arena")));
		assertFalse(config.getCollectionLogFallback().skips("Swift blade", Set.of()));
	}

	@Test
	public void clanConfigWithoutRewardContainersWatchesNoContainerAtAll()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertFalse(config.isRewardContainer("Grand Hallowed Coffin"));
		assertFalse(config.isRewardContainer("Coffin"));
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
}
