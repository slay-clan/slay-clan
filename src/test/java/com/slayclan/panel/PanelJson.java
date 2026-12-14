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

	static final String RANK_UP_NOTE = "150 EHB or 450 EHP";

	/** The next rank with an extra requirement and what the bot sends about Wise Old Man as JSON (null for a bot that sends none); reached puts the points over the requirement. */
	static MemberPanel withRankUp(String note, String wiseOldManJson, boolean reached)
	{
		return panel(rankUpJson(note, wiseOldManJson, reached));
	}

	/** Ready to rank up, with the bot's rank-up request fields as JSON, such as "rankUpRequest":"open". */
	static MemberPanel readyWithRankUpRequest(String requestFieldsJson)
	{
		return panel(rankUpJson("", null, true).replace("\"events\":[]", "\"events\":[]," + requestFieldsJson));
	}

	private static String rankUpJson(String note, String wiseOldManJson, boolean reached)
	{
		String nextRank = "\"nextRank\":{\"name\":\"Legend\",\"points\":10000,\"pointsToGo\":" + (reached ? "0" : "193")
			+ ",\"note\":\"" + note + "\"" + (wiseOldManJson == null ? "" : ",\"wiseOldMan\":" + wiseOldManJson) + "}";
		String member = MEMBER.replace("\"nextRank\":{\"name\":\"Legend\",\"points\":10000,\"pointsToGo\":193}", nextRank);
		return reached ? member.replace("\"total\":9807", "\"total\":11240") : member;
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

	/** Written with single quotes for readability; the posts are 3 days, 5 hours and 20 minutes old at {@link MeTabs#sources}' time. */
	static final String STAFF = ("{'clanCashHeld':240000000,"
		+ "'buyIns':{'holding':[{'event':'Bingo December','gp':300000000}],"
		+ "'toPay':[{'event':'Bingo November','member':'Muse','gp':50000000}]},"
		+ "'clanCash':{'total':395000000,'holders':[{'name':'Tekk','gp':35000000},"
		+ "{'name':'Xalchs','gp':240000000,'you':true},{'name':'Woo','gp':120000000}]},"
		+ "'lists':[{'kind':'buy-ins','title':'Buy-ins: Bingo December','state':'taking-buy-ins','pot':1200000000,"
		+ "'summary':'6 buy-ins','warnings':[],'link':'https://discord.com/channels/1/2/3',"
		+ "'rows':[{'number':1,'text':'Muse gave Xalchs 200m'},{'number':2,'text':'Feestbeest gave Woo 200m'}],"
		+ "'holdings':[{'name':'Xalchs','gp':800000000},{'name':'Woo','gp':400000000}],'total':1200000000},"
		+ "{'kind':'payouts','title':'Payouts: Bingo November','state':'paying-out','pot':900000000,"
		+ "'summary':'1 of 2 paid','warnings':['Tekk holds less than the payout'],'link':'https://discord.com/channels/1/2/4',"
		+ "'rows':[{'number':1,'text':'Team Orange, Muse','gp':200000000,'paid':true},"
		+ "{'number':2,'text':'Slay Clan tax 10%','gp':90000000,'paid':false}],"
		+ "'payLines':['Tekk pays Rowell 200m','Xalchs keeps 90m'],'after':[{'name':'Xalchs','gp':90000000}]}],"
		+ "'waiting':[{'kind':'tasks','count':4,'posts':["
		+ "{'who':'Muse','what':'Clan Raid','postedAt':'2026-11-25T10:00:00Z','link':'https://discord.com/channels/1/5/6'},"
		+ "{'who':'Tekk','what':'Barrows gloves','postedAt':'2026-11-28T05:00:00Z','link':'https://discord.com/channels/1/5/7'}]},"
		+ "{'kind':'applications','count':1,'posts':[{'who':'NewGuy123','postedAt':'2026-11-28T09:40:00Z',"
		+ "'link':'https://discord.com/channels/1/8/9'}]}]}").replace('\'', '"');

	/** The member's numbers with the block the bot adds for staff, given as JSON; single quotes are read as double ones. */
	static MemberPanel withStaff(String staffJson)
	{
		return panel(memberWithStaff(staffJson));
	}

	static String memberWithStaff(String staffJson)
	{
		return MEMBER.replace("\"events\":[]", "\"events\":[],\"staff\":" + staffJson.replace('\'', '"'));
	}
}
