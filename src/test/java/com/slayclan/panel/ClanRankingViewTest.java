package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ClanRankingViewTest
{
	private static final String RANKED = "{\"place\":14,\"of\":182}";

	@Test
	public void aMemberWithPointsSeesTheirPlaceOutOfTheWholeClan()
	{
		ClanRankingView view = ClanRankingView.of(PanelJson.withClanRanking(RANKED), true);

		assertEquals("Clan ranking #14 of 182", view.getText());
		assertFalse(view.isNoPointsYet());
	}

	@Test
	public void aMemberWithoutPointsIsToldTheRankingComesAfterTheFirstPoints()
	{
		ClanRankingView view = ClanRankingView.of(PanelJson.withClanRanking("null"), true);

		assertEquals("Clan ranking after your first points.", view.getText());
		assertTrue(view.isNoPointsYet());
	}

	@Test
	public void withABotThatSendsNoRankingTheRowIsLeftOutInsteadOfClaimingNoPoints()
	{
		assertNull(ClanRankingView.of(PanelJson.member(), true));
	}

	@Test
	public void aMemberWhoHidesTheRankingSeesNoRowEvenWithPoints()
	{
		assertNull(ClanRankingView.of(PanelJson.withClanRanking(RANKED), false));
	}

	@Test
	public void aMemberWhoHidesTheRankingSeesNoRowWithoutPointsEither()
	{
		assertNull(ClanRankingView.of(PanelJson.withClanRanking("null"), false));
	}

	@Test
	public void aBrokenRankingWithoutPlaceOrSizeLeavesTheRowOut()
	{
		assertNull(ClanRankingView.of(PanelJson.withClanRanking("{}"), true));
	}

	@Test
	public void aRankingWithPlaceZeroLeavesTheRowOut()
	{
		assertNull(ClanRankingView.of(PanelJson.withClanRanking("{\"place\":0,\"of\":182}"), true));
	}
}
