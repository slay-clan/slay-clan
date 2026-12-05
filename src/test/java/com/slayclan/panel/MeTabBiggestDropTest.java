package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class MeTabBiggestDropTest
{
	private static final String NO_DROP = "No drop worth points in the last 30 days.";
	private static final String SPLIT_DROP = "{\"item\":\"Twisted bow\",\"value\":1100000000,\"share\":275000000,\"date\":\"2026-11-28\",\"source\":\"Chambers of Xeric\"}";
	private static final String DATE_AFTER_SOURCE = " · 28 Nov";
	private static final List<String> DROP_LINES = List.of("Biggest drop", "Twisted bow", "1.1b, your share 275m", "Chambers of Xeric", DATE_AFTER_SOURCE);
	private static final String LONG_SOURCE = "Tombs of Amascut: Expert Mode with the whole team of eight";

	@Test
	public void aLongBossNameIsCutShortWhileTheDateAfterItStaysWhole()
	{
		JLabel date = labelOnLine(longSourceLine(), DATE_AFTER_SOURCE);

		assertEquals(date.getPreferredSize().width, date.getWidth());
	}

	@Test
	public void aBossNameCutShortShowsInFullWhenHovered()
	{
		assertEquals(LONG_SOURCE, labelOnLine(longSourceLine(), LONG_SOURCE).getToolTipText());
	}

	@Test
	public void theDateFollowsAShortBossNameRatherThanTheFarEdge()
	{
		JComponent line = sourceAndDateLineOf(SPLIT_DROP);

		JLabel source = labelOnLine(line, "Chambers of Xeric");
		assertEquals(source.getX() + source.getWidth(), labelOnLine(line, DATE_AFTER_SOURCE).getX());
	}

	@Test
	public void aDropWithoutItsBossShowsOnlyTheDateUnderTheItem()
	{
		JComponent line = sourceAndDateLineOf(SPLIT_DROP.replace(",\"source\":\"Chambers of Xeric\"", ""));

		assertEquals("28 Nov", labelOnLine(line, "28 Nov").getText());
	}

	@Test
	public void biggestDropShowsTheItemItsValueWithTheMembersShareTheBossAndTheDate()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertTrue(texts.containsAll(DROP_LINES));
		assertFalse(texts.contains(NO_DROP));
	}

	@Test
	public void theItemAndItsValueShareTheFirstLineWithTheBossAndDateUnderThem()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertEquals(DROP_LINES, texts.subList(texts.indexOf("Biggest drop"), texts.indexOf("Biggest drop") + DROP_LINES.size()));
	}

	@Test
	public void biggestDropSitsBetweenClosestToDoneAndPointsByCategory()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertTrue(texts.indexOf("Closest to done") < texts.indexOf("Biggest drop"));
		assertTrue(texts.indexOf("Biggest drop") < texts.indexOf("Points by category"));
	}

	@Test
	public void withNoApprovedDropTheBoxStillShowsAndSaysThereWasNone()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop("null")));

		assertTrue(texts.contains("Biggest drop"));
		assertTrue(texts.contains(NO_DROP));
	}

	@Test
	public void withABotThatSendsNoDropTheBiggestDropBoxIsLeftOut()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member()));

		assertFalse(texts.contains("Biggest drop"));
		assertFalse(texts.contains(NO_DROP));
	}

	private static JComponent longSourceLine()
	{
		return sourceAndDateLineOf(SPLIT_DROP.replace("Chambers of Xeric", LONG_SOURCE));
	}

	private static JComponent sourceAndDateLineOf(String dropJson)
	{
		JComponent line = MeTab.sourceAndDateLine(BiggestDropView.of(PanelJson.withBiggestDrop(dropJson)));
		line.setSize(PanelParts.BOX_TEXT_WIDTH, line.getPreferredSize().height);
		line.doLayout();
		return line;
	}

	private static JLabel labelOnLine(JComponent line, String text)
	{
		List<JLabel> labels = line instanceof JLabel ? List.of((JLabel) line) : Arrays.stream(line.getComponents())
			.filter(JLabel.class::isInstance).map(JLabel.class::cast).collect(Collectors.toList());
		return labels.stream().filter(label -> text.equals(label.getText())).findFirst().orElseThrow(() -> new AssertionError("No label " + text + " on the line"));
	}

	private static MeTab tabShowing(MemberPanel member)
	{
		MeTab tab = new MeTab(link -> { });
		tab.show(PanelView.of(PanelSources.builder().member(member)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
		return tab;
	}
}
