package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RankUpStatsTest
{
	private static final PanelSettings SETTINGS = new PanelSettings("Manual", List.of("unique", "none"), "#request-to-rankup", "https://discord.com/channels/1/2", Map.of());

	@Test
	public void theLineTheBotSendsAboutTheMembersProgressIsShownAsWritten()
	{
		assertEquals("You have 120 EHB and 300 EHP", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"line\":\"You have 120 EHB and 300 EHP\"}"));
	}

	@Test
	public void aLineAboutSomethingThePluginHasNeverHeardOfIsShownAsWritten()
	{
		assertEquals("You have 3 of 5 raid capes", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"line\":\"You have 3 of 5 raid capes\"}"));
	}

	@Test
	public void spacesAroundTheBotsLineAreLeftOut()
	{
		assertEquals("You have 120 EHB", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"line\":\"  You have 120 EHB \"}"));
	}

	@Test
	public void numbersSentWithoutAFinishedLineAreNotTurnedIntoALineByThePlugin()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":120,\"ehp\":300}"));
	}

	@Test
	public void noLineWhenTheBotSendsAnEmptyLine()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"line\":\"\"}"));
	}

	@Test
	public void noLineWhenTheBotCouldNotReadWiseOldMan()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "null"));
	}

	@Test
	public void noLineFromAnOlderBotThatSendsNoWiseOldManField()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, null));
	}

	@Test
	public void noLineWhenThereIsNoRequirementToShowItUnder()
	{
		assertEquals("", statsUnderTheBar("", "{\"line\":\"You have 120 EHB and 300 EHP\"}"));
	}

	@Test
	public void aReadyMemberSeesTheSameLineInTheReadyBox()
	{
		MemberPanel panel = PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, "{\"line\":\"You have 120 EHB and 300 EHP\"}", true);

		assertEquals("You have 120 EHB and 300 EHP", RankUp.of(panel, SETTINGS).orElseThrow().getStats());
	}

	@Test
	public void aRankUpBuiltWithoutALineHasAnEmptyOneForThePanelToSkip()
	{
		assertEquals("", RankUp.builder().build().getStats());
	}

	private static String statsUnderTheBar(String note, String wiseOldMan)
	{
		return RankUp.of(PanelJson.withRankUp(note, wiseOldMan, false), SETTINGS).orElseThrow().getStats();
	}
}
