package com.slayclan.panel;

import java.util.List;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabClanRankingTest
{
	private static final String RANKED = "{\"place\":14,\"of\":182}";
	private static final String RANKING_LINE = "Clan ranking #14 of 182";
	private static final String NO_POINTS_LINE = "Clan ranking after your first points.";

	@Test
	public void theRankCardShowsThePlaceInTheClan()
	{
		assertTrue(PanelTexts.of(tabShowing(PanelJson.withClanRanking(RANKED))).contains(RANKING_LINE));
	}

	@Test
	public void theRankingRowSitsUnderThePointsAndAboveTheNextRank()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withClanRanking(RANKED)));

		assertTrue(texts.indexOf("clan points") < texts.indexOf(RANKING_LINE));
		assertTrue(texts.indexOf(RANKING_LINE) < texts.indexOf("Next rank"));
	}

	@Test
	public void aMemberWithoutPointsSeesWhenTheRankingStarts()
	{
		assertTrue(PanelTexts.of(tabShowing(PanelJson.withClanRanking("null"))).contains(NO_POINTS_LINE));
	}

	@Test
	public void withABotThatSendsNoRankingNoRankingRowShows()
	{
		assertFalse(showsARankingRow(PanelTexts.of(tabShowing(PanelJson.member()))));
	}

	@Test
	public void aMemberWhoHidesTheRankingSeesNoRankingRowEvenWithPoints()
	{
		assertFalse(showsARankingRow(PanelTexts.of(hiddenRankingTabShowing(PanelJson.withClanRanking(RANKED)))));
	}

	@Test
	public void aMemberWhoHidesTheRankingSeesNoRankingRowWithoutPointsEither()
	{
		assertFalse(showsARankingRow(PanelTexts.of(hiddenRankingTabShowing(PanelJson.withClanRanking("null")))));
	}

	private static boolean showsARankingRow(List<String> texts)
	{
		return texts.stream().anyMatch(MeTabClanRankingTest::isARankingLine);
	}

	private static boolean isARankingLine(String text)
	{
		return text != null && text.startsWith("Clan ranking");
	}

	private static MeTab tabShowing(MemberPanel member)
	{
		return MeTabs.showing(MeTabs.sources(member));
	}

	private static MeTab hiddenRankingTabShowing(MemberPanel member)
	{
		return MeTabs.showing(MeTabs.sources(member).showClanRanking(false));
	}
}
