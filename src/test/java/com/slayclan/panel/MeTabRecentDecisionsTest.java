package com.slayclan.panel;

import java.util.List;
import static org.junit.Assert.assertFalse;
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

	private static MeTab tabShowing(MemberPanel member)
	{
		return MeTabs.showing(MeTabs.sources(member));
	}
}
