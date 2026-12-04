package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.text.JTextComponent;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class MeTabRecentDecisionsTest
{
	private static final String NOBODY_REVIEWED = "Staff have not reviewed any of your posts yet.";
	private static final String DECISIONS = "[{\"kind\":\"task\",\"title\":\"Clan Raid (Repeatable)\",\"approved\":true,\"points\":10},"
		+ "{\"kind\":\"task\",\"title\":\"New Pet New Boss (Social)\",\"approved\":false,\"points\":0}]";

	@Test
	public void recentDecisionsShowEachPostWithThePointsItGaveOrThatItWasRejected()
	{
		List<String> texts = texts(tabShowing(PanelJson.withRecentDecisions(DECISIONS)));

		assertTrue(texts.contains("Recent decisions"));
		assertTrue(texts.contains("Clan Raid (Repeatable)"));
		assertTrue(texts.contains("+10"));
		assertTrue(texts.contains("New Pet New Boss (Social)"));
		assertTrue(texts.contains("rejected"));
	}

	@Test
	public void recentDecisionsSitBetweenYourPostsAndThePointsByCategory()
	{
		List<String> texts = texts(tabShowing(PanelJson.withRecentDecisions(DECISIONS)));

		assertTrue(texts.indexOf("Your posts") < texts.indexOf("Recent decisions"));
		assertTrue(texts.indexOf("Recent decisions") < texts.indexOf("Points by category"));
	}

	@Test
	public void withNoDecisionYetRecentDecisionsStillShowsAndSaysStaffHaveNotReviewedAnything()
	{
		List<String> texts = texts(tabShowing(PanelJson.withRecentDecisions("[]")));

		assertTrue(texts.contains("Recent decisions"));
		assertTrue(texts.contains(NOBODY_REVIEWED));
	}

	@Test
	public void withADecisionTheStaffHaveNotReviewedMessageIsHidden()
	{
		assertFalse(texts(tabShowing(PanelJson.withRecentDecisions(DECISIONS))).contains(NOBODY_REVIEWED));
	}

	@Test
	public void withABotThatSendsNoDecisionsTheRecentDecisionsBoxIsLeftOut()
	{
		assertFalse(texts(tabShowing(PanelJson.member())).contains("Recent decisions"));
	}

	private static MeTab tabShowing(MemberPanel member)
	{
		MeTab tab = new MeTab(link -> { });
		tab.show(PanelView.of(PanelSources.builder().member(member)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
		return tab;
	}

	private static List<String> texts(Container container)
	{
		List<String> texts = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (child instanceof JLabel)
			{
				texts.add(((JLabel) child).getText());
			}
			else if (child instanceof AbstractButton)
			{
				texts.add(((AbstractButton) child).getText());
			}
			else if (child instanceof JTextComponent)
			{
				texts.add(((JTextComponent) child).getText());
			}
			if (child instanceof Container)
			{
				texts.addAll(texts((Container) child));
			}
		}
		return texts;
	}
}
