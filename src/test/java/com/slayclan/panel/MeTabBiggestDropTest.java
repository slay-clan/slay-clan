package com.slayclan.panel;

import java.util.List;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabBiggestDropTest
{
	private static final String NO_DROP = "No drop worth points in the last 30 days.";
	private static final String SPLIT_DROP = "{\"item\":\"Twisted bow\",\"value\":1100000000,\"share\":275000000,\"date\":\"2026-11-28\"}";

	@Test
	public void biggestDropShowsTheItemAndTheDate()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertTrue(texts.contains("Twisted bow"));
		assertTrue(texts.contains("28 Nov"));
	}

	@Test
	public void biggestDropShowsTheValueWithTheMembersShareAndNoNoDropLine()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withBiggestDrop(SPLIT_DROP)));

		assertTrue(texts.contains("1.1b, your share 275m"));
		assertFalse(texts.contains(NO_DROP));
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

	private static MeTab tabShowing(MemberPanel member)
	{
		return MeTabs.showing(MeTabs.sources(member));
	}
}
