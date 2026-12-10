package com.slayclan.config;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelConfigParserTest
{
	private final RemoteConfigParser parser = new RemoteConfigParser(new Gson());

	@Test
	public void theRankMarkedAsAltIsTheClansAltRank()
	{
		RemoteConfig config = withRanks("{\"name\":\"Hero\",\"icon\":\"Colonel\"},{\"name\":\"Second Account\",\"icon\":\"Serenist\",\"alt\":true}");

		assertEquals(List.of("Second Account"), altRanks(config));
	}

	@Test
	public void noRankIsTheAltRankWhenNoneIsMarked()
	{
		RemoteConfig config = withRanks("{\"name\":\"Hero\"},{\"name\":\"Alt Account\",\"alt\":false}");

		assertTrue(altRanks(config).isEmpty());
	}

	@Test
	public void anAltMarkThatIsNotTrueOrFalseIsIgnoredAndTheRankKept()
	{
		RemoteConfig config = withRanks("{\"name\":\"Hero\",\"alt\":\"yes\"},{\"name\":\"Legend\",\"alt\":{\"is\":true}},{\"name\":\"Mythic\",\"alt\":1}");

		assertEquals(3, config.getRanks().size());
		assertTrue(altRanks(config).isEmpty());
		assertEquals(1, config.getTasks().size());
	}

	@Test
	public void thePanelNamesComeFromTheClanConfig()
	{
		RemoteConfig config = with("\"panel\":{\"manualCategory\":\"Staff awards\",\"oneOffEventKinds\":[\"special\",\"seasonal\"]}");

		assertEquals("Staff awards", config.getPanel().getManualCategory());
		assertEquals(List.of("special", "seasonal"), config.getPanel().getOneOffEventKinds());
	}

	@Test
	public void aConfigWithoutPanelNamesUsesTodaysNames()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertEquals("Manual", config.getPanel().getManualCategory());
		assertEquals(List.of("unique", "none"), config.getPanel().getOneOffEventKinds());
	}

	@Test
	public void onePanelNameCanBeGivenWithoutTheOther()
	{
		RemoteConfig config = with("\"panel\":{\"manualCategory\":\"Staff awards\"}");

		assertEquals("Staff awards", config.getPanel().getManualCategory());
		assertEquals(List.of("unique", "none"), config.getPanel().getOneOffEventKinds());
	}

	@Test
	public void aPanelNameOfTheWrongTypeFallsBackToTodaysNameAndTheTasksKeepWorking()
	{
		RemoteConfig config = with("\"panel\":{\"manualCategory\":[\"Manual\"],\"oneOffEventKinds\":{\"unique\":true}}");

		assertEquals("Manual", config.getPanel().getManualCategory());
		assertEquals(List.of("unique", "none"), config.getPanel().getOneOffEventKinds());
		assertEquals(1, config.getTasks().size());
	}

	@Test
	public void aWrongTypedNameLeavesTheOtherPanelNameAsWritten()
	{
		RemoteConfig config = with("\"panel\":{\"manualCategory\":{\"name\":\"x\"},\"oneOffEventKinds\":[\"special\"]}");

		assertEquals("Manual", config.getPanel().getManualCategory());
		assertEquals(List.of("special"), config.getPanel().getOneOffEventKinds());
	}

	@Test
	public void entriesThatAreNotTextAreLeftOutOfTheOneOffEventKinds()
	{
		RemoteConfig config = with("\"panel\":{\"oneOffEventKinds\":[\"special\",{\"kind\":\"x\"},null,[\"y\"]]}");

		assertEquals(List.of("special"), config.getPanel().getOneOffEventKinds());
	}

	@Test
	public void aPanelSettingThatIsNotAnObjectUsesTodaysNamesAndTheTasksKeepWorking()
	{
		RemoteConfig config = with("\"panel\":\"compact\"");

		assertEquals("Manual", config.getPanel().getManualCategory());
		assertEquals(1, config.getTasks().size());
	}

	@Test
	public void thePictureOfAnEventKindComesFromTheClanConfigWhateverTheCaseOfTheKind()
	{
		RemoteConfig config = with("\"panel\":{\"eventIcons\":{\"rotm\":\"Raider\",\"Unique\":\" Wizard \"}}");

		assertEquals(Optional.of("Raider"), config.getPanel().eventIconOf("ROTM"));
		assertEquals(Optional.of("Wizard"), config.getPanel().eventIconOf("unique"));
	}

	@Test
	public void aConfigWithoutEventPicturesGivesNoKindAPicture()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertEquals(Optional.empty(), config.getPanel().eventIconOf("rotm"));
	}

	@Test
	public void anEventPictureThatIsNotTextIsLeftOutAndTheOthersKept()
	{
		RemoteConfig config = with("\"panel\":{\"eventIcons\":{\"rotm\":5,\"sotw\":\"Competitor\",\"botw\":\"\"}}");

		assertEquals(Optional.empty(), config.getPanel().eventIconOf("rotm"));
		assertEquals(Optional.empty(), config.getPanel().eventIconOf("botw"));
		assertEquals(Optional.of("Competitor"), config.getPanel().eventIconOf("sotw"));
	}

	@Test
	public void anEventPictureOfOnlySpacesIsLeftOutSoTheKindKeepsItsRankPicture()
	{
		RemoteConfig config = with("\"panel\":{\"eventIcons\":{\"rotm\":\"   \",\"sotw\":\"\\t\"}}");

		assertEquals(Optional.empty(), config.getPanel().eventIconOf("rotm"));
		assertEquals(Optional.empty(), config.getPanel().eventIconOf("sotw"));
	}

	@Test
	public void eventPicturesThatAreNotAnObjectAreIgnoredAndTheOtherPanelNamesKept()
	{
		RemoteConfig config = with("\"panel\":{\"manualCategory\":\"Staff awards\",\"eventIcons\":[\"Raider\"]}");

		assertEquals(Optional.empty(), config.getPanel().eventIconOf("rotm"));
		assertEquals("Staff awards", config.getPanel().getManualCategory());
	}

	@Test
	public void aBotTaskSaysWhetherItIsDoneOnceWhenTheClanWroteIt()
	{
		RemoteConfig config = with("\"botTasks\":{\"Social\":["
			+ "{\"id\":\"one\",\"name\":\"One of Us\",\"points\":50,\"once\":true},"
			+ "{\"id\":\"boost\",\"name\":\"Clan Supporter\",\"points\":50,\"once\":false},"
			+ "{\"id\":\"old\",\"name\":\"From an older config\",\"points\":50}]}");

		assertEquals(List.of("one once written", "boost repeats written", "old repeats"), config.getListedOnlyTasks().stream()
			.map(task -> task.getId() + (task.isOnce() ? " once" : " repeats") + (task.isOnceWritten() ? " written" : ""))
			.collect(Collectors.toList()));
	}

	@Test
	public void aBotTaskWhoseOnceIsNotTrueOrFalseLosesOnlyThatWordAndTheOtherBotTasksStay()
	{
		RemoteConfig config = with("\"botTasks\":{\"Social\":["
			+ "{\"id\":\"one\",\"name\":\"One of Us\",\"points\":50,\"once\":1},"
			+ "{\"id\":\"two\",\"name\":\"Familiar Face\",\"points\":100,\"once\":{\"is\":true}},"
			+ "{\"id\":\"three\",\"name\":\"Clan Regular\",\"points\":200,\"once\":[true]},"
			+ "{\"id\":\"four\",\"name\":\"First Victory\",\"points\":200,\"once\":\"yes\"},"
			+ "{\"id\":\"five\",\"name\":\"Clan Supporter\",\"points\":50,\"once\":false}]}");

		assertEquals(List.of("one repeats", "two repeats", "three repeats", "four repeats", "five repeats written"), config.getListedOnlyTasks().stream()
			.map(task -> task.getId() + (task.isOnce() ? " once" : " repeats") + (task.isOnceWritten() ? " written" : ""))
			.collect(Collectors.toList()));
	}

	@Test
	public void aBotTaskWithAnEmptyOnceCountsAsSayingNothing()
	{
		RemoteConfig config = with("\"botTasks\":{\"Social\":[{\"id\":\"one\",\"name\":\"One of Us\",\"points\":50,\"once\":null}]}");

		assertFalse(config.getListedOnlyTasks().get(0).isOnceWritten());
	}

	@Test
	public void aDetectedTaskWhoseOnceCannotBeReadStillRejectsTheConfigSinceItDecidesWhatIsPosted()
	{
		String broken = TestConfigs.VALID_JSON.replace("\"points\":10", "\"points\":10,\"once\":{\"is\":true}");

		assertFalse(parser.parse(broken).isPresent());
	}

	@Test
	public void aDetectedTaskAlsoSaysWhetherTheClanWroteOnce()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertFalse(config.getTasks().get(0).isOnceWritten());
	}

	@Test
	public void theExampleConfigMarksItsAltRankAndNamesThePanelWords() throws Exception
	{
		RemoteConfig config = exampleConfig();

		assertEquals(List.of("Alt Account"), altRanks(config));
		assertEquals("Manual", config.getPanel().getManualCategory());
		assertEquals(List.of("unique", "none"), config.getPanel().getOneOffEventKinds());
	}

	@Test
	public void theExampleConfigSaysForEveryBotTaskWhetherItRepeatsWithOnlyRepeatableTierTasksRepeating() throws Exception
	{
		RemoteConfig config = exampleConfig();

		List<TaskDefinition> botTasks = config.getListedOnlyTasks().stream().filter(TaskDefinition::isHandledByBot).collect(Collectors.toList());
		assertTrue(botTasks.stream().allMatch(TaskDefinition::isOnceWritten));
		assertEquals(List.of(), botTasks.stream()
			.filter(task -> task.isOnce() == "Repeatable".equals(task.getTier()))
			.map(TaskDefinition::getName)
			.collect(Collectors.toList()));
	}

	private RemoteConfig exampleConfig() throws Exception
	{
		return parser.parse(Files.readString(Path.of("docs/example-config.json"))).orElseThrow();
	}

	private RemoteConfig withRanks(String ranks)
	{
		return with("\"ranks\":[" + ranks + "]");
	}

	private RemoteConfig with(String topLevelField)
	{
		return parser.parse(TestConfigs.VALID_JSON.replace("\"tasks\"", topLevelField + ",\"tasks\"")).orElseThrow();
	}

	private static List<String> altRanks(RemoteConfig config)
	{
		return config.getRanks().stream().filter(ClanRankDefinition::isAlt).map(ClanRankDefinition::getName).collect(Collectors.toList());
	}
}
