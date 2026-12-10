package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RankUpWiseOldManRequirementTest
{
	private static final PanelSettings SETTINGS = new PanelSettings("Manual", List.of("unique", "none"), "#request-to-rankup", "https://discord.com/channels/1/2", Map.of());
	private static final String MET = "{\"line\":\"You have 160 EHB and 250 EHP\",\"met\":true}";
	private static final String NOT_MET = "{\"line\":\"You have 91 EHB and 250 EHP, still 59 EHB or 200 EHP to go\",\"met\":false}";
	private static final String UNDECIDED = "{\"line\":\"You have 91 EHB and 250 EHP\"}";
	private static final String NO_NOTE = "";

	@Test
	public void aMemberWithThePointsWhoMeetsTheRequirementIsReadyAndGetsTheButton()
	{
		RankUp rankUp = RankUp.of(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, MET, true), SETTINGS).orElseThrow();

		assertTrue(rankUp.isReady());
		assertEquals("Ask staff for a rank up", rankUp.getButtonLabel());
	}

	@Test
	public void aMemberWithThePointsWhoMissesTheRequirementIsNotReadyAndSeesWhatIsMissingUnderTheBarWithoutAButton()
	{
		RankUp rankUp = RankUp.of(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, NOT_MET, true), SETTINGS).orElseThrow();

		assertFalse(rankUp.isReady());
		assertNull(rankUp.getButtonLabel());
		assertEquals("Also needs 150 EHB or 450 EHP. Ask staff in #request-to-rankup once you meet it.", rankUp.getBarNote());
		assertEquals("You have 91 EHB and 250 EHP, still 59 EHB or 200 EHP to go", rankUp.getStats());
	}

	@Test
	public void aMemberWithThePointsWhoMissesARequirementTheClanSheetDoesNotNameIsToldSoUnderTheBarWithTheirProgress()
	{
		RankUp rankUp = RankUp.of(PanelJson.withRankUp(NO_NOTE, NOT_MET, true), SETTINGS).orElseThrow();

		assertFalse(rankUp.isReady());
		assertEquals("The next rank has a requirement you do not meet yet. Ask staff in #request-to-rankup once you meet it.", rankUp.getBarNote());
		assertEquals("You have 91 EHB and 250 EHP, still 59 EHB or 200 EHP to go", rankUp.getStats());
	}

	@Test
	public void aMemberWithThePointsWhoMissesARequirementWithoutAnyTextFromTheBotIsStillToldWhyThereIsNoButton()
	{
		RankUp rankUp = RankUp.of(PanelJson.withRankUp(NO_NOTE, "{\"met\":false}", true), SETTINGS).orElseThrow();

		assertNull(rankUp.getButtonLabel());
		assertEquals("The next rank has a requirement you do not meet yet. Ask staff in #request-to-rankup once you meet it.", rankUp.getBarNote());
		assertEquals("", rankUp.getStats());
	}

	@Test
	public void aMemberWithThePointsIsReadyWhenTheBotCannotTellWhetherTheRequirementIsMet()
	{
		assertTrue(RankUp.of(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, UNDECIDED, true), SETTINGS).orElseThrow().isReady());
	}

	@Test
	public void aMemberWithThePointsIsReadyWhenWiseOldManCouldNotBeRead()
	{
		assertTrue(RankUp.of(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, "null", true), SETTINGS).orElseThrow().isReady());
	}

	@Test
	public void aMemberWithThePointsWhoMissesTheRequirementSeesAFullBarWithNoPointsToGoInTheClimbingColour()
	{
		RankBar bar = RankBar.of(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, NOT_MET, true)).orElseThrow();

		assertFalse(bar.isReady());
		assertEquals(1.0, bar.getFraction(), 0);
		assertEquals("", bar.getPointsToGo());
	}
}
