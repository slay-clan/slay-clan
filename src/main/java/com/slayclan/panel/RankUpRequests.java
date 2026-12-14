package com.slayclan.panel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * The member's rank-up requests per account, kept in memory only. A newer bot says in its panel answer whether a
 * request is open, which also covers a restart and a staff Reject. An older bot does not, so then a restart shows
 * the button again, and a rejected request ends the waiting state only by itself after {@link #WAITING_MILLIS}.
 */
final class RankUpRequests
{
	static final long WAITING_MILLIS = 30 * 60 * 1000L;

	private final Map<Long, Entry> byAccount = new ConcurrentHashMap<>();
	private final LongSupplier clockMillis;

	RankUpRequests(LongSupplier clockMillis)
	{
		this.clockMillis = clockMillis;
	}

	void sending(long accountHash)
	{
		byAccount.put(accountHash, new Entry(RankUp.Progress.SENDING, null, clockMillis.getAsLong()));
	}

	/** A null rank means it was not known when the request was sent, so only the time ends the waiting. */
	void sent(long accountHash, String rankWhenSent)
	{
		byAccount.put(accountHash, new Entry(RankUp.Progress.WAITING, rankWhenSent, clockMillis.getAsLong()));
	}

	void failed(long accountHash)
	{
		byAccount.remove(accountHash);
	}

	/** Once the bot says whether a request is open, its word decides, except while this client is still sending one. */
	RankUp.Progress progressOf(long accountHash, String currentRank, BotRankUpRequest botSays)
	{
		Entry kept = byAccount.computeIfPresent(accountHash, (account, entry) -> isOver(entry, currentRank, botSays) ? null : entry);
		if (isSending(kept))
		{
			return RankUp.Progress.SENDING;
		}
		if (botSays.getStatus() == BotRankUpRequest.Status.OPEN)
		{
			return RankUp.Progress.WAITING;
		}
		return kept == null ? RankUp.Progress.ASK : kept.progress;
	}

	private static boolean isSending(Entry kept)
	{
		return kept != null && kept.progress == RankUp.Progress.SENDING;
	}

	private boolean isOver(Entry entry, String currentRank, BotRankUpRequest botSays)
	{
		if (entry.progress != RankUp.Progress.WAITING)
		{
			return false;
		}
		if (closedAfterTheSend(entry, botSays))
		{
			return true;
		}
		return endedWithoutTheBot(entry, currentRank);
	}

	private boolean endedWithoutTheBot(Entry entry, String currentRank)
	{
		return rankChangedSinceSent(entry, currentRank) || waitedLongEnough(entry);
	}

	// The bot records the request before it answers the send, so only a panel answer asked for after that can know of it
	private static boolean closedAfterTheSend(Entry entry, BotRankUpRequest botSays)
	{
		return botSays.getStatus() == BotRankUpRequest.Status.CLOSED && botSays.getAskedAtMillis() > entry.sinceMillis;
	}

	private static boolean rankChangedSinceSent(Entry entry, String currentRank)
	{
		return entry.rankWhenSent != null && currentRank != null && !currentRank.equals(entry.rankWhenSent);
	}

	private boolean waitedLongEnough(Entry entry)
	{
		return clockMillis.getAsLong() - entry.sinceMillis >= WAITING_MILLIS;
	}

	private static final class Entry
	{
		private final RankUp.Progress progress;
		private final String rankWhenSent;
		private final long sinceMillis;

		private Entry(RankUp.Progress progress, String rankWhenSent, long sinceMillis)
		{
			this.progress = progress;
			this.rankWhenSent = rankWhenSent;
			this.sinceMillis = sinceMillis;
		}
	}
}
