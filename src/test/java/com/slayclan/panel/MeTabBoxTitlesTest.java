package com.slayclan.panel;

import java.util.List;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabBoxTitlesTest
{
	private static final String DROP = "{\"item\":\"Twisted bow\",\"value\":1100000000,\"share\":275000000,\"date\":\"2026-11-28\",\"source\":\"Chambers of Xeric\"}";

	@Test
	public void everyBoxTitleOnTheMeTabIsWhiteAndBold()
	{
		MeTab withDrop = MeTabs.showing(MeTabs.sources(PanelJson.withBiggestDrop(DROP)));
		MeTab withDecisions = MeTabs.showing(MeTabs.sources(PanelJson.withRecentDecisions("[]")));

		for (String title : List.of("Not sent", "Closest to done", "Biggest drop · last 30 days", "Points by category"))
		{
			assertTitleStyle(withDrop, title);
		}
		for (String title : List.of("Your posts", "Recent decisions"))
		{
			assertTitleStyle(withDecisions, title);
		}
	}

	private static void assertTitleStyle(MeTab tab, String title)
	{
		JLabel label = Parts.label(tab, title);
		assertEquals(title, PanelColors.TEXT, label.getForeground());
		assertTrue(title, label.getFont().isBold());
	}

	@Test
	public void theNextRankTitleIsWhiteAndBoldWhileTheLabelsInsideTheBoxStayGrey()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.withBiggestDrop(DROP)));

		assertEquals(PanelColors.TEXT, Parts.label(tab, "Next rank").getForeground());
		assertTrue(Parts.label(tab, "Next rank").getFont().isBold());
		assertEquals(PanelColors.MUTED, Parts.label(tab, "clan points").getForeground());
	}
}
