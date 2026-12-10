package com.slayclan.panel;

import com.google.gson.Gson;

final class PanelJson
{
	static final String MEMBER = "{\"status\":\"ok\",\"message\":\"Your clan numbers.\",\"panel\":{"
		+ "\"rsn\":\"Amu2e\",\"alts\":[\"Amu Alt\",\"amuz3\"],\"rank\":\"Hero\","
		+ "\"points\":{\"total\":9807,\"categories\":["
		+ "{\"name\":\"Drop Submissions\",\"points\":127},{\"name\":\"Event Attendance\",\"points\":0},"
		+ "{\"name\":\"Clan Tasks\",\"points\":2180},{\"name\":\"Manual\",\"points\":7500}]},"
		+ "\"nextRank\":{\"name\":\"Legend\",\"points\":10000,\"pointsToGo\":193},"
		+ "\"doneTasks\":[{\"tier\":\"Social\",\"task\":\"Trial by Fire\",\"count\":1},"
		+ "{\"tier\":\"Repeatable\",\"task\":\"Clan Raid\",\"count\":31}],"
		+ "\"waitingForStaff\":[{\"kind\":\"task\",\"title\":\"Clan Raid (Repeatable)\"},"
		+ "{\"kind\":\"drop\",\"title\":\"Dragon warhammer\"},{\"kind\":\"pb\",\"title\":\"Vardorvis 1:02\"}],"
		+ "\"updatedAt\":\"2026-11-28T10:00:00.000Z\",\"events\":[]}}";

	private PanelJson()
	{
	}

	static MemberPanel member()
	{
		return panel(MEMBER);
	}

	static MemberPanel panel(String replyJson)
	{
		return new PanelReplyParser(new Gson()).parse(replyJson).getPanel();
	}

	static MemberPanel withAnswersInDiscord(String answersJson)
	{
		return panel(MEMBER.replace("\"events\":[]", "\"events\":[],\"answerInDiscord\":" + answersJson));
	}

	static MemberPanel withRecentDecisions(String decisionsJson)
	{
		return panel(MEMBER.replace("\"events\":[]", "\"events\":[],\"recentDecisions\":" + decisionsJson));
	}

	static MemberPanel withBiggestDrop(String dropJson)
	{
		return panel(MEMBER.replace("\"events\":[]", "\"events\":[],\"biggestDrop\":" + dropJson));
	}

	static MemberPanel withClanRanking(String rankingJson)
	{
		return panel(MEMBER.replace("\"events\":[]", "\"events\":[],\"clanRanking\":" + rankingJson));
	}

	static MemberPanel withEvents(String eventsJson)
	{
		return panel(MEMBER.replace("\"events\":[]", "\"events\":" + eventsJson));
	}
}
