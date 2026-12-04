package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.time.Instant;
import java.util.List;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class MeTabClanRankingTest
{
	private static final String RANKING_LINE = "Clan ranking #14 of 182";
	private static final String NO_POINTS_LINE = "Clan ranking after your first points.";

	@Test
	public void theRankCardShowsThePlaceInTheClan()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withClanRanking("{\"place\":14,\"of\":182}"), true));

		assertTrue(texts.contains(RANKING_LINE));
	}

	@Test
	public void theRankingRowSitsUnderThePointsAndAboveTheNextRank()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withClanRanking("{\"place\":14,\"of\":182}"), true));

		assertTrue(texts.indexOf("clan points") < texts.indexOf(RANKING_LINE));
		assertTrue(texts.indexOf(RANKING_LINE) < texts.indexOf("Next rank"));
	}

	@Test
	public void aMemberWithoutPointsSeesWhenTheRankingStarts()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withClanRanking("null"), true));

		assertTrue(texts.contains(NO_POINTS_LINE));
	}

	@Test
	public void withABotThatSendsNoRankingNeitherLineShows()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), true));

		assertFalse(texts.contains(NO_POINTS_LINE));
		assertFalse(texts.stream().anyMatch(text -> text != null && text.startsWith("Clan ranking")));
	}

	@Test
	public void aMemberWhoHidesTheRankingSeesNoRankingRow()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withClanRanking("{\"place\":14,\"of\":182}"), false));

		assertFalse(texts.stream().anyMatch(text -> text != null && text.startsWith("Clan ranking")));
	}

	private static MeTab tabShowing(MemberPanel member, boolean showClanRanking)
	{
		MeTab tab = new MeTab(link -> { });
		tab.show(PanelView.of(PanelSources.builder().member(member).showClanRanking(showClanRanking)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
		return tab;
	}
}
