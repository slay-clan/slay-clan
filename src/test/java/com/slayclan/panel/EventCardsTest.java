package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import com.slayclan.config.PanelSettings;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class EventCardsTest
{
	private static final List<String> ONE_OFF_KINDS = List.of("unique", "none");
	private static final PanelSettings SETTINGS = settings(ONE_OFF_KINDS, Map.of());
	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final String TOP3 = "[{\"rank\":1,\"name\":\"MlLF MILKERS\",\"gained\":189},"
		+ "{\"rank\":2,\"name\":\"I Aizen\",\"gained\":65},{\"rank\":3,\"name\":\"Booty Crumb\",\"gained\":51}]";
	private static final String OWN_NINTH = ownPlace(9, 22, false);
	private static final String TEAMS = "[{\"rank\":1,\"name\":\"Team Bandos\",\"gained\":1284},"
		+ "{\"rank\":2,\"name\":\"Team Zamorak\",\"gained\":1190},{\"rank\":3,\"name\":\"Team Saradomin\",\"gained\":1032}]";
	private static final String NO_STANDINGS = "null";
	private static final String NOT_TAKING_PART = "null";
	private static final String OWN_TEAM_SECOND = ownTeamPlace(14, 80, "Team Zamorak", 2);

	@Test
	public void aRunningBossOfTheWeekShowsItsBossAndTimeLeft()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, 50));

		assertEquals("BOTW", card.getLabel());
		assertEquals("Nex", card.getName());
		assertEquals("3d 20h", card.getPill());
	}

	@Test
	public void aRunningBossOfTheWeekShowsTheTopThreeAndTheMembersOwnPlaceBelow()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, 50));

		assertTrue(card.isRunning());
		assertEquals(List.of("1 MlLF MILKERS 189", "2 I Aizen 65", "3 Booty Crumb 51", "gap", "9 You 22 own"), rows(card));
	}

	@Test
	public void onlyTheTopThreePlacesGetAMedal()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, 50));

		assertEquals(1, card.getRows().get(0).getMedal());
		assertEquals(0, card.getRows().get(4).getMedal());
	}

	@Test
	public void theEventTakesThePictureOfTheClanRankNamedAfterIt()
	{
		assertEquals("Paladin", card(botw(TOP3, OWN_NINTH, 50)).getIconTitle());
		assertNull(card(notRunning("rotm")).getIconTitle());
	}

	@Test
	public void anEventKindGivenAPictureInTheClanConfigTakesThatPicture()
	{
		PanelSettings settings = settings(ONE_OFF_KINDS, Map.of("rotm", "Raider", "unique", "Wizard"));

		assertEquals("Raider", cards(settings, true, notRunning("rotm")).get(0).getIconTitle());
		assertEquals("Wizard", cards(settings, true, sweatfest(NOT_TAKING_PART)).get(0).getIconTitle());
	}

	@Test
	public void thePictureTheClanConfigGivesAKindGoesBeforeTheRankNamedAfterIt()
	{
		PanelSettings settings = settings(ONE_OFF_KINDS, Map.of("botw", "Skulled"));

		assertEquals("Skulled", cards(settings, true, botw(TOP3, OWN_NINTH, 50)).get(0).getIconTitle());
	}

	@Test
	public void anEventKindWithNoPictureAnywhereGetsNoneSoThePanelDrawsItsOwnSign()
	{
		assertNull(card(sweatfest(NOT_TAKING_PART)).getIconTitle());
	}

	@Test
	public void theMinimumBarShowsHowFarTheMemberIsFromCounting()
	{
		EventCard.Minimum minimum = card(botw(TOP3, OWN_NINTH, 50)).getMinimum();

		assertEquals(0.44, minimum.getFraction(), 0.0001);
		assertEquals("22 of 50 kills to count", minimum.getText());
		assertFalse(minimum.isReached());
	}

	@Test
	public void aReachedMinimumShowsAFullBarAndSaysSo()
	{
		EventCard.Minimum minimum = card(botw(TOP3, ownPlace(41, 312000, true), 300000)).getMinimum();

		assertEquals(1.0, minimum.getFraction(), 0);
		assertEquals("300k kills reached", minimum.getText());
		assertTrue(minimum.isReached());
	}

	@Test
	public void aMemberWhoHasNotTakenPartSeesTheWholeMinimumAhead()
	{
		EventCard card = card(botw(TOP3, NOT_TAKING_PART, 50));

		assertEquals("0 of 50 kills to count", card.getMinimum().getText());
		assertEquals(0.0, card.getMinimum().getFraction(), 0);
		assertEquals(List.of("1 MlLF MILKERS 189", "2 I Aizen 65", "3 Booty Crumb 51"), rows(card));
	}

	@Test
	public void theMinimumIsCountedInTheUnitOfTheCompetition()
	{
		assertEquals("22 of 50 xp to count", card(botw(TOP3, OWN_NINTH, 50).replace("\"metric\":\"nex\"", "\"metric\":\"farming\"")).getMinimum().getText());
		assertEquals("22 of 50 completions to count",
			card(botw(TOP3, OWN_NINTH, 50).replace("\"metric\":\"nex\"", "\"metric\":\"clue_scrolls_all\"")).getMinimum().getText());
	}

	@Test
	public void theMinimumHasNoUnitWhenTheCompetitionCountsSomethingThePluginCannotName()
	{
		assertEquals("22 of 50 to count", card(botw(TOP3, OWN_NINTH, 50).replace("\"metric\":\"nex\"", "\"metric\":\"ehb\"")).getMinimum().getText());
		assertEquals("22 of 50 to count", card(botw(TOP3, OWN_NINTH, 50).replace("\"metric\":\"nex\",", "")).getMinimum().getText());
	}

	@Test
	public void aPlaceBelowTheTopThreeIsLabelledYouSinceItMayBeAnAltsPlace()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, null));

		assertEquals("You", card.getRows().get(4).getName());
	}

	@Test
	public void anEventWithoutAMinimumHasNoMinimumBar()
	{
		assertNull(card(botw(TOP3, OWN_NINTH, null)).getMinimum());
	}

	@Test
	public void aMemberInTheTopThreeIsMarkedThereAlsoWhenAnAltHoldsThePlace()
	{
		EventCard card = card(botw(TOP3.replace("I Aizen", "amu_alt"), ownPlace(2, 65, true), null));

		assertEquals(List.of("1 MlLF MILKERS 189", "2 amu_alt (you) 65 own", "3 Booty Crumb 51"), rows(card));
	}

	@Test
	public void theWiseOldManAndWebsiteLinksAreOfferedWithTheSitesNameAsLabel()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, 50));

		assertEquals(List.of("Wise Old Man https://wiseoldman.net/competitions/167303", "slayclan.net https://www.slayclan.net/botw"),
			card.getLinks().stream().map(link -> link.getLabel() + " " + link.getUrl()).collect(Collectors.toList()));
	}

	@Test
	public void aCompetitionLinkOutsideWiseOldManIsLabelledWithItsOwnSite()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, 50)
			.replace("https://wiseoldman.net/competitions/167303", "https://www.templeosrs.com/competitions/167303"));

		assertEquals("templeosrs.com", card.getLinks().get(0).getLabel());
	}

	@Test
	public void aLinkThatIsNotHttpsIsNeverOffered()
	{
		EventCard card = card(botw(TOP3, OWN_NINTH, 50)
			.replace("https://wiseoldman.net/competitions/167303", "http://wiseoldman.net/competitions/167303")
			.replace("https://www.slayclan.net/botw", "file:///C:/Windows/system32/calc.exe"));

		assertTrue(card.getLinks().isEmpty());
	}

	@Test
	public void anEventKindWithNothingRunningSaysSoAndKeepsTheWebsiteLink()
	{
		EventCard card = card(notRunning("rotm").replace("\"website\":null", "\"website\":\"https://www.slayclan.net/rotm\""));

		assertFalse(card.isRunning());
		assertEquals("No active ROTM", card.getPill());
		assertEquals(List.of("slayclan.net"), card.getLinks().stream().map(EventCard.Link::getLabel).collect(Collectors.toList()));
	}

	@Test
	public void anEventKindWithNothingRunningShowsOnlyItsKindWithoutStandingsOrMinimum()
	{
		EventCard card = card(notRunning("rotm"));

		assertEquals("ROTM", card.getLabel());
		assertTrue(card.getRows().isEmpty());
		assertNull(card.getMinimum());
	}

	@Test
	public void anotherCompetitionShowsItsOwnTitleAsATeamEvent()
	{
		EventCard card = card(sweatfest(OWN_TEAM_SECOND));

		assertEquals("Sweatfest - PvM Bingo", card.getLabel());
		assertEquals("", card.getName());
		assertEquals("Team event · team standings", card.getSubtitle());
	}

	@Test
	public void aTeamEventShowsTheTeamStandingsWithTheMembersTeamMarkedAndNoMinimum()
	{
		EventCard card = card(sweatfest(OWN_TEAM_SECOND));

		assertEquals(List.of("1 Team Bandos 1,284", "2 Team Zamorak (yours) 1,190 own", "3 Team Saradomin 1,032"), rows(card));
		assertNull(card.getMinimum());
	}

	@Test
	public void aTeamOutsideTheTopThreeIsShownBelowWithItsPlace()
	{
		EventCard card = card(sweatfest(ownTeamPlace(70, 8, "Team Guthix", 5)));

		assertEquals(List.of("1 Team Bandos 1,284", "2 Team Zamorak 1,190", "3 Team Saradomin 1,032", "gap", "5 Team Guthix (yours)  own"),
			rows(card));
	}

	@Test
	public void anEventWithADropBonusSaysWhatTakingPartGives()
	{
		assertEquals("2x drops for taking part", card(sweatfest(NOT_TAKING_PART)).getDropBonus());
		assertEquals("", card(botw(TOP3, OWN_NINTH, 50)).getDropBonus());
	}

	@Test
	public void standingsTheBotHasNotLoadedYetAreAnnouncedInsteadOfShownEmpty()
	{
		EventCard card = card(botw(NO_STANDINGS, NOT_TAKING_PART, 50).replace("\"resultsLoaded\":true", "\"resultsLoaded\":false"));

		assertEquals("Standings are loading", card.getNote());
		assertTrue(card.getRows().isEmpty());
		assertNull(card.getMinimum());
	}

	@Test
	public void standingsTheBotCouldNotGetFromWiseOldManAreSaidToBeNotFetched()
	{
		EventCard card = card(botw(NO_STANDINGS, NOT_TAKING_PART, 50).replace("\"resultsLoaded\":true", "\"resultsLoaded\":false,\"resultsFailed\":true"));

		assertEquals("Standings could not be fetched", card.getNote());
	}

	@Test
	public void standingsNotLoadedWhileTheBotCannotBeReachedAreSaidToBeNotFetchedInsteadOfLoading()
	{
		String notLoaded = botw(NO_STANDINGS, NOT_TAKING_PART, 50).replace("\"resultsLoaded\":true", "\"resultsLoaded\":false");

		assertEquals("Standings could not be fetched", cards(SETTINGS, false, notLoaded).get(0).getNote());
	}

	@Test
	public void theLastStandingsTheBotGaveStayShownWhileItCannotBeReached()
	{
		EventCard card = cards(SETTINGS, false, botw(TOP3, OWN_NINTH, 50)).get(0);

		assertEquals("", card.getNote());
		assertEquals(5, card.getRows().size());
	}

	@Test
	public void theNoActiveCardIsHiddenWhileAnEventOfThatKindRuns()
	{
		List<EventCard> cards = cards(SETTINGS, true, notRunning("botw"), botw(TOP3, OWN_NINTH, 50));

		assertEquals(List.of("BOTW 3d 20h"), labelsAndPills(cards));
	}

	@Test
	public void theNoActiveCardIsHiddenWhileARunningEventIsTitledAfterThatKind()
	{
		String obor = sweatfest(NOT_TAKING_PART).replace("Sweatfest - PvM Bingo", "BOTW - Obor");

		List<EventCard> cards = cards(SETTINGS, true, notRunning("botw"), notRunning("sotw"), obor);

		assertEquals(List.of("SOTW No active SOTW", "BOTW - Obor 2d 4h"), labelsAndPills(cards));
	}

	@Test
	public void everyEventTheBotSendsGetsACardInTheBotsOrder()
	{
		List<EventCard> cards = cards(SETTINGS, true, botw(TOP3, OWN_NINTH, 50), notRunning("sotw"), sweatfest(NOT_TAKING_PART));

		assertEquals(List.of("BOTW", "SOTW", "Sweatfest - PvM Bingo"), cards.stream().map(EventCard::getLabel).collect(Collectors.toList()));
	}

	@Test
	public void whichKindsGoByTheirOwnTitleComesFromTheClanConfig()
	{
		String seasonal = sweatfest(NOT_TAKING_PART).replace("\"kind\":\"unique\"", "\"kind\":\"Seasonal\"");

		List<EventCard> cards = cards(settings(List.of("seasonal"), Map.of()), true, sweatfest(NOT_TAKING_PART), seasonal);

		assertEquals(List.of("UNIQUE", "Sweatfest - PvM Bingo"), cards.stream().map(EventCard::getLabel).collect(Collectors.toList()));
	}

	private static EventCard card(String eventJson)
	{
		return cards(SETTINGS, true, eventJson).get(0);
	}

	private static List<EventCard> cards(PanelSettings settings, boolean botReached, String... eventsJson)
	{
		String events = "[" + String.join(",", eventsJson) + "]";
		PanelSources sources = PanelSources.builder().member(PanelJson.withEvents(events)).now(NOW).botReached(botReached).build();
		return EventCards.of(sources, ranks(), settings);
	}

	private static PanelSettings settings(List<String> oneOffKinds, Map<String, String> eventIcons)
	{
		return new PanelSettings("Manual", oneOffKinds, "", null, eventIcons);
	}

	private static List<String> labelsAndPills(List<EventCard> cards)
	{
		return cards.stream().map(card -> card.getLabel() + " " + card.getPill()).collect(Collectors.toList());
	}

	private static List<ClanRankDefinition> ranks()
	{
		ClanRankDefinition hero = new ClanRankDefinition();
		hero.setName("Hero");
		hero.setIcon("Colonel");
		ClanRankDefinition bossOfTheWeek = new ClanRankDefinition();
		bossOfTheWeek.setName("Boss of the Week");
		bossOfTheWeek.setIcon("Paladin");
		return List.of(hero, bossOfTheWeek);
	}

	private static String botw(String top3, String own, Integer minimum)
	{
		return "{\"running\":true,\"id\":\"167303\",\"title\":\"BOTW - Nex\",\"kind\":\"botw\",\"type\":\"classic\",\"metric\":\"nex\","
			+ "\"startsAt\":\"2026-11-23T06:00:00.000Z\",\"endsAt\":\"2026-12-02T06:00:00.000Z\",\"minimum\":" + minimum + ",\"dropBonus\":1,"
			+ "\"links\":{\"wiseOldMan\":\"https://wiseoldman.net/competitions/167303\",\"website\":\"https://www.slayclan.net/botw\"},"
			+ "\"resultsLoaded\":true,\"top3\":" + top3 + ",\"own\":" + own + "}";
	}

	private static String sweatfest(String own)
	{
		return "{\"running\":true,\"id\":\"160009\",\"title\":\"Sweatfest - PvM Bingo\",\"kind\":\"unique\",\"type\":\"team\","
			+ "\"metric\":\"ehb\",\"startsAt\":\"2026-11-20T06:00:00.000Z\",\"endsAt\":\"2026-11-30T14:00:00.000Z\",\"minimum\":null,"
			+ "\"dropBonus\":2,\"links\":{\"wiseOldMan\":\"https://wiseoldman.net/competitions/160009\",\"website\":null},"
			+ "\"resultsLoaded\":true,\"top3\":" + TEAMS + ",\"own\":" + own + "}";
	}

	private static String notRunning(String kind)
	{
		return "{\"kind\":\"" + kind + "\",\"running\":false,\"links\":{\"website\":null}}";
	}

	private static String ownPlace(int rank, int gained, boolean reachedMinimum)
	{
		return "{\"rank\":" + rank + ",\"gained\":" + gained + ",\"reachedMinimum\":" + reachedMinimum + ",\"team\":null,\"teamRank\":null}";
	}

	private static String ownTeamPlace(int rank, int gained, String team, int teamRank)
	{
		return "{\"rank\":" + rank + ",\"gained\":" + gained + ",\"reachedMinimum\":null,\"team\":\"" + team + "\",\"teamRank\":" + teamRank + "}";
	}

	private static List<String> rows(EventCard card)
	{
		return card.getRows().stream()
			.map(row -> row.isGap() ? "gap" : row.getPlace() + " " + row.getName() + " " + row.getScore() + (row.isOwn() ? " own" : ""))
			.collect(Collectors.toList());
	}
}
