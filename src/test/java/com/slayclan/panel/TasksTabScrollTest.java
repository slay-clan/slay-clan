package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assume.assumeFalse;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class TasksTabScrollTest
{
	private static final int VIEWPORT_HEIGHT = 300;

	private final OpenPanel panel = new OpenPanel();
	private final JScrollPane scroll = panel.scrollPane();
	private PanelView view;

	@Before
	public void showTheTasksTab()
	{
		view = PanelView.of(PanelSources.builder().member(PanelJson.member()).clanConfig(clanConfig())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build());
		panel.showNumbers(view, mock(RankIcons.class));
		button("Tasks").doClick();
		layOut();
	}

	@Test
	public void choosingAnotherTierLeavesTheScrollPositionWhereItWas()
	{
		int chipsBelowTheTop = 40;
		scrollTo(chipsBelowTheTop);
		JButton speed = button("Speed");

		speed.doClick();
		layOut();

		assertEquals(new Point(0, chipsBelowTheTop), scroll.getViewport().getViewPosition());
	}

	@Test
	public void choosingTiersOneAfterTheOtherNeverMovesTheScroll()
	{
		scrollTo(40);

		for (String tier : List.of("Speed", "Social", "Speed", "Social"))
		{
			button(tier).doClick();
			layOut();
			assertEquals(new Point(0, 40), scroll.getViewport().getViewPosition());
		}
	}

	@Test
	public void theChipsStayWhereTheMemberClickedThemWhenTheTierIsLongerOrShorter()
	{
		scrollTo(40);
		int chipTop = chipTop("Speed");

		button("Speed").doClick();
		layOut();

		assertEquals(chipTop, chipTop("Speed"));
	}

	@Test
	public void theRefreshEverySoOftenLeavesTheScrollPositionWhereItWas()
	{
		button("Speed").doClick();
		layOut();
		scrollTo(60);

		panel.showNumbers(view, mock(RankIcons.class));
		layOut();

		assertEquals(new Point(0, 60), scroll.getViewport().getViewPosition());
	}

	@Test
	public void aFocusedTierChipDoesNotSendTheScrollToTheBottomWhenItIsClicked() throws Exception
	{
		assumeFalse(GraphicsEnvironment.isHeadless());
		JFrame frame = new JFrame();
		frame.add(scroll);
		frame.setSize(PanelParts.CONTENT_WIDTH + 40, VIEWPORT_HEIGHT);
		frame.setVisible(true);
		try
		{
			SwingUtilities.invokeAndWait(() -> scroll.getViewport().setViewPosition(new Point(0, 40)));
			for (String tier : List.of("Speed", "Social", "Speed"))
			{
				JButton chip = button(tier);
				SwingUtilities.invokeAndWait(() -> {
					chip.requestFocusInWindow();
					chip.doClick();
				});
				SwingUtilities.invokeAndWait(() -> { });
				assertEquals(new Point(0, 40), scroll.getViewport().getViewPosition());
			}
		}
		finally
		{
			frame.dispose();
		}
	}

	@Test
	public void tierChipsDoNotTakeTheKeyboardFocus()
	{
		assertFalse(button("Speed").isFocusable());
	}

	private int chipTop(String tier)
	{
		JButton chip = button(tier);
		return SwingUtilities.convertPoint(chip.getParent(), chip.getLocation(), scroll.getViewport()).y;
	}

	private void scrollTo(int y)
	{
		scroll.getViewport().setViewPosition(new Point(0, y));
		layOut();
	}

	private void layOut()
	{
		scroll.setSize(PanelParts.CONTENT_WIDTH + 20, VIEWPORT_HEIGHT);
		scroll.validate();
		layOutTree(scroll);
		assertSame(scroll, panel.scrollPane());
	}

	private static void layOutTree(Container container)
	{
		container.doLayout();
		for (Component child : container.getComponents())
		{
			if (child instanceof Container)
			{
				layOutTree((Container) child);
			}
		}
	}

	private JButton button(String text)
	{
		List<JButton> found = new ArrayList<>();
		collect(scroll, text, found);
		if (found.isEmpty())
		{
			collect(panel, text, found);
		}
		return found.get(0);
	}

	private static void collect(Container container, String text, List<JButton> found)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof JButton && text.equals(((JButton) child).getText()))
			{
				found.add((JButton) child);
			}
			if (child instanceof Container)
			{
				collect((Container) child, text, found);
			}
		}
	}

	private static RemoteConfig clanConfig()
	{
		return new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{\"Social\":[" + tasks("a", 12) + "],\"Speed\":[" + tasks("s", 16) + "]}}").orElseThrow();
	}

	private static String tasks(String prefix, int count)
	{
		List<String> tasks = new ArrayList<>();
		for (int index = 0; index < count; index++)
		{
			tasks.add("{\"id\":\"" + prefix + index + "\",\"name\":\"Task " + prefix + index
				+ "\",\"description\":\"Be quick at it\",\"trigger\":\"KILL:Zulrah\",\"points\":100,\"once\":true}");
		}
		return String.join(",", tasks);
	}

	private static class OpenPanel extends SlayClanPanel
	{
		OpenPanel()
		{
			super(null, () -> { }, () -> { }, () -> { }, url -> { }, () -> false, hides -> { });
		}

		JScrollPane scrollPane()
		{
			return contentScroll();
		}
	}
}
