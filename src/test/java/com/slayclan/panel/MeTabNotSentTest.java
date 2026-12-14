package com.slayclan.panel;

import com.slayclan.notsent.NotSentPost;
import com.slayclan.notsent.NotSentReason;
import java.time.Instant;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabNotSentTest
{
	private static final String EVERYTHING_WENT_OUT = "Every drop and post the plugin saw went out.";
	private static final NotSentPost STACKABLE_SHARD = new NotSentPost("Venator shard", NotSentReason.STACKABLE);
	private static final NotSentPost RAID_WITH_A_STRANGER = new NotSentPost("Clan Raid", NotSentReason.NOT_ALL_CLAN);

	@Test
	public void aPostNotSentForANonClanTeamMateShowsWithThatReason()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), RAID_WITH_A_STRANGER, STACKABLE_SHARD));

		assertTrue(texts.contains("Clan Raid"));
		assertTrue(texts.contains("a non-clan player was in the team"));
	}

	@Test
	public void aStackableDropNotSentShowsThatStackablesNeverCount()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), RAID_WITH_A_STRANGER, STACKABLE_SHARD));

		assertTrue(texts.contains("Venator shard"));
		assertTrue(texts.contains("stackable, never counts"));
	}

	@Test
	public void pileOfAStackableItemShowsAsMoreThanOneOfAStackableItem()
	{
		NotSentPost shardPile = new NotSentPost("Venator shard", NotSentReason.STACKABLE_PILE);

		assertTrue(PanelTexts.of(tabShowing(PanelJson.member(), shardPile)).contains("more than one of a stackable item"));
	}

	@Test
	public void theNewestSkippedPostIsListedAtTheTop()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), RAID_WITH_A_STRANGER, STACKABLE_SHARD));

		assertTrue(texts.indexOf("Clan Raid") < texts.indexOf("Venator shard"));
	}

	@Test
	public void notSentSitsRightUnderRecentDecisionsAndAboveClosestToDone()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.withRecentDecisions("[]"), STACKABLE_SHARD));

		assertTrue(texts.indexOf("Recent decisions") < texts.indexOf("Not sent"));
		assertTrue(texts.indexOf("Not sent") < texts.indexOf("Closest to done"));
	}

	@Test
	public void withNothingSkippedNotSentStillShowsAndSaysEverythingWentOut()
	{
		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member()));

		assertTrue(texts.contains("Not sent"));
		assertTrue(texts.contains(EVERYTHING_WENT_OUT));
	}

	@Test
	public void withASkippedPostTheEverythingWentOutLineIsHidden()
	{
		assertFalse(PanelTexts.of(tabShowing(PanelJson.member(), STACKABLE_SHARD)).contains(EVERYTHING_WENT_OUT));
	}

	@Test
	public void aPostNotSentEarlierTodayShowsTheTimeItHappened()
	{
		NotSentPost earlierToday = new NotSentPost("Venator shard", NotSentReason.STACKABLE, Instant.parse("2026-11-28T08:05:00Z"));

		assertTrue(PanelTexts.of(tabShowing(PanelJson.member(), earlierToday)).contains("08:05"));
	}

	@Test
	public void aPostNotSentOnAnEarlierDayShowsTheDateItHappened()
	{
		NotSentPost yesterday = new NotSentPost("Venator shard", NotSentReason.STACKABLE, Instant.parse("2026-11-27T23:59:00Z"));

		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), yesterday));

		assertTrue(texts.contains("Nov 27"));
		assertFalse(texts.contains("23:59"));
	}

	@Test
	public void theWhenSitsOnTheLineOfTheItemAndTheReasonUnderIt()
	{
		NotSentPost post = new NotSentPost("Venator shard", NotSentReason.STACKABLE, Instant.parse("2026-11-28T08:05:00Z"));

		List<String> texts = PanelTexts.of(tabShowing(PanelJson.member(), post));
		int item = texts.indexOf("Venator shard");

		assertEquals(List.of("Venator shard", "08:05", "stackable, never counts"), texts.subList(item, item + 3));
	}

	private static MeTab tabShowing(MemberPanel member, NotSentPost... newestFirst)
	{
		return MeTabs.showing(MeTabs.sources(member).notSent(List.of(newestFirst)));
	}
}
