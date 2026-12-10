package com.slayclan.panel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * The member's rank-up requests per account, kept in memory only: the bot has no flag for an open request, and
 * keeping it across a restart would need a new stored setting. A restart shows the button again, and the bot then
 * answers that the request is still waiting. A request that staff rejected leaves no trace for the plugin, so the
 * waiting state also ends by itself after {@link #WAITING_MILLIS}.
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

	RankUp.Progress progressOf(long accountHash, String currentRank)
	{
		Entry kept = byAccount.computeIfPresent(accountHash, (account, entry) -> isOver(entry, currentRank) ? null : entry);
		return kept == null ? RankUp.Progress.ASK : kept.progress;
	}

	private boolean isOver(Entry entry, String currentRank)
	{
		return entry.progress == RankUp.Progress.WAITING && (rankChangedSinceSent(entry, currentRank) || waitedLongEnough(entry));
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
