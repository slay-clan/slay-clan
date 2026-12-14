package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RankUpRequestTest
{
	private static final String URL = "https://discord.com/channels/1/2";
	private static final String SENT = "Your rank-up request to Legend was sent to staff.";
	private static final String REFUSED = "You have 1400 points and Legend needs 1500, so 100 to go.";

	private final List<String> opened = new ArrayList<>();
	private final List<String> said = new ArrayList<>();
	private final List<String> warned = new ArrayList<>();

	@Test
	public void aRequestTheBotSentToStaffIsSaidInTheChatInTheUsualColourAndNoLinkOpens()
	{
		handle(RankUpAnswer.sent(SENT), readyWith("#request-to-rankup", URL));

		assertEquals(List.of(SENT), said);
		assertEquals(List.of(), warned);
		assertEquals(List.of(), opened);
	}

	@Test
	public void aRequestTheBotRefusedIsShownInTheChatInRedAndNoLinkOpens()
	{
		handle(RankUpAnswer.refused(REFUSED), readyWith("#request-to-rankup", URL));

		assertEquals(List.of(REFUSED), warned);
		assertEquals(List.of(), said);
		assertEquals(List.of(), opened);
	}

	@Test
	public void aBotWithoutRankUpRequestsOpensTheRankUpChannelFromTheClanConfigInstead()
	{
		handle(RankUpAnswer.WITHOUT_RANK_UP_REQUESTS, readyWith("#request-to-rankup", URL));

		assertEquals(List.of(URL), opened);
		assertEquals(List.of(), said);
		assertEquals(List.of(), warned);
	}

	@Test
	public void aBotWithoutRankUpRequestsAndNoLinkInTheClanConfigTellsTheMemberWhereToAskInTheChat()
	{
		handle(RankUpAnswer.WITHOUT_RANK_UP_REQUESTS, readyWith("#request-to-rankup", null));

		assertEquals(List.of("Ask staff in #request-to-rankup."), said);
		assertEquals(List.of(), warned);
		assertEquals(List.of(), opened);
	}

	private void handle(RankUpAnswer answer, RankUp rankUp)
	{
		RankUpRequest.handle(answer, rankUp, new RankUpRequest.Replies(opened::add, said::add, warned::add));
	}

	private static RankUp readyWith(String channel, String url)
	{
		MemberPanel reached = PanelJson.withRankUp("", null, true);
		return RankUp.of(reached, new PanelSettings("Manual", List.of("unique", "none"), channel, url, Map.of())).orElseThrow();
	}
}
