package com.slayclan.panel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabBiggestDropTest
{
	private static final String NO_DROP = "No drop worth points in the last 30 days.";
	private static final String SPLIT_DROP = "{\"item\":\"Twisted bow\",\"value\":1100000000,\"share\":275000000,\"date\":\"2026-11-28\",\"source\":\"Chambers of Xeric\"}";
	private static final String DATE_AFTER_SOURCE = " · Nov 28";
	private static final String TITLE = "Biggest drop · last 30 days";
	private static final List<String> DROP_LINES = List.of(TITLE, "Twisted bow", "1.1b", "Chambers of Xeric", DATE_AFTER_SOURCE);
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

		assertEquals("Nov 28", labelOnLine(line, "Nov 28").getText());
	}

	@Test
	public void biggestDropShowsTheItemItsWholeValueTheBossAndTheDateUnderALast30DaysTitle()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertTrue(texts.containsAll(DROP_LINES));
		assertFalse(texts.contains(NO_DROP));
	}

	@Test
	public void theItemAndItsValueShareTheFirstLineWithTheBossAndDateUnderThem()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertEquals(DROP_LINES, texts.subList(texts.indexOf(TITLE), texts.indexOf(TITLE) + DROP_LINES.size()));
	}

	@Test
	public void biggestDropSitsBetweenClosestToDoneAndPointsByCategory()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertTrue(texts.indexOf("Closest to done") < texts.indexOf(TITLE));
		assertTrue(texts.indexOf(TITLE) < texts.indexOf("Points by category"));
	}

	@Test
	public void withNoApprovedDropTheBoxStillShowsAndSaysThereWasNone()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop("null")));

		assertTrue(texts.contains(TITLE));
		assertTrue(texts.contains(NO_DROP));
	}

	@Test
	public void withABotThatSendsNoDropTheBiggestDropBoxIsLeftOut()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member()));

		assertFalse(texts.contains(TITLE));
		assertFalse(texts.contains(NO_DROP));
	}

	@Test
	public void theValueSitsAtTheRightEdgeOfTheItemLine()
	{
		JLabel value = labelIn(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)), "1.1b");

		assertEquals(BorderLayout.EAST, ((BorderLayout) value.getParent().getLayout()).getConstraints(value));
	}

	@Test
	public void hoveringTheValueOfASplitDropShowsTheMembersShare()
	{
		assertEquals("Your share 275m", labelIn(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)), "1.1b").getToolTipText());
	}

	@Test
	public void aDropTheMemberKeptWholeHasNoShareToShowWhenHoveringTheValue()
	{
		String wholeDrop = SPLIT_DROP.replace("\"share\":275000000", "\"share\":1100000000");

		assertNull(labelIn(tabShowing(PanelJson.withBiggestDrop(wholeDrop)), "1.1b").getToolTipText());
	}

	@Test
	public void theItemNameIsPlainTextInThePanelTextColourAndShowsInFullWhenHovered()
	{
		JLabel item = labelIn(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)), "Twisted bow");

		assertFalse(item.getFont().isBold());
		assertEquals(PanelColors.TEXT, item.getForeground());
		assertEquals("Twisted bow", item.getToolTipText());
	}

	@Test
	public void theValueIsDrawnInGold()
	{
		assertEquals(PanelColors.RANK_GOLD, labelIn(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)), "1.1b").getForeground());
	}

	private static JLabel labelIn(Container container, String text)
	{
		return labels(container).stream().filter(label -> text.equals(label.getText())).findFirst()
			.orElseThrow(() -> new AssertionError("No label " + text));
	}

	private static List<JLabel> labels(Container container)
	{
		List<JLabel> found = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (child instanceof JLabel)
			{
				found.add((JLabel) child);
			}
			if (child instanceof Container)
			{
				found.addAll(labels((Container) child));
			}
		}
		return found;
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
		return MeTabs.showing(MeTabs.sources(member));
	}
}
