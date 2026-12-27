package com.slayclan.config;

import com.slayclan.buyin.BuyInSettings;
import com.slayclan.task.Names;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.Data;

@Data
public class RemoteConfig
{
	// Long enough to die, regear and walk back into an instance a clan member kept open
	public static final int DEFAULT_SAME_FIGHT_MINUTES = 10;
	public static final int DEFAULT_CLAN_MEMBER_NEARBY_MINUTES = 5;

	private String clanName;
	/** Only the tasks this plugin version detects and posts. */
	private List<TaskDefinition> tasks;
	/**
	 * Tasks the plugin shows but never detects or posts: those the bot hands out, and those whose trigger type
	 * only a newer plugin version knows.
	 */
	private List<TaskDefinition> listedOnlyTasks = List.of();
	/**
	 * Every task of the clan, detected or only listed, in the order of the clan's task list: tier by tier, within
	 * a tier by the clan's number. Tasks sharing a number, or having none (those come last), stay in the order
	 * written, "tasks" before "botTasks".
	 */
	private List<TaskDefinition> allTasks = List.of();
	private List<String> tiers = List.of();
	/** From the lowest rank to the highest, special ranks where the clan placed them. */
	private List<ClanRankDefinition> ranks = List.of();
	private PanelSettings panel = PanelSettings.DEFAULTS;
	private List<TaskDefinition> pieceDrops = List.of();
	private List<String> ignoredContent;
	private List<String> ignoredLootSources = List.of();
	private String pbSeasonStart;
	private BuyInSettings buyIns = BuyInSettings.OFF;
	/** Counted from leaving an instance where a clan member was seen. */
	private int sameFightMinutes = DEFAULT_SAME_FIGHT_MINUTES;
	/** Counted from when a clan member was last in view, or a monster was last hurt by both the player and somebody else. */
	private int clanMemberNearbyMinutes = DEFAULT_CLAN_MEMBER_NEARBY_MINUTES;
	private List<String> rewardContainers;
	private CollectionLogFallback collectionLogFallback;

	public CollectionLogFallback getCollectionLogFallback()
	{
		return collectionLogFallback == null ? CollectionLogFallback.skippingNothing() : collectionLogFallback;
	}

	/**
	 * Objects whose rewards the Loot Tracker never reports, so their new inventory items are posted as drops. Names
	 * match like {@link #ignores}. Without the list no container is watched.
	 */
	public boolean isRewardContainer(String objectName)
	{
		return rewardContainers != null && rewardContainers.stream().anyMatch(pattern -> Names.matches(pattern, objectName));
	}

	/**
	 * True when the clan has switched this boss or raid off: no task and no personal best is posted for it.
	 * Lets the clan silence new content whose messages turn out wrong, within minutes and without a plugin
	 * release. Names match like triggers, ignoring case and apostrophes, with a trailing {@code *} wildcard.
	 */
	public boolean ignores(String contentName)
	{
		return ignoredContent != null && ignoredContent.stream().anyMatch(pattern -> Names.matches(pattern, contentName));
	}

	/**
	 * True for a Loot Tracker source that can never honestly hold a drop, such as polishing a tarnished item, whose
	 * "loot" is whatever the member's inventory changes by next. Names match like {@link #ignores}.
	 */
	public boolean neverCountsLootFrom(String source)
	{
		return ignoredLootSources.stream().anyMatch(pattern -> Names.matches(pattern, source));
	}

	public List<TaskDefinition> tasksInTier(String tier)
	{
		return allTasks.stream().filter(task -> Names.same(task.getTier(), tier)).collect(Collectors.toList());
	}

	public Optional<ClanRankDefinition> rank(String name)
	{
		return ranks.stream().filter(rank -> Names.same(rank.getName(), name)).findFirst();
	}
}
