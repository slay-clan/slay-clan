package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JToolTip;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class TasksTabHideDoneTest
{
	private static final String CLAN_CONFIG = "{\"clanName\":\"SlayClan\",\"tasks\":{"
		+ "\"Social\":["
		+ "{\"id\":\"fire\",\"name\":\"Trial by Fire\",\"trigger\":\"KILL:Zulrah\",\"points\":20,\"once\":true},"
		+ "{\"id\":\"one\",\"name\":\"One of Us\",\"trigger\":\"KILL:Vorkath\",\"points\":50,\"once\":true},"
		+ "{\"id\":\"raid\",\"name\":\"Clan Raid\",\"trigger\":\"RAID:*\",\"points\":10}],"
		+ "\"Finished\":[{\"id\":\"only\",\"name\":\"Only Task\",\"trigger\":\"KILL:Zulrah\",\"points\":5,\"once\":true}],"
		+ "\"Repeatable\":[{\"id\":\"jar\",\"name\":\"Jar Collector\",\"trigger\":\"LOOT\",\"points\":30,\"items\":[\"Jar of*\"]}]}}";
	private static final String DONE = "\"doneTasks\":[{\"tier\":\"Social\",\"task\":\"Trial by Fire\",\"count\":1},"
		+ "{\"tier\":\"Social\",\"task\":\"Clan Raid\",\"count\":3},{\"tier\":\"Finished\",\"task\":\"Only Task\",\"count\":1},"
		+ "{\"tier\":\"Repeatable\",\"task\":\"Jar Collector\",\"count\":2}],";
	private static final List<String> ALL_TASKS = List.of("Trial by Fire", "One of Us", "Clan Raid", "Only Task", "Jar Collector");

	private boolean saved;
	private final List<Boolean> written = new ArrayList<>();

	@Test
	public void doneOneTimeTasksDisappearWhenHideDoneIsOnAndTheOthersStay()
	{
		assertEquals(List.of("One of Us", "Clan Raid"), taskNames(tab(() -> true)));
	}

	@Test
	public void everyTaskIsListedWhenHideDoneIsOff()
	{
		assertEquals(List.of("Trial by Fire", "One of Us", "Clan Raid"), taskNames(tab(() -> false)));
	}

	@Test
	public void aRepeatableTaskStaysEvenWhenTheMemberHasDoneItBefore()
	{
		assertTrue(taskNames(tab(() -> true)).contains("Clan Raid"));
	}

	@Test
	public void aTierWithoutTheToggleShowsNoTierNameBesideItsSummary()
	{
		TasksTab tab = tab(() -> false);
		button(tab, "Repeatable").doClick();

		assertNull(labelNamed(tab, "Repeatable"));
	}

	@Test
	public void theTierSummaryKeepsCountingTheHiddenTasks()
	{
		assertTrue(labels(tab(() -> true)).contains("1 of 2 done · 50 points"));
	}

	@Test
	public void aTierWhereEverythingIsDoneSaysSoInsteadOfShowingAnEmptyBox()
	{
		TasksTab tab = tab(() -> true);
		button(tab, "Finished").doClick();

		assertEquals(List.of(), taskNames(tab));
		assertTrue(labels(tab).contains("All done in this tier"));
	}

	@Test
	public void theToggleIsNotOfferedOnATierOfOnlyRepeatableTasks()
	{
		TasksTab tab = tab(() -> true);
		assertEquals(1, eyes(tab).size());

		button(tab, "Repeatable").doClick();

		assertTrue(eyes(tab).isEmpty());
		assertEquals(List.of("Jar Collector"), taskNames(tab));
	}

	@Test
	public void clickingTheEyeHidesTheDoneTasksAndRemembersTheChoice()
	{
		TasksTab tab = tab(() -> saved);

		eye(tab).doClick();

		assertEquals(List.of("One of Us", "Clan Raid"), taskNames(tab));
		assertEquals(List.of(true), written);
	}

	@Test
	public void clickingTheEyeAgainShowsTheDoneTasksAndRemembersThatToo()
	{
		TasksTab tab = tab(() -> saved);

		eye(tab).doClick();
		eye(tab).doClick();

		assertEquals(List.of("Trial by Fire", "One of Us", "Clan Raid"), taskNames(tab));
		assertEquals(List.of(true, false), written);
	}

	@Test
	public void theSavedChoiceAppliesWhenThePanelOpens()
	{
		saved = true;

		assertEquals(List.of("One of Us", "Clan Raid"), taskNames(tab(() -> saved)));
	}

	@Test
	public void theEyeSitsAtTheLeftEndOfTheSummaryRowWithTheSummaryOnTheRight()
	{
		TasksTab tab = tab(() -> false);
		JLabel summary = laidOutSummary(tab);

		assertSame(summary.getParent(), eye(tab).getParent());
		assertEquals(0, eye(tab).getX());
		assertEquals(PanelParts.BOX_TEXT_WIDTH, summary.getX() + summary.getWidth());
	}

	@Test
	public void theSummaryRowSitsInABoxOfItsOwnApartFromTheTierButtons()
	{
		TasksTab tab = tab(() -> false);
		Container box = laidOutSummary(tab).getParent().getParent();

		assertEquals(2, box.getComponentCount());
		assertTrue(button(tab, "Social").getParent() != box);
	}

	@Test
	public void theEyeOffersToHideCompletedTasksWhileTheyAreShown()
	{
		TasksTab tab = tab(() -> saved);

		assertEquals("Hide completed tasks", eye(tab).getToolTipText());
		assertEquals("Hide completed tasks", eye(tab).getAccessibleContext().getAccessibleName());
	}

	@Test
	public void theEyeOffersToShowCompletedTasksWhileTheyAreHidden()
	{
		TasksTab tab = tab(() -> saved);

		eye(tab).doClick();

		assertEquals("Show completed tasks", eye(tab).getToolTipText());
		assertEquals("Show completed tasks", eye(tab).getAccessibleContext().getAccessibleName());
	}

	@Test
	public void hoveringATaskNameShowsTheWholeNameInCaseItIsCutShort()
	{
		JLabel name = labelNamed(tab(() -> false), "Trial by Fire");

		assertEquals("Trial by Fire", name.getToolTipText());
	}

	@Test
	public void theRepeatableTierSummaryStartsWithDoneInsteadOfRepeatingTheTierName()
	{
		TasksTab tab = tab(() -> false);
		button(tab, "Repeatable").doClick();

		assertTrue(labels(tab).contains("Done 2 times · 60 points"));
	}

	@Test
	public void theRepeatableTierHeaderShowsOnlyTheSummaryWithoutAnotherTierNameLabel()
	{
		TasksTab tab = tab(() -> false);
		button(tab, "Repeatable").doClick();

		assertFalse(labels(tab).contains("Repeatable"));
	}

	private static JLabel laidOutSummary(TasksTab tab)
	{
		JLabel summary = labelNamed(tab, "1 of 2 done · 50 points");
		Container row = summary.getParent();
		row.setSize(PanelParts.BOX_TEXT_WIDTH, row.getPreferredSize().height);
		row.doLayout();
		return summary;
	}

	@Test
	public void theEyeStaysWhenEverythingIsDoneSoTheMemberCanShowThemAgain()
	{
		TasksTab tab = tab(() -> saved);
		saved = true;
		button(tab, "Finished").doClick();

		assertEquals("Show completed tasks", eye(tab).getToolTipText());
		eye(tab).doClick();
		assertEquals(List.of("Only Task"), taskNames(tab));
	}

	@Test
	public void theEyeTooltipIsShownAsPlainText()
	{
		JToolTip tip = eye(tab(() -> false)).createToolTip();

		assertEquals(Boolean.TRUE, tip.getClientProperty("html.disable"));
	}

	@Test
	public void theEyeHasNoBorderAndShowsAHandPointer()
	{
		JButton eye = eye(tab(() -> false));

		assertFalse(eye.isBorderPainted());
		assertEquals(Cursor.HAND_CURSOR, eye.getCursor().getType());
	}

	@Test
	public void theEyeLooksDifferentWhenDoneTasksAreHidden()
	{
		assertFalse(Arrays.equals(pixels(eye(tab(() -> false))), pixels(eye(tab(() -> true)))));
	}

	@Test
	public void aSummaryTooLongForTheBoxIsShortenedInsteadOfCoveringTheEye()
	{
		TasksTab tab = tab(() -> false);
		JLabel summary = labelNamed(tab, "1 of 2 done · 50 points");
		summary.setText("123 of 456 done · 1,234,567 points");
		Container row = summary.getParent();
		row.setSize(PanelParts.BOX_TEXT_WIDTH, row.getPreferredSize().height);
		row.doLayout();

		assertTrue(eye(tab).getX() + eye(tab).getWidth() <= summary.getX());
		assertTrue(summary.getX() + summary.getWidth() <= PanelParts.BOX_TEXT_WIDTH);
	}

	private TasksTab tab(BooleanSupplier hideDone)
	{
		TasksTab tab = new TasksTab(hideDone, choice ->
		{
			written.add(choice);
			saved = choice;
		});
		RemoteConfig config = new RemoteConfigParser(new Gson()).parse(CLAN_CONFIG).orElseThrow();
		String member = PanelJson.MEMBER.replaceAll("\"doneTasks\":\\[.*?\\}\\],", DONE);
		tab.show(PanelView.of(PanelSources.builder().member(PanelJson.panel(member))
			.clanConfig(config).loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()));
		return tab;
	}

	private static JButton eye(Container tab)
	{
		return eyes(tab).get(0);
	}

	private static List<JButton> eyes(Container container)
	{
		return found(container, JButton.class, TasksTabHideDoneTest::isEye);
	}

	private static boolean isEye(JButton button)
	{
		String name = button.getAccessibleContext().getAccessibleName();
		return "Hide completed tasks".equals(name) || "Show completed tasks".equals(name);
	}

	private static int[] pixels(JButton button)
	{
		button.setSize(button.getPreferredSize());
		BufferedImage image = new BufferedImage(button.getWidth(), button.getHeight(), BufferedImage.TYPE_INT_ARGB);
		button.paint(image.getGraphics());
		return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
	}

	private static JLabel labelNamed(Container container, String text)
	{
		return found(container, JLabel.class, label -> text.equals(label.getText())).stream().findFirst().orElse(null);
	}

	private static List<String> taskNames(TasksTab tab)
	{
		List<String> names = new ArrayList<>(labels(tab));
		names.removeIf(name -> !ALL_TASKS.contains(name));
		return names;
	}

	private static List<String> labels(Container container)
	{
		return found(container, JLabel.class, label -> true).stream().map(JLabel::getText).collect(Collectors.toList());
	}

	private static JButton button(Container container, String text)
	{
		return buttons(container, text).get(0);
	}

	private static List<JButton> buttons(Container container, String text)
	{
		return found(container, JButton.class, button -> text.equals(button.getText()));
	}

	private static <T extends Component> List<T> found(Container container, Class<T> type, Predicate<T> wanted)
	{
		List<T> found = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (isWanted(child, type, wanted))
			{
				found.add(type.cast(child));
			}
			if (child instanceof Container)
			{
				found.addAll(found((Container) child, type, wanted));
			}
		}
		return found;
	}

	private static <T extends Component> boolean isWanted(Component child, Class<T> type, Predicate<T> wanted)
	{
		return type.isInstance(child) && wanted.test(type.cast(child));
	}
}
