package com.slayclan.config;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
	public void lootFromASourceOnTheClansNeverCountsListIsRecognisedIgnoringCase()
	{
		RemoteConfig config = parser.parse(validConfigWith("\"ignoredLootSources\":[\"Tarnished necklace\",\"Tarnished 2h sword\"]")).orElseThrow();

		assertTrue(config.neverCountsLootFrom("tarnished necklace"));
		assertTrue(config.neverCountsLootFrom("Tarnished 2h sword"));
		assertFalse(config.neverCountsLootFrom("Araxxor"));
	}

	@Test
	public void lootFromEverySourceCountsWhenTheConfigHasNoNeverCountsList()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertFalse(config.neverCountsLootFrom("Tarnished necklace"));
	}

	@Test
	public void theExampleConfigNeverCountsLootFromAnyOfTheNineTarnishedItems() throws Exception
	{
		RemoteConfig config = exampleConfig();

		List.of("Tarnished 2h sword", "Tarnished amulet", "Tarnished battleaxe", "Tarnished halberd", "Tarnished longsword",
				"Tarnished necklace", "Tarnished ring", "Tarnished spear", "Tarnished bracelet")
			.forEach(source -> assertTrue(source, config.neverCountsLootFrom(source)));
		assertFalse(config.neverCountsLootFrom("Tarnished chest"));
	}

	@Test
	public void readsThePbSeasonStartAndLeavesItUnsetWhenMissing()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pbSeasonStart\":\"2026-11-16\",\"tasks\"");

		assertEquals("2026-11-16", parser.parse(json).orElseThrow().getPbSeasonStart());
		assertNull(parser.parse(TestConfigs.VALID_JSON).orElseThrow().getPbSeasonStart());
	}

	@Test
	public void theMinutesAReturnToAnInstanceCountsAsTheSameFightAreTakenFromTheClanConfig()
	{
		assertEquals(25, sameFightMinutesWrittenAs("25"));
	}

	@Test
	public void aClanConfigWithoutSameFightMinutesGivesTenMinutes()
	{
		assertEquals(10, parser.parse(TestConfigs.VALID_JSON).orElseThrow().getSameFightMinutes());
	}

	@Test
	public void sameFightMinutesThatAreNotAWholeNumberGiveTenMinutes()
	{
		assertEquals(10, sameFightMinutesWrittenAs("\"soon\""));
		assertEquals(10, sameFightMinutesWrittenAs("2.5"));
	}

	@Test
	public void sameFightMinutesOfZeroOrLessGiveTenMinutesSoTheRuleCannotBeSwitchedOffByMistake()
	{
		assertEquals(10, sameFightMinutesWrittenAs("0"));
		assertEquals(10, sameFightMinutesWrittenAs("-5"));
	}

	@Test
	public void sameFightMinutesWrittenAsAListGiveTenMinutesInsteadOfBreakingTheConfig()
	{
		assertEquals(10, sameFightMinutesWrittenAs("[3]"));
	}

	@Test
	public void theMinutesAClanMemberCountsAsNearbyAreTakenFromTheClanConfig()
	{
		assertEquals(3, clanMemberNearbyMinutesWrittenAs("3"));
	}

	@Test
	public void aClanConfigWithoutClanMemberNearbyMinutesGivesFiveMinutes()
	{
		assertEquals(5, parser.parse(TestConfigs.VALID_JSON).orElseThrow().getClanMemberNearbyMinutes());
	}

	@Test
	public void clanMemberNearbyMinutesThatAreNotAWholeNumberAboveZeroGiveFiveMinutes()
	{
		assertEquals(5, clanMemberNearbyMinutesWrittenAs("\"soon\""));
		assertEquals(5, clanMemberNearbyMinutesWrittenAs("2.5"));
		assertEquals(5, clanMemberNearbyMinutesWrittenAs("0"));
		assertEquals(5, clanMemberNearbyMinutesWrittenAs("-5"));
		assertEquals(5, clanMemberNearbyMinutesWrittenAs("[3]"));
	}

	private int clanMemberNearbyMinutesWrittenAs(String value)
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"clanMemberNearbyMinutes\":" + value + ",\"tasks\"");
		return parser.parse(json).orElseThrow().getClanMemberNearbyMinutes();
	}

	private int sameFightMinutesWrittenAs(String value)
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"sameFightMinutes\":" + value + ",\"tasks\"");
		return parser.parse(json).orElseThrow().getSameFightMinutes();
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
	public void singleStackableSwitchSetInTheClanConfigLetsASingleStackableDropCount()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"drops\",\"name\":\"Valuable drop\",\"trigger\":\"DROP\",\"tier\":\"Repeatable\","
			+ "\"minValue\":10000,\"valuePerPoint\":10000,\"singleStackableCounts\":true}]}";

		assertTrue(parser.parse(json).orElseThrow().getTasks().get(0).isSingleStackableCounts());
	}

	@Test
	public void clanConfigWithoutTheSingleStackableSwitchLeavesSingleStackableDropsUncounted()
	{
		String json = "{\"clanName\":\"SlayClan\","
			+ "\"tasks\":[{\"id\":\"drops\",\"name\":\"Valuable drop\",\"trigger\":\"DROP\",\"tier\":\"Repeatable\","
			+ "\"minValue\":10000,\"valuePerPoint\":10000}]}";

		assertFalse(parser.parse(json).orElseThrow().getTasks().get(0).isSingleStackableCounts());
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
		assertEquals(Arrays.asList(null, null), descriptions(config.getTasks()));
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
		assertEquals(List.of(0, 0, 0, 6), orders(config.getTasks()));
	}

	private static final String HALBERD_PIECE_DROPS = TestConfigs.VALID_JSON.replace("\"tasks\"",
		"\"pieceDrops\":[{\"id\":\"halberd\",\"name\":\"Noxious halberd piece\","
		+ "\"tier\":\"Repeatable\",\"items\":[\"Noxious point\",\"Noxious blade\",\"Noxious pommel\"],\"sources\":[\"Araxxor\"],"
		+ "\"valueOf\":\"Noxious halberd\",\"pieces\":3,\"minValue\":1000000,\"valuePerPoint\":1000000}],\"tasks\"");

	@Test
	public void pieceDropsAreReadFromTheirOwnListAndScoredByValue()
	{
		List<TaskDefinition> pieceDrops = parser.parse(HALBERD_PIECE_DROPS).orElseThrow().getPieceDrops();

		assertEquals(List.of("halberd"), ids(pieceDrops));
		assertTrue(pieceDrops.get(0).scoresPiecesByValue());
	}

	@Test
	public void aPieceDropKeepsTheFinishedItemAndHowManyPiecesMakeIt()
	{
		TaskDefinition halberd = parser.parse(HALBERD_PIECE_DROPS).orElseThrow().getPieceDrops().get(0);

		assertEquals("Noxious halberd", halberd.getValueOf());
		assertEquals(3, halberd.getPieces());
		assertEquals(1_000_000, halberd.getValuePerPoint());
	}

	@Test
	public void aPieceDropKeepsItsPiecesAndTheBossesTheyDropFrom()
	{
		TaskDefinition halberd = parser.parse(HALBERD_PIECE_DROPS).orElseThrow().getPieceDrops().get(0);

		assertEquals(List.of("Noxious point", "Noxious blade", "Noxious pommel"), halberd.getItems());
		assertEquals(List.of("Araxxor"), halberd.getSources());
	}

	@Test
	public void pieceDropsAreNeitherDetectedNorListedAsClanTasks()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"",
			"\"pieceDrops\":[{\"id\":\"vestige\",\"items\":[\"Ultor vestige\"],\"valueOf\":\"Ultor ring\",\"pieces\":1,\"valuePerPoint\":1000000}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertEquals(List.of("cox"), ids(config.getAllTasks()));
		assertEquals(List.of("Repeatable"), config.getTiers());
	}

	@Test
	public void pieceDropsGroupedByTierTakeTheGroupsTierUnlessTheyNameTheirOwn()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pieceDrops\":{\"Drops\":["
			+ "{\"id\":\"vestige\",\"items\":[\"Ultor vestige\"],\"valueOf\":\"Ultor ring\",\"pieces\":1,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"hydra\",\"tier\":\"Slayer\",\"items\":[\"Hydra's eye\"],\"valueOf\":\"Brimstone ring\",\"pieces\":3,\"valuePerPoint\":1000000}]},\"tasks\"");

		List<TaskDefinition> pieceDrops = parser.parse(json).orElseThrow().getPieceDrops();

		assertEquals(List.of("Drops", "Slayer"), pieceDrops.stream().map(TaskDefinition::getTier).collect(Collectors.toList()));
	}

	@Test
	public void aBrokenPieceDropIsLeftOutWhileTheOtherPieceDropsAndTheConfigStillLoad()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pieceDrops\":["
			+ "\"Ultor vestige\","
			+ "{\"id\":\"no-name-for-the-value\",\"items\":[\"Noxious point\"],\"valueOf\":{\"name\":\"Noxious halberd\"},\"pieces\":3,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"pieces-in-words\",\"items\":[\"Noxious blade\"],\"valueOf\":\"Noxious halberd\",\"pieces\":\"three\"},"
			+ "{\"id\":\"no-pieces\",\"items\":[\"Noxious pommel\"],\"valueOf\":\"Noxious halberd\"},"
			+ "{\"id\":\"value-in-words\",\"items\":[\"Hydra's fang\"],\"valueOf\":\"Brimstone ring\",\"pieces\":3,\"minValue\":\"lots\"},"
			+ "{\"items\":[\"Hydra's heart\"],\"valueOf\":\"Brimstone ring\",\"pieces\":3,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"no-items\",\"valueOf\":\"Brimstone ring\",\"pieces\":3,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"whole\",\"items\":[\"Hydra's eye\"],\"valueOf\":\"Brimstone ring\",\"pieces\":3,\"valuePerPoint\":1000000}],\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("whole"), ids(config.getPieceDrops()));
		assertEquals(List.of("cox"), ids(config.getTasks()));
	}

	@Test
	public void pieceDropsThatAreNotAListLeaveNoPieceDropsAndTheConfigStillLoads()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pieceDrops\":\"Ultor vestige\",\"tasks\"");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.getPieceDrops().isEmpty());
		assertEquals(List.of("cox"), ids(config.getTasks()));
	}

	@Test
	public void aConfigWithoutPieceDropsHasNone()
	{
		assertTrue(parser.parse(TestConfigs.VALID_JSON).orElseThrow().getPieceDrops().isEmpty());
	}

	@Test
	public void aPieceDropScoredByValueWithoutValuePerPointIsLeftOut()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pieceDrops\":["
			+ "{\"id\":\"no-scale\",\"items\":[\"Ultor vestige\"],\"valueOf\":\"Ultor ring\",\"pieces\":1},"
			+ "{\"id\":\"scaled\",\"items\":[\"Magus vestige\"],\"valueOf\":\"Magus ring\",\"pieces\":1,\"valuePerPoint\":1000000}],\"tasks\"");

		assertEquals(List.of("scaled"), ids(parser.parse(json).orElseThrow().getPieceDrops()));
	}

	@Test
	public void aPieceDropWithFixedPointsNeedsANameAndTierButNoFinishedItem()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pieceDrops\":["
			+ "{\"id\":\"fixed\",\"name\":\"Ultor vestige\",\"tier\":\"Repeatable\",\"items\":[\"Ultor vestige\"],\"points\":40},"
			+ "{\"id\":\"no-name\",\"tier\":\"Repeatable\",\"items\":[\"Magus vestige\"],\"points\":40},"
			+ "{\"id\":\"no-tier\",\"name\":\"Venator vestige\",\"items\":[\"Venator vestige\"],\"points\":40}],\"tasks\"");

		List<TaskDefinition> pieceDrops = parser.parse(json).orElseThrow().getPieceDrops();

		assertEquals(List.of("fixed"), ids(pieceDrops));
		assertFalse(pieceDrops.get(0).scoresPiecesByValue());
	}

	@Test
	public void aPieceDropWhoseIdATaskOrAnEarlierPieceDropUsesIsLeftOut()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"botTasks\":[{\"id\":\"one-of-us\"}],\"pieceDrops\":["
			+ "{\"id\":\"cox\",\"items\":[\"Ultor vestige\"],\"valueOf\":\"Ultor ring\",\"pieces\":1,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"one-of-us\",\"items\":[\"Magus vestige\"],\"valueOf\":\"Magus ring\",\"pieces\":1,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"vestige\",\"items\":[\"Bellator vestige\"],\"valueOf\":\"Bellator ring\",\"pieces\":1,\"valuePerPoint\":1000000},"
			+ "{\"id\":\"vestige\",\"items\":[\"Venator vestige\"],\"valueOf\":\"Venator ring\",\"pieces\":1,\"valuePerPoint\":1000000}],\"tasks\"");

		List<TaskDefinition> pieceDrops = parser.parse(json).orElseThrow().getPieceDrops();

		assertEquals(List.of("vestige"), ids(pieceDrops));
		assertEquals(List.of("Bellator vestige"), pieceDrops.get(0).getItems());
	}

	@Test
	public void anEntryInATierGroupThatIsNotAPieceDropIsLeftOutWhileTheGroupStillLoads()
	{
		String json = TestConfigs.VALID_JSON.replace("\"tasks\"", "\"pieceDrops\":{\"Drops\":["
			+ "null,\"Ultor vestige\",[\"Magus vestige\"],"
			+ "{\"id\":\"vestige\",\"items\":[\"Ultor vestige\"],\"valueOf\":\"Ultor ring\",\"pieces\":1,\"valuePerPoint\":1000000}],"
			+ "\"Broken\":\"Venator vestige\"},\"tasks\"");

		assertEquals(List.of("vestige"), ids(parser.parse(json).orElseThrow().getPieceDrops()));
	}

	@Test
	public void aFinishedItemWrittenOnAClanTaskIsIgnoredWhateverItHolds()
	{
		String json = "{\"clanName\":\"SlayClan\",\"tasks\":["
			+ "{\"id\":\"text\",\"trigger\":\"LOOT\",\"items\":[\"Ultor vestige\"],\"valueOf\":\"Ultor ring\",\"pieces\":1},"
			+ "{\"id\":\"object\",\"trigger\":\"DROP\",\"valueOf\":{\"name\":\"Ultor ring\"},\"pieces\":\"one\",\"valuePerPoint\":1000000}]}";

		List<TaskDefinition> tasks = parser.parse(json).orElseThrow().getTasks();

		assertEquals(List.of("text", "object"), ids(tasks));
		assertEquals(List.of(false, false), tasks.stream().map(TaskDefinition::isPricedAsPiece).collect(Collectors.toList()));
	}

	@Test
	public void aBotTaskWhoseIdContainsAColonIsLeftOutInsteadOfRejectingTheConfig()
	{
		String json = validConfigWith("\"botTasks\":[{\"id\":\"event:first\"},{\"id\":\"one-of-us\"}]");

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
		assertEquals("Social | One of Us | Join your first clan event | 50 points | bot",
			listing(config.getListedOnlyTasks().get(0)));
	}

	@Test
	public void aBotTaskCarryingATriggerThePluginKnowsIsStillNeverDetected()
	{
		String json = validConfigWith("\"botTasks\":[{\"id\":\"event-raid\",\"trigger\":\"RAID:*\",\"tier\":\"Social\"}]");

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
		assertEquals("PvM | Sailing Trip | null | 100 points | plugin", listing(config.getListedOnlyTasks().get(0)));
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
	public void theExampleConfigDetects53TasksAndListsItsTwelveBotTasksBesideThem() throws Exception
	{
		RemoteConfig config = exampleConfig();

		assertEquals(53, config.getTasks().size());
		assertEquals(12, config.getListedOnlyTasks().size());
		assertTrue(config.getListedOnlyTasks().stream().allMatch(TaskDefinition::isHandledByBot));
	}

	@Test
	public void theExampleConfigListsItsTiersInTheClanOrderWithEveryTaskInItsPlace() throws Exception
	{
		RemoteConfig config = exampleConfig();

		assertEquals(List.of("Social", "PvM", "Speed-chaser", "Clogging", "Repeatable"), config.getTiers());
		assertEquals(14, config.tasksInTier("Social").size());
		assertEquals(List.of("one-of-us", "drops"), List.of(config.tasksInTier("Social").get(5).getId(),
			config.getAllTasks().get(64).getId()));
	}

	@Test
	public void theExampleConfigListsEveryClanRankWithItsInGameIcon() throws Exception
	{
		RemoteConfig config = exampleConfig();

		assertEquals(23, config.getRanks().size());
		assertEquals("Serenist", config.rank("Alt Account").orElseThrow().getIcon());
	}

	@Test
	public void aBrokenBotTaskListLeavesTheDetectedTasksWorking()
	{
		String json = validConfigWith("\"botTasks\":{\"Social\":\"One of Us\"}");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("cox"), ids(config.getTasks()));
		assertTrue(config.getListedOnlyTasks().isEmpty());
	}

	@Test
	public void aTrailingCommaInTheBotTaskListLeavesTheDetectedTasksWorking()
	{
		String json = validConfigWith("\"botTasks\":[{\"id\":\"one-of-us\"},]");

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
		String json = validConfigWith("\"botTasks\":["
			+ "{\"name\":\"No id\"},{\"id\":\"cox\"},{\"id\":\"one-of-us\"},{\"id\":\"one-of-us\"}]");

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
	public void theClanRanksKeepTheirInGameIconFromLowestToHighest()
	{
		String json = validConfigWith("\"ranks\":["
			+ "{\"name\":\"Pathfinder\",\"icon\":\"Adventurer\"},{\"name\":\"Alt Account\",\"icon\":\"Serenist\"}]");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertEquals(List.of("Pathfinder: Adventurer", "Alt Account: Serenist"), config.getRanks().stream()
			.map(rank -> rank.getName() + ": " + rank.getIcon()).collect(Collectors.toList()));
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
		String json = validConfigWith("\"ranks\":{\"Hero\":\"Champion\"}");

		RemoteConfig config = parser.parse(json).orElseThrow();

		assertTrue(config.getRanks().isEmpty());
		assertEquals(List.of("cox"), ids(config.getTasks()));
	}

	@Test
	public void aRankWithoutNameIsLeftOutAndARankWithoutIconIsKept()
	{
		String json = validConfigWith("\"ranks\":["
			+ "{\"icon\":\"Serenist\"},\"Hero\",{\"name\":\"Legend\"}]");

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

	private static String validConfigWith(String field)
	{
		return TestConfigs.VALID_JSON.replace("\"tasks\"", field + ",\"tasks\"");
	}

	private RemoteConfig exampleConfig() throws Exception
	{
		String json = new String(Files.readAllBytes(Paths.get("docs", "example-config.json")), StandardCharsets.UTF_8);
		return parser.parse(json).orElseThrow();
	}

	private static List<String> ids(List<TaskDefinition> tasks)
	{
		return tasks.stream().map(TaskDefinition::getId).collect(Collectors.toList());
	}

	private static List<String> descriptions(List<TaskDefinition> tasks)
	{
		return tasks.stream().map(TaskDefinition::getDescription).collect(Collectors.toList());
	}

	private static List<Integer> orders(List<TaskDefinition> tasks)
	{
		return tasks.stream().map(TaskDefinition::getOrder).collect(Collectors.toList());
	}

	private static String listing(TaskDefinition task)
	{
		return task.getTier() + " | " + task.getName() + " | " + task.getDescription() + " | " + task.getPoints()
			+ " points | " + (task.isHandledByBot() ? "bot" : "plugin");
	}
}
