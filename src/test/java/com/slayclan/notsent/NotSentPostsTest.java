package com.slayclan.notsent;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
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
	public void theSameDropSkippedAgainForTheSameReasonKeepsOneRowAndDoesNotPushOutOtherRows()
	{
		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		notSent.add("Venator shard", NotSentReason.STACKABLE);

		assertEquals(List.of("Venator shard", "Clan Raid"), whats(notSent.newestFirst()));
	}

	@Test
	public void anOlderRowSkippedAgainMovesToTheTop()
	{
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);
		notSent.add("Venator shard", NotSentReason.STACKABLE);

		assertEquals(List.of("Venator shard", "Clan Raid"), whats(notSent.newestFirst()));
	}

	@Test
	public void theSameThingSkippedForAnotherReasonGetsItsOwnRow()
	{
		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);
		notSent.add("Clan Raid", NotSentReason.TEAM_UNKNOWN);

		assertEquals(2, notSent.newestFirst().size());
	}

	@Test
	public void aListAlreadyHandedToThePanelDoesNotChangeWhenAnotherPostIsSkipped()
	{
		notSent.add("Venator shard", NotSentReason.STACKABLE);
		List<NotSentPost> shown = notSent.newestFirst();

		notSent.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);

		assertEquals(List.of("Venator shard"), whats(shown));
	}

	@Test
	public void aSkippedPostRemembersWhenItWasSkipped()
	{
		NotSentPosts clocked = new NotSentPosts(Clock.fixed(Instant.parse("2026-11-30T14:32:00Z"), ZoneOffset.UTC));

		clocked.add("Venator shard", NotSentReason.STACKABLE);

		assertEquals(Instant.parse("2026-11-30T14:32:00Z"), clocked.newestFirst().get(0).getAt());
	}

	@Test
	public void theSameDropSkippedAgainRightAfterItselfGetsTheFreshTime()
	{
		MovingClock clock = new MovingClock(Instant.parse("2026-11-30T14:32:00Z"));
		NotSentPosts clocked = new NotSentPosts(clock);
		clocked.add("Venator shard", NotSentReason.STACKABLE);

		clock.now = Instant.parse("2026-11-30T15:10:00Z");
		clocked.add("Venator shard", NotSentReason.STACKABLE);

		assertEquals(List.of(Instant.parse("2026-11-30T15:10:00Z")), clocked.newestFirst().stream().map(NotSentPost::getAt).collect(Collectors.toList()));
	}

	@Test
	public void anOlderRowSkippedAgainMovesToTheTopWithTheFreshTime()
	{
		MovingClock clock = new MovingClock(Instant.parse("2026-11-30T14:32:00Z"));
		NotSentPosts clocked = new NotSentPosts(clock);
		clocked.add("Venator shard", NotSentReason.STACKABLE);
		clocked.add("Clan Raid", NotSentReason.NOT_ALL_CLAN);

		clock.now = Instant.parse("2026-11-30T15:10:00Z");
		clocked.add("Venator shard", NotSentReason.STACKABLE);

		assertEquals(Instant.parse("2026-11-30T15:10:00Z"), clocked.newestFirst().get(0).getAt());
		assertEquals(2, clocked.newestFirst().size());
	}

	private static class MovingClock extends Clock
	{
		private Instant now;

		MovingClock(Instant now)
		{
			this.now = now;
		}

		@Override
		public ZoneId getZone()
		{
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone)
		{
			return this;
		}

		@Override
		public Instant instant()
		{
			return now;
		}
	}

	private static List<String> whats(List<NotSentPost> posts)
	{
		return posts.stream().map(NotSentPost::getWhat).collect(Collectors.toList());
	}
}
