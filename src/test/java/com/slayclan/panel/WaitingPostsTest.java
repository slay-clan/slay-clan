package com.slayclan.panel;

import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PostPayload;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class WaitingPostsTest
{
	private static final String FORM_URL = "https://discord.com/channels/1049805003453386822/1059059296521949255/1446000000000000000";

	@Test
	public void aDropWaitingForTheMemberInDiscordIsNamedAndOpensItsForm()
	{
		MemberPanel panel = PanelJson.withAnswersInDiscord("[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"" + FORM_URL + "\"}]");

		assertEquals(List.of(needsYou("Tanzanite fang", FORM_URL)), WaitingPosts.inDiscord(panel.getAnswerInDiscord()));
	}

	@Test
	public void aDropWaitingForTheMemberReadsAsTheActionToTakeAndKeepsItsItemForTheHoverText()
	{
		MemberPanel panel = PanelJson.withAnswersInDiscord("[{\"kind\":\"drop\",\"title\":\"Cowhide\",\"url\":\"" + FORM_URL + "\"}]");

		WaitingPosts.YourPost post = WaitingPosts.inDiscord(panel.getAnswerInDiscord()).get(0);

		assertEquals("Cowhide · splitters to pick", post.getLabel());
		assertEquals("Drop · Cowhide", post.getHover());
	}

	@Test
	public void aWaitingAnswerThatIsNotADropIsNamedByItsTitle()
	{
		MemberPanel panel = PanelJson.withAnswersInDiscord("[{\"kind\":\"bingo\",\"title\":\"Square 4\",\"url\":\"" + FORM_URL + "\"}]");

		assertEquals("Square 4", WaitingPosts.inDiscord(panel.getAnswerInDiscord()).get(0).getLabel());
	}

	@Test
	public void aWaitingAnswerWhoseLinkLeadsAnywhereButDiscordIsShownWithoutALink()
	{
		MemberPanel panel = PanelJson.withAnswersInDiscord("[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"https://discord.com.example.org/x\"},"
			+ "{\"kind\":\"drop\",\"title\":\"Zenyte shard\",\"url\":\"http://discord.com/channels/1/2/3\"},"
			+ "{\"kind\":\"drop\",\"title\":\"Onyx\"}]");

		assertEquals(List.of(needsYou("Tanzanite fang", null), needsYou("Zenyte shard", null), needsYou("Onyx", null)),
			WaitingPosts.inDiscord(panel.getAnswerInDiscord()));
	}

	@Test
	public void aDiscordLinkWithSpacesAroundItOpensTheCheckedLinkWithoutThem()
	{
		MemberPanel panel = PanelJson.withAnswersInDiscord("[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"  " + FORM_URL + " \"}]");

		assertEquals(FORM_URL, WaitingPosts.inDiscord(panel.getAnswerInDiscord()).get(0).getUrl());
	}

	@Test
	public void aBotThatDoesNotSendAnswersInDiscordLeavesTheListEmpty()
	{
		assertEquals(List.of(), WaitingPosts.inDiscord(PanelJson.member().getAnswerInDiscord()));
	}

	@Test
	public void yourPostsListWhatNeedsYouFirstThenWhatStaffReviewThenWhatThePluginStillSends()
	{
		MemberPanel panel = PanelJson.withAnswersInDiscord("[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"" + FORM_URL + "\"}]");

		List<WaitingPosts.YourPost> posts = WaitingPosts.yours(panel.getAnswerInDiscord(), panel.getWaitingForStaff(),
			List.of(post("pb", Map.of("Boss", "Zulrah", "Time", "0:58"))), OptionalLong.of(120));

		assertEquals(List.of(needsYou("Tanzanite fang", FORM_URL),
			inReview("Clan Raid (Repeatable)"), inReview("Drop · Dragon warhammer"), inReview("PB · Vardorvis 1:02"),
			new WaitingPosts.YourPost("PB · Zulrah 0:58", null, WaitingPosts.Stage.IN_PLUGIN, "retry 2 min")), posts);
	}

	@Test
	public void postsWaitingForStaffAreNamedByWhatWasSubmitted()
	{
		assertEquals(List.of("Clan Raid (Repeatable)", "Drop · Dragon warhammer", "PB · Vardorvis 1:02"),
			WaitingPosts.forStaff(PanelJson.member().getWaitingForStaff()));
	}

	@Test
	public void aWaitingPostOfAKindANewerBotAddsIsShownByItsTitle()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace("\"kind\":\"drop\"", "\"kind\":\"bingo\""));

		assertEquals("Dragon warhammer", WaitingPosts.forStaff(panel.getWaitingForStaff()).get(1));
	}

	@Test
	public void postsThePluginStillHasToDeliverAreNamedByWhatTheyCarry()
	{
		List<String> lines = WaitingPosts.inPlugin(List.of(
			post("task", Map.of("Task", "Clan Raid", "Tier", "Repeatable")),
			post("drop", Map.of("Item", "Dragon warhammer")),
			post("pb", Map.of("Boss", "Vardorvis", "Time", "1:02")),
			post("clog", Map.of("Item", "Vorki")),
			post("ca", Map.of("Task", "Perfect Olm")),
			post("status", Map.of())));

		assertEquals(List.of("Clan Raid", "Drop · Dragon warhammer", "PB · Vardorvis 1:02", "Collection log · Vorki",
			"Combat achievement · Perfect Olm", "Progress update"), lines);
	}

	@Test
	public void aPostKindWithoutANameOfItsOwnIsShownByItsKind()
	{
		assertEquals(List.of("clog-snapshot"), WaitingPosts.inPlugin(List.of(post("clog-snapshot", null))));
	}

	@Test
	public void aKeptPostSaysInHowManyMinutesThePluginSendsItAgain()
	{
		assertEquals("retry 2 min", WaitingPosts.retryText(OptionalLong.of(120)));
		assertEquals("retry 2 min", WaitingPosts.retryText(OptionalLong.of(61)));
		assertEquals("retry 1 min", WaitingPosts.retryText(OptionalLong.of(45)));
		assertEquals("retry 10 min", WaitingPosts.retryText(OptionalLong.of(600)));
	}

	@Test
	public void aKeptPostWhoseNextSendIsDueOrUnknownOnlySaysItWillBeSentAgain()
	{
		assertEquals("will retry", WaitingPosts.retryText(OptionalLong.empty()));
		assertEquals("will retry", WaitingPosts.retryText(OptionalLong.of(0)));
		assertEquals("will retry", WaitingPosts.retryText(OptionalLong.of(-5)));
	}

	private static WaitingPosts.YourPost needsYou(String item, String url)
	{
		return new WaitingPosts.YourPost(item + " · splitters to pick", url, WaitingPosts.Stage.NEEDS_YOU, "needs you", "Drop · " + item);
	}

	private static WaitingPosts.YourPost inReview(String label)
	{
		return new WaitingPosts.YourPost(label, null, WaitingPosts.Stage.IN_REVIEW, "in review");
	}

	private static PendingPost post(String kind, Map<String, String> fields)
	{
		return new PendingPost("2026-11-28T10:00:00Z",
			new PostPayload(kind, "0123456789abcdef", "Amu2e", null, "2026-11-28T10:00:00Z", fields, null, null));
	}
}
