package com.slayclan.panel;

import com.google.gson.Gson;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import javax.swing.text.JTextComponent;
import com.slayclan.config.RemoteConfigParser;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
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
		assertStatsLineRightUnderTheRequirement(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, WISE_OLD_MAN, false), "Needs");
	}

	@Test
	public void aReadyMemberSeesTheirNumbersUnderTheRequirementInTheReadyBox()
	{
		assertStatsLineRightUnderTheRequirement(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, WISE_OLD_MAN, true), "150 EHB");
	}

	@Test
	public void withoutWiseOldManNumbersNoNumbersLineShows()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, null, false)));

		assertEquals(0, texts.stream().filter(text -> PanelTexts.startsWith(text, "You have")).count());
	}

	@Test
	public void theRequirementUnderTheBarIsInNormalTextColourAndTheNumbersLineStaysGrey()
	{
		MeTab tab = tabShowing(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, WISE_OLD_MAN, false));

		assertEquals(PanelColors.TEXT, colourOf(tab, "Needs 150 EHB or 450 EHP"));
		assertEquals(PanelColors.MUTED, colourOf(tab, STATS_LINE));
	}

	private static Color colourOf(Container container, String text)
	{
		return allComponentsIn(container).filter(component -> showsText(component, text)).findFirst()
			.map(Component::getForeground).orElse(null);
	}

	private static Stream<Component> allComponentsIn(Container container)
	{
		return Arrays.stream(container.getComponents())
			.flatMap(child -> child instanceof Container ? Stream.concat(Stream.of(child), allComponentsIn((Container) child)) : Stream.of(child));
	}

	private static boolean showsText(Component component, String text)
	{
		return component instanceof JTextComponent && text.equals(((JTextComponent) component).getText());
	}

	private static void assertStatsLineRightUnderTheRequirement(MemberPanel member, String requirementStart)
	{
		List<String> texts = PanelTexts.of(tabShowing(member));
		String requirement = texts.stream().filter(text -> PanelTexts.startsWith(text, requirementStart)).findFirst().orElseThrow();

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
