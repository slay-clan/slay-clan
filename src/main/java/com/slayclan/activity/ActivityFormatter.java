package com.slayclan.activity;

import com.google.gson.Gson;
import com.slayclan.PluginVersion;
import com.slayclan.discord.MessageFormatter;
import com.slayclan.discord.Nonce;
import com.slayclan.discord.PostKind;
import com.slayclan.discord.PostPayload;
import com.slayclan.discord.PostProblems;
import com.slayclan.trigger.TimedLine;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Value;

/**
 * Builds the activity feed and PB posts. Field names are the bot's contract.
 */
public class ActivityFormatter
{
	@Value
	public static class Snapshot
	{
		PostPayload payload;
		String fingerprint;
	}

	private final Gson gson;

	public ActivityFormatter(Gson gson)
	{
		this.gson = gson;
	}

	public PostPayload clogEvent(String account, ClogUnlock unlock, int logSlots, Instant at)
	{
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Item", unlock.getName());
		fields.put("Item id", String.valueOf(unlock.getItemId()));
		fields.put("Item id source", unlock.getIdSource().fieldValue());
		fields.put("Quantity", "1");
		fields.put("Log slots", String.valueOf(logSlots));
		return MessageFormatter.payload(PostKind.CLOG, account, fields, at);
	}

	public PostPayload caEvent(String account, String task, int taskId, String tier, Instant at)
	{
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Task", task);
		fields.put("Task id", String.valueOf(taskId));
		fields.put("Tier", tier);
		return MessageFormatter.payload(PostKind.CA, account, fields, at);
	}

	public PostPayload status(String account, CombatAchievementStatus ca, CollectionLogStatus clog, Instant at)
	{
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("CA completed", ca.completedText());
		fields.put("CA points", String.valueOf(ca.points()));
		fields.put("CA tier status", ca.tierStatusText());
		fields.put(PostProblems.VERSION_FIELD, PluginVersion.VERSION);
		if (clog.isSentByGame())
		{
			fields.put("Log slots", clog.slotsText());
			fields.put("Log categories", clog.categoriesText());
		}
		return MessageFormatter.payload(PostKind.STATUS, account, fields, at);
	}

	public Snapshot caSnapshot(String account, long accountHash, List<CompletedAchievement> tasks, Instant at)
	{
		return snapshot(PostKind.CA_SNAPSHOT, account, accountHash, tasks, at);
	}

	/** Game count and Complete are part of the fingerprint, so the same items with a different verdict are sent again. */
	public Snapshot clogSnapshot(String account, long accountHash, CapturedLog captured, Instant at)
	{
		Map<String, String> verdict = new LinkedHashMap<>();
		verdict.put("Game count", String.valueOf(captured.getGameCount()));
		verdict.put("Complete", captured.isComplete() ? "yes" : "no");
		return snapshot(PostKind.CLOG_SNAPSHOT, account, accountHash, new SnapshotContent(captured.getItems(), verdict), at);
	}

	public Snapshot pbSnapshot(String account, long accountHash, List<StoredPersonalBest> bests, Instant at)
	{
		return snapshot(PostKind.PB_SNAPSHOT, account, accountHash, bests, at);
	}

	/**
	 * The party is the clan members who fought, so the bot can give every one of them their leaderboard row at once
	 * (decided 2026-10-22); only all-clan teams reach this point, so no outsider's name leaves the client.
	 */
	public PostPayload personalBest(String account, String boss, String time, TimedLine.Kind kind, int teamSize, List<String> party,
		PersonalBestClaim claim, Instant at)
	{
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Boss", boss);
		fields.put("Time", time);
		fields.put("Time type", timeType(kind));
		fields.put("Team size", String.valueOf(teamSize));
		fields.put("Party", String.join(", ", party));
		fields.put("New", claim.isNewRecord() ? "yes" : "no");
		// The bot keeps a post flagged as the game's stored best off a season board, and guesses the flag when it is missing
		fields.put("Stored best", "no");
		return new PostPayload(PostKind.PB.getName(), Nonce.next(), account, null, at.toString(), fields, null, null);
	}

	private static String timeType(TimedLine.Kind kind)
	{
		return kind.name().toLowerCase(Locale.ROOT);
	}

	private Snapshot snapshot(PostKind kind, String account, long accountHash, List<?> entries, Instant at)
	{
		return snapshot(kind, account, accountHash, new SnapshotContent(entries, Map.of()), at);
	}

	/**
	 * The fingerprint covers the entries and the extra fields only, so a snapshot taken later with the same content
	 * counts as unchanged. Without extra fields it is the entries alone, which keeps the fingerprints of CA and PB
	 * snapshots the bot already has, so they are not all sent again.
	 */
	private Snapshot snapshot(PostKind kind, String account, long accountHash, SnapshotContent content, Instant at)
	{
		List<?> entries = content.getEntries();
		Map<String, String> extra = content.getExtra();
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Items", String.valueOf(entries.size()));
		fields.putAll(extra);
		PostPayload payload = new PostPayload(kind.getName(), Nonce.next(), account, String.valueOf(accountHash), at.toString(),
			fields, entries, null);
		String fingerprinted = extra.isEmpty() ? gson.toJson(entries) : gson.toJson(entries) + "|" + gson.toJson(extra);
		return new Snapshot(payload, DeliveredSnapshots.fingerprint(fingerprinted));
	}

	@Value
	private static class SnapshotContent
	{
		List<?> entries;
		Map<String, String> extra;
	}
}
