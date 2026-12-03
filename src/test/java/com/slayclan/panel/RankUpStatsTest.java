package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.List;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RankUpStatsTest
{
	private static final PanelSettings SETTINGS = new PanelSettings("Manual", List.of("unique", "none"), "#request-to-rankup", "https://discord.com/channels/1/2");

	@Test
	public void aRequirementWithWiseOldManNumbersGetsALineWithTheMembersEhbAndEhp()
	{
		assertEquals("You have 120 EHB and 300 EHP", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":120,\"ehp\":300}"));
	}

	@Test
	public void theNumbersAreRoundedDownAndShownWithThousandsSeparators()
	{
		assertEquals("You have 1,234 EHB and 299 EHP", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":1234.9,\"ehp\":299.99}"));
	}

	@Test
	public void whenWiseOldManKnowsOnlyTheEhbOnlyThatIsShown()
	{
		assertEquals("You have 120 EHB", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":120,\"ehp\":null}"));
	}

	@Test
	public void whenWiseOldManKnowsOnlyTheEhpOnlyThatIsShown()
	{
		assertEquals("You have 300 EHP", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":null,\"ehp\":300}"));
	}

	@Test
	public void aMemberWithZeroEhbIsToldSoInsteadOfNothing()
	{
		assertEquals("You have 0 EHB and 12 EHP", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":0,\"ehp\":12.5}"));
	}

	@Test
	public void noLineWhenTheBotCouldNotReadWiseOldMan()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "null"));
	}

	@Test
	public void noLineWhenBothNumbersAreMissing()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, "{\"ehb\":null,\"ehp\":null}"));
	}

	@Test
	public void noLineFromAnOlderBotThatSendsNoWiseOldManField()
	{
		assertEquals("", statsUnderTheBar(PanelJson.RANK_UP_NOTE, null));
	}

	@Test
	public void noLineWhenThereIsNoRequirementToShowItUnder()
	{
		assertEquals("", statsUnderTheBar("", "{\"ehb\":120,\"ehp\":300}"));
	}

	@Test
	public void aReadyMemberSeesTheSameLineInTheReadyBox()
	{
		MemberPanel panel = PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, "{\"ehb\":120,\"ehp\":300}", true);

		assertEquals("You have 120 EHB and 300 EHP", RankUp.of(panel, SETTINGS).orElseThrow().getStats());
	}

	private static String statsUnderTheBar(String note, String wiseOldMan)
	{
		return RankUp.of(PanelJson.withRankUp(note, wiseOldMan, false), SETTINGS).orElseThrow().getStats();
	}
}
