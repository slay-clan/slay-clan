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

	private static PendingPost post(String kind, Map<String, String> fields)
	{
		return new PendingPost("2026-11-28T10:00:00Z",
			new PostPayload(kind, "0123456789abcdef", "Amu2e", null, "2026-11-28T10:00:00Z", fields, null, null));
	}
}
