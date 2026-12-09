package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.time.Instant;
import static org.junit.Assert.assertEquals;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class SlayClanPanelWindowHeightTest
{
	private static final String LONG_NOTICE = "The clan bot could not be reached, so these numbers are from the last answer. They update once the bot answers again.";

	private final SlayClanPanel panel = new SlayClanPanel(null, NoPanelActions.none());

	@Test
	public void aNoticeAppearingAboveTheTabsAsksTheWindowForNoExtraHeight()
	{
		showTasks(3);

		panel.showNotice(LONG_NOTICE);

		assertEquals(0, panel.getPreferredSize().height);
		assertEquals(0, panel.getMinimumSize().height);
	}

	@Test
	public void aLongTaskListAsksTheWindowForNoExtraHeight()
	{
		showTasks(25);

		assertEquals(0, panel.getPreferredSize().height);
		assertEquals(0, panel.getMinimumSize().height);
	}

	private void showTasks(int count)
	{
		StringBuilder tasks = new StringBuilder();
		for (int index = 0; index < count; index++)
		{
			tasks.append(index > 0 ? "," : "").append("{\"id\":\"t").append(index).append("\",\"name\":\"Task ").append(index)
				.append("\",\"description\":\"A description long enough to wrap onto a second and a third line in the narrow panel\","
					+ "\"trigger\":\"KILL:Zulrah\",\"points\":100,\"once\":true}");
		}
		panel.showNumbers(PanelView.of(PanelSources.builder().member(PanelJson.panel(PanelJson.MEMBER))
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{\"Social\":[" + tasks + "]}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
	}
}
