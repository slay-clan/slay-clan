package com.slayclan.panel;

import com.google.gson.Gson;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelReplyParserTest
{
	private final PanelReplyParser parser = new PanelReplyParser(new Gson());

	@Test
	public void readsRankPointsAccountsAndNextRankFromTheBotsReply()
	{
		PanelFetch fetch = parser.parse(PanelJson.MEMBER);

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		MemberPanel panel = fetch.getPanel();
		assertEquals("Amu2e", panel.getRsn());
		assertEquals(List.of("Amu Alt", "amuz3"), panel.getAlts());
		assertEquals("Hero", panel.getRank());
		assertEquals(9807, panel.getPoints().getTotal(), 0);
		assertEquals(4, panel.getPoints().getCategories().size());
		assertEquals("Legend", panel.getNextRank().getName());
		assertEquals(193, panel.getNextRank().getPointsToGo(), 0);
		assertEquals(31, panel.getDoneTasks().get(1).getCount());
		assertEquals("drop", panel.getWaitingForStaff().get(1).getKind());
	}

	@Test
	public void aReplyFromAnOlderBotWithoutEventsOrTasksStillLoadsWithEmptyLists()
	{
		PanelFetch fetch = parser.parse("{\"status\":\"ok\",\"panel\":{\"rsn\":\"Amu2e\",\"rank\":\"Hero\"}}");

		MemberPanel panel = fetch.getPanel();
		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		assertTrue(panel.getAlts().isEmpty());
		assertTrue(panel.getEvents().isEmpty());
		assertTrue(panel.getDoneTasks().isEmpty());
		assertTrue(panel.getWaitingForStaff().isEmpty());
		assertTrue(panel.getPoints().getCategories().isEmpty());
		assertEquals(0, panel.getPoints().getTotal(), 0);
		assertNull(panel.getNextRank());
	}

	@Test
	public void fieldsANewerBotAddsAreIgnored()
	{
		PanelFetch fetch = parser.parse(PanelJson.MEMBER.replace("\"rsn\"", "\"season\":{\"name\":\"Winter\"},\"rsn\""));

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		assertEquals("Amu2e", fetch.getPanel().getRsn());
	}

	@Test
	public void emptyEntriesInTheBotsListsAreLeftOut()
	{
		MemberPanel panel = parser.parse("{\"status\":\"ok\",\"panel\":{\"rsn\":\"Amu2e\",\"alts\":[null,\"Amu Alt\"],"
			+ "\"doneTasks\":[null],\"waitingForStaff\":[null],\"events\":[null,{\"running\":false,\"kind\":\"rotm\"}],"
			+ "\"points\":{\"total\":5,\"categories\":[null]}}}").getPanel();

		assertEquals(List.of("Amu Alt"), panel.getAlts());
		assertTrue(panel.getDoneTasks().isEmpty());
		assertTrue(panel.getWaitingForStaff().isEmpty());
		assertTrue(panel.getPoints().getCategories().isEmpty());
		assertEquals(1, panel.getEvents().size());
	}

	@Test
	public void aMemberTheBotDoesNotListIsRefusedWithTheBotsReason()
	{
		PanelFetch fetch = parser.parse("{\"status\":\"refused\",\"message\":\"You are not in the member list.\","
			+ "\"reason\":\"You are not in the member list.\"}");

		assertEquals(PanelFetch.Outcome.REFUSED, fetch.getOutcome());
		assertEquals("You are not in the member list.", fetch.getReason());
	}

	@Test
	public void anAnswerThatIsNotTheBotsJsonCountsAsTheBotBeingUnavailable()
	{
		assertEquals(PanelFetch.Outcome.UNAVAILABLE, parser.parse("<html>Bad gateway</html>").getOutcome());
		assertEquals(PanelFetch.Outcome.UNAVAILABLE, parser.parse("{\"status\":\"ok\"}").getOutcome());
		assertEquals(PanelFetch.Outcome.UNAVAILABLE, parser.parse("{\"status\":\"ok\",\"panel\":{\"points\":\"many\"}}").getOutcome());
		assertEquals(PanelFetch.Outcome.UNAVAILABLE, parser.parse("").getOutcome());
		assertEquals(PanelFetch.Outcome.UNAVAILABLE, parser.parse("[]").getOutcome());
	}
}
