package com.slayclan.panel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabRecentDecisionsTest
{
	private static final String NOBODY_REVIEWED = "Staff have not reviewed any of your posts yet.";
	private static final String DECISIONS = "[{\"kind\":\"task\",\"title\":\"Clan Raid (Repeatable)\",\"approved\":true,\"points\":10},"
		+ "{\"kind\":\"task\",\"title\":\"New Pet New Boss (Social)\",\"approved\":false,\"points\":0}]";

	@Test
	public void anApprovedPostShowsInRecentDecisionsWithThePointsItGave()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions(DECISIONS)));

		assertTrue(texts.contains("Clan Raid (Repeatable)"));
		assertTrue(texts.contains("+10"));
	}

	@Test
	public void aRejectedPostShowsInRecentDecisionsAsRejected()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions(DECISIONS)));

		assertTrue(texts.contains("New Pet New Boss (Social)"));
		assertTrue(texts.contains("rejected"));
	}

	@Test
	public void recentDecisionsSitBetweenYourPostsAndThePointsByCategory()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions(DECISIONS)));

		assertTrue(texts.indexOf("Your posts") < texts.indexOf("Recent decisions"));
		assertTrue(texts.indexOf("Recent decisions") < texts.indexOf("Points by category"));
	}

	@Test
	public void withNoDecisionYetRecentDecisionsStillShowsAndSaysStaffHaveNotReviewedAnything()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions("[]")));

		assertTrue(texts.contains("Recent decisions"));
		assertTrue(texts.contains(NOBODY_REVIEWED));
	}

	@Test
	public void withADecisionTheStaffHaveNotReviewedMessageIsHidden()
	{
		assertFalse(PanelTexts.of(tabShowing(PanelJson.withRecentDecisions(DECISIONS))).contains(NOBODY_REVIEWED));
	}

	@Test
	public void withABotThatSendsNoDecisionsTheRecentDecisionsBoxIsLeftOut()
	{
		assertFalse(PanelTexts.of(tabShowing(PanelJson.member())).contains("Recent decisions"));
	}

	@Test
	public void aBotThatSendsNoDecisionYetShowsRecentDecisionsSayingStaffHaveNotReviewedAnything()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions("null")));

		assertTrue(texts.contains("Recent decisions"));
		assertTrue(texts.contains(NOBODY_REVIEWED));
	}

	@Test
	public void eachDecisionStartsWithAGreenCheckWhenApprovedOrARedCrossWhenRejected()
	{
		List<String> marks = labels(tabShowing(PanelJson.withRecentDecisions(DECISIONS))).stream()
			.map(label -> label.getAccessibleContext().getAccessibleName())
			.filter(name -> "Approved".equals(name) || "Rejected".equals(name))
			.collect(Collectors.toList());

		assertEquals(List.of("Approved", "Rejected"), marks);
	}

	@Test
	public void theMarkSitsBeforeTheNameOnTheSameLine()
	{
		MeTab tab = tabShowing(PanelJson.withRecentDecisions(DECISIONS));
		JLabel mark = labelNamed(tab, "Approved");
		JLabel name = labelIn(tab, "Clan Raid (Repeatable)", 1);

		assertEquals(BorderLayout.WEST, ((BorderLayout) mark.getParent().getLayout()).getConstraints(mark));
		assertSame(mark.getParent(), name.getParent());
		assertTrue(mark.getParent().getComponent(0) == mark);
	}

	@Test
	public void thePointsAFullDecisionGaveAreGreenTextAtTheRightEdgeNotAPill()
	{
		JLabel points = labelIn(tabShowing(PanelJson.withRecentDecisions(DECISIONS)), "+10");

		assertEquals(PanelColors.GOOD_GREEN, points.getForeground());
		assertEquals(BorderLayout.EAST, ((BorderLayout) points.getParent().getLayout()).getConstraints(points));
		assertFalse(points instanceof PanelParts.Pill);
	}

	@Test
	public void rejectedIsPlainGreyTextNotAPill()
	{
		JLabel rejected = labelIn(tabShowing(PanelJson.withRecentDecisions(DECISIONS)), "rejected");

		assertEquals(PanelColors.MUTED, rejected.getForeground());
		assertFalse(rejected instanceof PanelParts.Pill);
	}

	@Test
	public void anApprovedDropShowsItsPointsInsteadOfTheWordApproved()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions("[{\"kind\":\"drop\",\"title\":\"Bandos chestplate\",\"approved\":true,\"points\":18}]")));

		assertTrue(texts.contains("Drop · Bandos chestplate"));
		assertTrue(texts.contains("+18"));
		assertFalse(texts.contains("approved"));
	}

	@Test
	public void aNameTooLongForThePanelShowsInFullWhenHovered()
	{
		String longName = "Drop · Dragon warhammer with a name much too long to fit in the narrow side panel";
		String decision = "[{\"kind\":\"drop\",\"title\":\"Dragon warhammer with a name much too long to fit in the narrow side panel\",\"approved\":true,\"points\":15}]";

		assertEquals(longName, labelIn(tabShowing(PanelJson.withRecentDecisions(decision)), longName).getToolTipText());
	}

	private static JLabel labelIn(Container container, String text)
	{
		return labelIn(container, text, 0);
	}

	private static JLabel labelIn(Container container, String text, int skipped)
	{
		return labels(container).stream().filter(label -> text.equals(label.getText())).skip(skipped).findFirst()
			.orElseThrow(() -> new AssertionError("No label " + text));
	}

	private static JLabel labelNamed(Container container, String accessibleName)
	{
		return labels(container).stream().filter(label -> accessibleName.equals(label.getAccessibleContext().getAccessibleName())).findFirst()
			.orElseThrow(() -> new AssertionError("No label named " + accessibleName));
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

	private static MeTab tabShowing(MemberPanel member)
	{
		return MeTabs.showing(MeTabs.sources(member));
	}
}
