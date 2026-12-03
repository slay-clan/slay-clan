package com.slayclan.notsent;

import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class NotSentPostsTest
{
	private final NotSentPosts notSent = new NotSentPosts();

	@Test
	public void theNewestSkippedPostIsListedFirst()
	{
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);

		assertEquals(List.of(new NotSentPost("Clan Raid", NotSentReason.NOT_ALL_CLAN), new NotSentPost("Venator shard", NotSentReason.STACKABLE)),
			notSent.newestFirst());
	}

	@Test
	public void onlyTheLastThreeSkippedPostsAreKept()
	{
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);
		notSent.add("Vardorvis 1:02", NotSentReason.TEAM_UNKNOWN);
		notSent.add("Abyssal whip", NotSentReason.WRONG_WORLD);

		assertEquals(List.of("Abyssal whip", "Vardorvis 1:02", "Clan Raid"), whats(notSent.newestFirst()));
	}

	@Test
	public void aListAlreadyHandedToThePanelDoesNotChangeWhenAnotherPostIsSkipped()
	{
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		List<NotSentPost> shown = notSent.newestFirst();

		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);

		assertEquals(List.of("Venator shard"), whats(shown));
	}

	private static List<String> whats(List<NotSentPost> posts)
	{
		return posts.stream().map(NotSentPost::getWhat).collect(Collectors.toList());
	}
}
