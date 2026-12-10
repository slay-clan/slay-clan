package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.time.Instant;
import java.util.List;
import static org.junit.Assert.assertEquals;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class MeTabRankUpStatsTest
{
	private static final String STATS_LINE = "You have 120 EHB and 300 EHP";
	private static final String WISE_OLD_MAN = "{\"line\":\"" + STATS_LINE + "\"}";

	@Test
	public void aMemberStillClimbingSeesTheirNumbersUnderTheRequirementUnderTheBar()
	{
		assertStatsLineRightUnderTheRequirement(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, WISE_OLD_MAN, false));
	}

	@Test
	public void aReadyMemberSeesTheirNumbersUnderTheRequirementInTheReadyBox()
	{
		assertStatsLineRightUnderTheRequirement(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, WISE_OLD_MAN, true));
	}

	@Test
	public void withoutWiseOldManNumbersNoNumbersLineShows()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, null, false)));

		assertEquals(0, texts.stream().filter(text -> PanelTexts.startsWith(text, "You have")).count());
	}

	private static void assertStatsLineRightUnderTheRequirement(MemberPanel member)
	{
		List<String> texts = PanelTexts.of(tabShowing(member));
		String requirement = texts.stream().filter(text -> PanelTexts.startsWith(text, "Also needs")).findFirst().orElseThrow();

		assertEquals(1, texts.stream().filter(STATS_LINE::equals).count());
		assertEquals(texts.indexOf(requirement) + 1, texts.indexOf(STATS_LINE));
	}

	private static MeTab tabShowing(MemberPanel member)
	{
		MeTab tab = new MeTab(link -> { }, rankUp -> { });
		tab.show(PanelView.of(PanelSources.builder().member(member)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
		return tab;
	}
}
