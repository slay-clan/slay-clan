package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Point;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.PluginPanel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class SlayClanPanelScrollingTest
{
	private static final int SIDEBAR_HEIGHT = 400;

	private final SlayClanPanel panel = new SlayClanPanel(null, NoPanelActions.none());

	@Before
	public void openThePanelWithLongTabs()
	{
		StringBuilder tasks = new StringBuilder();
		for (int index = 0; index < 25; index++)
		{
			tasks.append(index > 0 ? "," : "").append("{\"id\":\"t").append(index).append("\",\"name\":\"Task ").append(index)
				.append("\",\"description\":\"A description long enough to wrap onto a second and a third line in the narrow panel\","
					+ "\"trigger\":\"KILL:Zulrah\",\"points\":100,\"once\":true}");
		}
		String posts = "{\"kind\":\"drop\",\"title\":\"Dragon warhammer\"},".repeat(20);
		String reply = PanelJson.MEMBER.replace("\"waitingForStaff\":[", "\"waitingForStaff\":[" + posts);
		panel.showNumbers(PanelView.of(PanelSources.builder().member(PanelJson.panel(reply))
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{\"Social\":[" + tasks + "]}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
	}

	@Test
	public void everyTaskCanBeScrolledIntoViewOnTheTasksTab()
	{
		button("Tasks").doClick();
		layOut();

		assertEveryBoxEndsInsideTheScrolledContent();
	}

	@Test
	public void everyBoxOnTheMeTabCanBeScrolledIntoViewIncludingYourPosts()
	{
		button("Me").doClick();
		layOut();

		assertEveryBoxEndsInsideTheScrolledContent();
	}

	@Test
	public void thePanelHasTheTabsMeTasksAndEventsAndNoPostsTab()
	{
		assertTrue(buttonNamed("Events").isPresent());
		assertFalse(buttonNamed("Posts").isPresent());
	}

	@Test
	public void theTitleAndTheTabsStayPutWhenTheTaskListIsScrolled()
	{
		button("Tasks").doClick();
		layOut();
		panel.showUpdateStatus("Updates in 30s");
		layOut();
		int statusTop = topInPanel(label("Updates in 30s"));
		int tabsTop = topInPanel(button("Events"));

		scroll().getViewport().setViewPosition(new Point(0, 200));
		layOut();

		assertEquals(statusTop, topInPanel(label("Updates in 30s")));
		assertEquals(tabsTop, topInPanel(button("Events")));
	}

	@Test
	public void theTasksAreAsWideAsThePanelAndNeverNeedASidewaysScroll()
	{
		button("Tasks").doClick();
		layOut();

		assertEquals(scroll().getViewport().getWidth(), scroll().getViewport().getView().getWidth());
		assertTrue(noSidewaysScrollbarShows());
	}

	@Test
	public void aTabShortEnoughToNeedNoScrollbarIsDrawnAtTheWidthItsTextWasWrappedFor()
	{
		button("Me").doClick();
		layOut(10_000);

		Container content = (Container) scroll().getViewport().getView();
		Insets insets = content.getInsets();

		assertEquals(PanelParts.CONTENT_WIDTH, content.getWidth() - insets.left - insets.right);
	}

	private boolean noSidewaysScrollbarShows()
	{
		return scroll().getHorizontalScrollBar().getParent() == null || !scroll().getHorizontalScrollBar().isVisible();
	}

	@Test
	public void switchingTabBringsTheNewTabToItsTop()
	{
		button("Tasks").doClick();
		layOut();
		scroll().getViewport().setViewPosition(new Point(0, 200));

		button("Events").doClick();
		layOut();

		assertEquals(new Point(0, 0), scroll().getViewport().getViewPosition());
	}

	private JScrollPane scroll()
	{
		return panel.contentScroll();
	}

	private int topInPanel(Component component)
	{
		return SwingUtilities.convertPoint(component.getParent(), component.getLocation(), panel).y;
	}

	private void assertEveryBoxEndsInsideTheScrolledContent()
	{
		Component content = scroll().getViewport().getView();
		assertTrue(content.getHeight() > SIDEBAR_HEIGHT);
		assertTrue(lowestEdgeInside(content, content) <= content.getHeight());
	}

	private static int lowestEdgeInside(Component component, Component content)
	{
		int lowest = Integer.MIN_VALUE;
		if (component instanceof Container && ((Container) component).getComponentCount() > 0)
		{
			for (Component child : ((Container) component).getComponents())
			{
				lowest = Math.max(lowest, lowestEdgeInside(child, content));
			}
			return lowest;
		}
		return SwingUtilities.convertPoint(component.getParent(), component.getLocation(), content).y + component.getHeight();
	}

	private void layOut()
	{
		layOut(SIDEBAR_HEIGHT);
	}

	private void layOut(int sidebarHeight)
	{
		panel.setSize(new Dimension(PluginPanel.PANEL_WIDTH + PluginPanel.SCROLLBAR_WIDTH, sidebarHeight));
		layOutTree(panel);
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

	private Optional<JButton> buttonNamed(String text)
	{
		List<JButton> found = new ArrayList<>();
		collect(panel, text, found);
		return found.stream().findFirst();
	}

	private JLabel label(String text)
	{
		List<JLabel> found = new ArrayList<>();
		collectLabels(panel, text, found);
		return found.get(0);
	}

	private static void collectLabels(Container container, String text, List<JLabel> found)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof JLabel && text.equals(((JLabel) child).getText()))
			{
				found.add((JLabel) child);
			}
			if (child instanceof Container)
			{
				collectLabels((Container) child, text, found);
			}
		}
	}

	private JButton button(String text)
	{
		List<JButton> found = new ArrayList<>();
		collect(panel, text, found);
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
}
