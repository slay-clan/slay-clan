package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RankUpTest
{
	private static final String NEXT_RANK = "\"nextRank\":{\"name\":\"Legend\",\"points\":10000,\"pointsToGo\":193}";
	private static final String CHANNEL = "#request-to-rankup";
	private static final String URL = "https://discord.com/channels/1/2";
	private static final PanelSettings WITH_CHANNEL = settings(CHANNEL, URL);
	private static final String NOTE = "Also needs 150 EHB or 450 EHP";

	@Test
	public void aMemberStillClimbingSeesNoRankUpTexts()
	{
		RankUp rankUp = RankUp.of(PanelJson.member(), WITH_CHANNEL).orElseThrow();

		assertFalse(rankUp.isReady());
		assertEquals("", rankUp.getBarNote());
	}

	@Test
	public void theNextRanksExtraRequirementIsShownUnderTheBarWithWhereToAsk()
	{
		RankUp rankUp = RankUp.of(climbing(NOTE + "."), WITH_CHANNEL).orElseThrow();

		assertEquals("Also needs 150 EHB or 450 EHP. Ask staff in #request-to-rankup once you meet it.", rankUp.getBarNote());
		assertFalse(rankUp.isReady());
	}

	@Test
	public void aRequirementWrittenWithoutAFullStopStillReadsAsASentence()
	{
		assertEquals("Also needs 150 EHB or 450 EHP. Ask staff in #request-to-rankup once you meet it.",
			RankUp.of(climbing(NOTE), WITH_CHANNEL).orElseThrow().getBarNote());
	}

	@Test
	public void withoutAChannelInTheClanConfigTheWordingNamesNoChannel()
	{
		assertEquals("Also needs 150 EHB or 450 EHP. Ask staff for a rank up once you meet it.",
			RankUp.of(climbing(NOTE), settings("", null)).orElseThrow().getBarNote());
	}

	@Test
	public void aMemberWhoReachedThePointsIsReadyAndGetsAButtonThatAsksStaffWithTheChannelLinkKeptForAnOlderBot()
	{
		RankUp rankUp = RankUp.of(reached(""), WITH_CHANNEL).orElseThrow();

		assertTrue(rankUp.isReady());
		assertEquals("Ask staff for a rank up", rankUp.getButtonLabel());
		assertEquals(URL, rankUp.getFallbackUrl());
	}

	@Test
	public void aReadyMemberWithoutAnExtraRequirementSeesNoNote()
	{
		RankUp rankUp = RankUp.of(reached(""), WITH_CHANNEL).orElseThrow();

		assertEquals("", rankUp.getBarNote());
		assertEquals("", rankUp.getReadyNote());
	}

	@Test
	public void aReadyMemberWithAnExtraRequirementSeesItInTheReadyBoxInsteadOfUnderTheBar()
	{
		RankUp rankUp = RankUp.of(reached(NOTE), WITH_CHANNEL).orElseThrow();

		assertTrue(rankUp.isReady());
		assertEquals("", rankUp.getBarNote());
		assertEquals("Also needs 150 EHB or 450 EHP. Ask staff once you meet it.", rankUp.getReadyNote());
	}

	@Test
	public void withoutALinkInTheClanConfigTheReadyBoxStillHasTheButtonAndNoLinkForAnOlderBot()
	{
		RankUp rankUp = RankUp.of(reached(""), settings(CHANNEL, null)).orElseThrow();

		assertTrue(rankUp.isReady());
		assertEquals("Ask staff for a rank up", rankUp.getButtonLabel());
		assertNull(rankUp.getFallbackUrl());
	}

	@Test
	public void aReadyMemberWithoutALinkIsToldWhichChannelToAskInWhenAnOlderBotCannotTakeTheRequest()
	{
		assertEquals("Ask staff in #request-to-rankup.", RankUp.of(reached(""), settings(CHANNEL, null)).orElseThrow().getFallbackLine());
	}

	@Test
	public void aReadyMemberWithNeitherLinkNorChannelIsToldToAskStaffWhenAnOlderBotCannotTakeTheRequest()
	{
		assertEquals("Ask staff for a rank up.", RankUp.of(reached(""), settings("", null)).orElseThrow().getFallbackLine());
	}

	@Test
	public void aReadyMemberWithoutALinkButWithAnExtraRequirementIsToldToAskOnceTheyMeetIt()
	{
		assertEquals("Also needs 150 EHB or 450 EHP. Ask staff once you meet it.",
			RankUp.of(reached(NOTE), settings(CHANNEL, null)).orElseThrow().getReadyNote());
	}

	@Test
	public void theButtonReadsTheSameWithOrWithoutAChannelName()
	{
		assertEquals("Ask staff for a rank up", RankUp.of(reached(""), settings("", URL)).orElseThrow().getButtonLabel());
	}

	@Test
	public void anOlderBotThatLeavesOutThePointsToGoDoesNotMakeAClimbingMemberReady()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace(",\"pointsToGo\":193", ""));

		assertFalse(RankUp.of(panel, WITH_CHANNEL).orElseThrow().isReady());
	}

	@Test
	public void aRankThatIsNotReachedByPointsHasNoRankUpTexts()
	{
		assertEquals(Optional.empty(), RankUp.of(PanelJson.panel(PanelJson.MEMBER.replace(NEXT_RANK, "\"nextRank\":null")), WITH_CHANNEL));
	}

	private static MemberPanel climbing(String note)
	{
		return PanelJson.panel(PanelJson.MEMBER.replace(NEXT_RANK, NEXT_RANK.replace("}", ",\"note\":\"" + note + "\"}")));
	}

	private static MemberPanel reached(String note)
	{
		return PanelJson.panel(PanelJson.MEMBER.replace("\"total\":9807", "\"total\":11240")
			.replace(NEXT_RANK, NEXT_RANK.replace("\"pointsToGo\":193", "\"pointsToGo\":0").replace("}", ",\"note\":\"" + note + "\"}")));
	}

	private static PanelSettings settings(String channel, String url)
	{
		return new PanelSettings("Manual", List.of("unique", "none"), channel, url, Map.of());
	}
}
