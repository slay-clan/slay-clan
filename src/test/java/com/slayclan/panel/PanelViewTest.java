package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigParser;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PostPayload;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelViewTest
{
	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final String CLAN_CONFIG = "{\"clanName\":\"SlayClan\",\"tasks\":{"
		+ "\"Social\":[{\"id\":\"fire\",\"name\":\"Trial by Fire\",\"trigger\":\"CLOG\",\"points\":20,\"once\":true,\"items\":[\"Fire cape\"]}],"
		+ "\"Repeatable\":[{\"id\":\"raid\",\"name\":\"Clan Raid\",\"trigger\":\"RAID:*\",\"points\":10}]},"
		+ "\"ranks\":[{\"name\":\"Hero\",\"icon\":\"Colonel\"},{\"name\":\"Legend\",\"icon\":\"Brigadier\"},"
		+ "{\"name\":\"Alt Account\",\"icon\":\"Serenist\",\"alt\":true}]}";

	private final RemoteConfig config = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG).orElseThrow();

	@Test
	public void theRankAndTheNextRankTakeTheirPicturesFromTheClanConfig()
	{
		PanelView view = view(config, "Amu2e");

		assertEquals("Colonel", view.getRankIconTitle());
		assertEquals("Brigadier", view.getNextRankIconTitle());
		assertEquals("9,807", view.getPoints());
	}

	@Test
	public void loggedInOnAnAltThePictureIsTheClansAltRank()
	{
		PanelView view = view(config, "Amu Alt");

		assertEquals("Alt Account", view.getAccounts().getRankName());
		assertEquals("Serenist", view.getRankIconTitle());
		assertEquals("Colonel", view.getMainRankIconTitle());
	}

	@Test
	public void everyTierOfTheClanConfigIsReadyForTheTasksTab()
	{
		PanelView view = view(config, "Amu2e");

		assertEquals(List.of("Social", "Repeatable"), new ArrayList<>(view.getTiers().keySet()));
		assertEquals("1 of 1 done · 20 points", view.getTiers().get("Social").getSummary());
	}

	@Test
	public void withoutAClanConfigTheNumbersStillShowButNoTasksOrPictures()
	{
		PanelView view = view(null, "Amu2e");

		assertTrue(view.getTiers().isEmpty());
		assertNull(view.getRankIconTitle());
		assertNull(view.getNextRankIconTitle());
		assertEquals("Hero", view.getAccounts().getRankName());
	}

	@Test
	public void thePicturesToFetchAreEveryTitleThePanelDrawsOnce()
	{
		PanelView view = PanelView.of(sources(PanelJson.withEvents("[{\"kind\":\"aa\",\"running\":false}]"), config, "Amu Alt").build());

		assertEquals(List.of("Serenist", "Colonel", "Brigadier"), new ArrayList<>(view.iconTitles()));
	}

	@Test
	public void postsWaitingInThePluginAndForStaffAreBothListed()
	{
		PendingPost kept = new PendingPost("2026-11-28T09:00:00Z",
			new PostPayload("drop", "0123456789abcdef", "Amu2e", null, "2026-11-28T09:00:00Z", Map.of("Item", "Dragon warhammer"), null, null));

		PanelView view = PanelView.of(sources(PanelJson.member(), config, "Amu2e").keptPosts(List.of(kept)).secondsUntilRetry(OptionalLong.of(120)).build());

		assertEquals(4, view.getYourPosts().size());
		assertEquals(new WaitingPosts.YourPost("Drop · Dragon warhammer", null, WaitingPosts.Stage.IN_PLUGIN, "retry 2 min"),
			view.getYourPosts().get(3));
	}

	@Test
	public void theAltRankIsTheOneTheClanConfigMarksWhateverItIsCalled()
	{
		RemoteConfig marked = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG
			.replace("{\"name\":\"Alt Account\",\"icon\":\"Serenist\",\"alt\":true}",
				"{\"name\":\"Alt Account\",\"icon\":\"Serenist\"},{\"name\":\"Second Account\",\"icon\":\"Maxed\",\"alt\":true}")).orElseThrow();

		PanelView view = view(marked, "Amu Alt");

		assertEquals("Second Account", view.getAccounts().getRankName());
		assertEquals("Maxed", view.getRankIconTitle());
	}

	@Test
	public void aRankThatIsOnlyNamedAltAccountIsNotTheAltRank()
	{
		RemoteConfig unmarked = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG.replace(",\"alt\":true", "")).orElseThrow();

		PanelView view = view(unmarked, "Amu Alt");

		assertEquals("Hero", view.getAccounts().getRankName());
		assertEquals("Colonel", view.getRankIconTitle());
	}

	@Test
	public void theHandGivenCategoryAndTheOneOffEventKindsFollowTheClanConfig()
	{
		RemoteConfig renamed = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG
			.replace("\"ranks\"", "\"panel\":{\"manualCategory\":\"Clan Tasks\",\"oneOffEventKinds\":[\"botw\"]},\"ranks\"")).orElseThrow();

		PanelView view = PanelView.of(sources(PanelJson.withEvents("[{\"running\":true,\"title\":\"BOTW - Nex\",\"kind\":\"botw\"}]"), renamed, "Amu2e").build());

		assertEquals("Manual awards", view.getCategories().getEarning().get(2).getName());
		assertEquals("2,180", view.getCategories().getEarning().get(2).getPoints());
		assertEquals("BOTW - Nex", view.getEvents().get(0).getLabel());
	}

	@Test
	public void theRankUpTextsUseTheChannelFromTheClanConfig()
	{
		RemoteConfig withChannel = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG
			.replace("\"ranks\"", "\"panel\":{\"rankUpChannel\":\"#rank-me\",\"rankUpUrl\":\"https://discord.com/channels/1/2\"},\"ranks\"")).orElseThrow();
		MemberPanel reached = PanelJson.panel(PanelJson.MEMBER.replace("\"total\":9807", "\"total\":11240").replace("\"pointsToGo\":193", "\"pointsToGo\":0"));

		PanelView view = PanelView.of(sources(reached, withChannel, "Amu2e").build());

		assertTrue(view.getRankUp().isReady());
		assertEquals("Ask staff in #rank-me.", view.getRankUp().getFallbackLine());
		assertTrue(view.getRankBar().isReady());
	}

	@Test
	public void aRankWithoutANextRankHasNoRankUpTexts()
	{
		MemberPanel top = PanelJson.panel(PanelJson.MEMBER
			.replace("\"nextRank\":{\"name\":\"Legend\",\"points\":10000,\"pointsToGo\":193}", "\"nextRank\":null"));

		assertNull(PanelView.of(sources(top, config, "Amu2e").build()).getRankUp());
	}

	@Test
	public void aKeptPostThatCannotBeNamedLeavesThePointsAndTasksAndMarksThePanelAsNotComplete()
	{
		List<PendingPost> unreadable = Arrays.asList((PendingPost) null);

		PanelView view = PanelView.of(sources(PanelJson.member(), config, "Amu2e").keptPosts(unreadable).build());

		assertEquals("9,807", view.getPoints());
		assertEquals(List.of("Social", "Repeatable"), new ArrayList<>(view.getTiers().keySet()));
		assertFalse(view.isComplete());
	}

	@Test
	public void aPanelWhereEveryPartCouldBeBuiltIsComplete()
	{
		assertTrue(view(config, "Amu2e").isComplete());
	}

	@Test
	public void keptPostsThatCouldNotBeReadMarkThePanelAsNotComplete()
	{
		PanelView view = PanelView.of(sources(PanelJson.member(), config, "Amu2e").keptPostsRead(false).build());

		assertFalse(view.isComplete());
	}

	private PanelView view(RemoteConfig clanConfig, String loggedInName)
	{
		return PanelView.of(sources(PanelJson.member(), clanConfig, loggedInName).build());
	}

	private static PanelSources.PanelSourcesBuilder sources(MemberPanel member, RemoteConfig clanConfig, String loggedInName)
	{
		return PanelSources.builder().member(member).clanConfig(clanConfig).loggedInName(loggedInName).now(NOW);
	}
}
