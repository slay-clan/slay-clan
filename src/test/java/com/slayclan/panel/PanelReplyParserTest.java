package com.slayclan.panel;

import com.google.gson.Gson;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelReplyParserTest
{
	private static final String WITH_NO_BIGGEST_DROP = PanelJson.MEMBER.replace("\"events\":[]", "\"events\":[],\"biggestDrop\":null");

	private final PanelReplyParser parser = new PanelReplyParser(new Gson());

	@Test
	public void theBotsReplyGivesThePanelTheMembersNameRankAndPoints()
	{
		MemberPanel panel = loaded(PanelJson.MEMBER);

		assertEquals("Amu2e", panel.getRsn());
		assertEquals("Hero", panel.getRank());
		assertEquals(9807, panel.getPoints().getTotal(), 0);
	}

	@Test
	public void theBotsReplyGivesThePanelTheMembersAltsAndPointCategories()
	{
		MemberPanel panel = loaded(PanelJson.MEMBER);

		assertEquals(List.of("Amu Alt", "amuz3"), panel.getAlts());
		assertEquals(4, panel.getPoints().getCategories().size());
	}

	@Test
	public void theBotsReplyGivesThePanelTheNextRankAndThePointsToGo()
	{
		MemberPanel panel = loaded(PanelJson.MEMBER);

		assertEquals("Legend", panel.getNextRank().getName());
		assertEquals(193, panel.getNextRank().getPointsToGo(), 0);
	}

	@Test
	public void theBotsReplyGivesThePanelTheDoneTasksAndThePostsWaitingForStaff()
	{
		MemberPanel panel = loaded(PanelJson.MEMBER);

		assertEquals(Integer.valueOf(31), panel.getDoneTasks().get(1).getCount());
		assertEquals("drop", panel.getWaitingForStaff().get(1).getKind());
	}

	@Test
	public void aReplyFromAnOlderBotWithoutEventsOrTasksStillLoadsWithEmptyLists()
	{
		MemberPanel panel = loaded("{\"status\":\"ok\",\"panel\":{\"rsn\":\"Amu2e\",\"rank\":\"Hero\"}}");

		assertAllEmpty(panel.getAlts(), panel.getEvents(), panel.getDoneTasks(), panel.getWaitingForStaff(), panel.getPoints().getCategories());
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
		MemberPanel panel = loaded("{\"status\":\"ok\",\"panel\":{\"rsn\":\"Amu2e\",\"alts\":[null,\"Amu Alt\"],"
			+ "\"doneTasks\":[null],\"waitingForStaff\":[null],\"events\":[null,{\"running\":false,\"kind\":\"rotm\"}],"
			+ "\"points\":{\"total\":5,\"categories\":[null]}}}");

		assertEquals(List.of("Amu Alt"), panel.getAlts());
		assertEquals(1, panel.getEvents().size());
		assertAllEmpty(panel.getDoneTasks(), panel.getWaitingForStaff(), panel.getPoints().getCategories());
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
		List<String> answers = List.of("<html>Bad gateway</html>", "{\"status\":\"ok\"}",
			"{\"status\":\"ok\",\"panel\":{\"points\":\"many\"}}", "", "[]");

		answers.forEach(this::assertUnavailable);
	}

	@Test
	public void twoBotAnswersThatDifferOnlyInCarryingTheBiggestDropAreDifferentAnswers()
	{
		assertNotEquals(loaded(WITH_NO_BIGGEST_DROP), loaded(PanelJson.MEMBER));
	}

	@Test
	public void twoBotAnswersThatDifferOnlyInCarryingTheClanRankingAreDifferentAnswers()
	{
		assertNotEquals(PanelJson.withClanRanking("null"), PanelJson.member());
	}

	private MemberPanel loaded(String body)
	{
		PanelFetch fetch = parser.parse(body);
		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		return fetch.getPanel();
	}

	private void assertUnavailable(String body)
	{
		assertEquals(body, PanelFetch.Outcome.UNAVAILABLE, parser.parse(body).getOutcome());
	}

	private static void assertAllEmpty(List<?>... lists)
	{
		for (List<?> list : lists)
		{
			assertTrue(list.isEmpty());
		}
	}
}
