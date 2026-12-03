package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import com.slayclan.notsent.NotSentPost;
import com.slayclan.notsent.NotSentReason;
import java.time.Instant;
import java.util.List;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class MeTabNotSentTest
{
	private static final String EVERYTHING_WENT_OUT = "Every drop and post the plugin saw went out.";
	private static final NotSentPost STACKABLE_SHARD = new NotSentPost("Venator shard", NotSentReason.STACKABLE);
	private static final NotSentPost RAID_WITH_A_STRANGER = new NotSentPost("Clan Raid", NotSentReason.NOT_ALL_CLAN);

	@Test
	public void notSentShowsEachSkippedDropOrPostWithWhyItWasNotSent()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), RAID_WITH_A_STRANGER, STACKABLE_SHARD));

		assertTrue(texts.contains("Not sent"));
		assertTrue(texts.contains("Clan Raid"));
		assertTrue(texts.contains("a non-clan player was in the team"));
		assertTrue(texts.contains("Venator shard"));
		assertTrue(texts.contains("stackable, never counts"));
	}

	@Test
	public void pileOfAStackableItemShowsAsMoreThanOneOfAStackableItem()
	{
		NotSentPost shardPile = new NotSentPost("Venator shard", NotSentReason.STACKABLE_PILE);

		assertTrue(PanelTexts.of(tabShowing(PanelJson.member(), shardPile)).contains("more than one of a stackable item"));
	}

	@Test
	public void theNewestSkippedPostIsListedAtTheTop()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), RAID_WITH_A_STRANGER, STACKABLE_SHARD));

		assertTrue(texts.indexOf("Clan Raid") < texts.indexOf("Venator shard"));
	}

	@Test
	public void notSentSitsRightUnderRecentDecisionsAndAboveClosestToDone()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions("[]"), STACKABLE_SHARD));

		assertTrue(texts.indexOf("Recent decisions") < texts.indexOf("Not sent"));
		assertTrue(texts.indexOf("Not sent") < texts.indexOf("Closest to done"));
	}

	@Test
	public void withNothingSkippedNotSentStillShowsAndSaysEverythingWentOut()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member()));

		assertTrue(texts.contains("Not sent"));
		assertTrue(texts.contains(EVERYTHING_WENT_OUT));
	}

	@Test
	public void withASkippedPostTheEverythingWentOutLineIsHidden()
	{
		assertFalse(PanelTexts.of(tabShowing(PanelJson.member(), STACKABLE_SHARD)).contains(EVERYTHING_WENT_OUT));
	}

	private static MeTab tabShowing(MemberPanel member, NotSentPost... newestFirst)
	{
		MeTab tab = new MeTab(link -> { });
		tab.show(PanelView.of(PanelSources.builder().member(member)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.notSent(List.of(newestFirst))
			.loggedInName("Amu2e").now(Instant.parse("2026-12-03T10:00:00Z")).build()), mock(RankIcons.class));
		return tab;
	}
}
