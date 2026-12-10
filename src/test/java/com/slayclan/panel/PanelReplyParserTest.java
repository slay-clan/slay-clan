package com.slayclan.panel;

import com.google.gson.Gson;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class PanelReplyParserTest
{
	private static final String OLDER_BOT = "{\"status\":\"ok\",\"panel\":{\"rsn\":\"Amu2e\",\"rank\":\"Hero\"}}";

	private final PanelReplyParser parser = new PanelReplyParser(new Gson());

	@Test
	public void theBotsReplyGivesTheMembersNameAccountsAndRank()
	{
		PanelFetch fetch = parser.parse(PanelJson.MEMBER);

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		assertEquals(List.of("Amu2e", "Hero"), List.of(fetch.getPanel().getRsn(), fetch.getPanel().getRank()));
		assertEquals(List.of("Amu Alt", "amuz3"), fetch.getPanel().getAlts());
	}

	@Test
	public void theBotsReplyGivesThePointsAndTheNextRank()
	{
		MemberPanel panel = parser.parse(PanelJson.MEMBER).getPanel();

		assertEquals(9807, panel.getPoints().getTotal(), 0);
		assertEquals(4, panel.getPoints().getCategories().size());
		assertEquals("Legend 193", panel.getNextRank().getName() + " " + Numbers.whole(panel.getNextRank().getPointsToGo()));
	}

	@Test
	public void theBotsReplyGivesTheApprovedTasksAndThePostsWaitingForStaff()
	{
		MemberPanel panel = parser.parse(PanelJson.MEMBER).getPanel();

		assertEquals(Integer.valueOf(31), panel.getDoneTasks().get(1).getCount());
		assertEquals("drop", panel.getWaitingForStaff().get(1).getKind());
	}

	@Test
	public void aReplyFromAnOlderBotWithoutEventsOrTasksStillLoads()
	{
		PanelFetch fetch = parser.parse(OLDER_BOT);

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		assertEquals(0, fetch.getPanel().getPoints().getTotal(), 0);
		assertNull(fetch.getPanel().getNextRank());
	}

	@Test
	public void aReplyFromAnOlderBotHasEmptyListsInsteadOfMissingOnes()
	{
		MemberPanel panel = parser.parse(OLDER_BOT).getPanel();

		assertEquals(0, listsWithEntries(panel.getAlts(), panel.getEvents(), panel.getDoneTasks(), panel.getWaitingForStaff(),
			panel.getPoints().getCategories()));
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
		assertEquals(1, panel.getEvents().size());
		assertEquals(0, listsWithEntries(panel.getDoneTasks(), panel.getWaitingForStaff(), panel.getPoints().getCategories()));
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
		for (String answer : new String[]{"<html>Bad gateway</html>", "{\"status\":\"ok\"}",
			"{\"status\":\"ok\",\"panel\":{\"points\":\"many\"}}", "", "[]"})
		{
			assertEquals(answer, PanelFetch.Outcome.UNAVAILABLE, parser.parse(answer).getOutcome());
		}
	}

	private static long listsWithEntries(List<?>... lists)
	{
		return Arrays.stream(lists).filter(list -> !list.isEmpty()).count();
	}
}
