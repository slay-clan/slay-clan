package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import com.slayclan.config.PanelSettings;
import com.slayclan.config.RemoteConfig;
import com.slayclan.discord.PendingPost;
import com.slayclan.task.Names;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Value;

/** Everything the four tabs draw, worked out from the bot's answer, the clan config and the game. */
@Value
public class PanelView
{
	AccountList accounts;
	String points;
	/** In-game clan title names; null when the clan config gives the rank no picture. */
	String rankIconTitle;
	RankBar rankBar;
	/** Null when the rank has no next rank reached by points. */
	RankUp rankUp;
	String nextRankIconTitle;
	PointCategories categories;
	/** By tier name, in the clan's order. Empty while the clan config has not loaded. */
	Map<String, TaskList.Tier> tiers;
	List<EventCard> events;
	List<String> postsInPlugin;
	String retryText;
	List<String> postsForStaff;

	/**
	 * @param clanConfig null while it has not loaded
	 * @param loggedInName null while logged out
	 * @param secondsUntilRetry until the plugin sends its kept posts again, empty when that is not known
	 */
	public static PanelView of(MemberPanel panel, RemoteConfig clanConfig, String loggedInName, GameProgress game,
		List<PendingPost> keptPosts, OptionalLong secondsUntilRetry, Instant now)
	{
		List<ClanRankDefinition> ranks = clanConfig == null ? List.of() : clanConfig.getRanks();
		PanelSettings names = clanConfig == null ? PanelSettings.DEFAULTS : clanConfig.getPanel();
		AccountList accounts = AccountList.of(panel, loggedInName, altRankName(ranks));
		RankBar rankBar = RankBar.of(panel).orElse(null);
		return new PanelView(
			accounts,
			Numbers.whole(panel.getPoints().getTotal()),
			iconTitle(ranks, accounts.getIconRank()),
			rankBar,
			RankUp.of(panel, names).orElse(null),
			rankBar == null ? null : iconTitle(ranks, rankBar.getNextRank()),
			PointCategories.of(panel.getPoints().getCategories(), names.getManualCategory()),
			tiers(clanConfig, panel, game),
			EventCards.of(panel, ranks, names.getOneOffEventKinds(), now),
			WaitingPosts.inPlugin(keptPosts),
			WaitingPosts.retryText(secondsUntilRetry),
			WaitingPosts.forStaff(panel.getWaitingForStaff()));
	}

	public Set<String> iconTitles()
	{
		return Stream.concat(Stream.of(rankIconTitle, nextRankIconTitle), events.stream().map(EventCard::getIconTitle))
			.filter(Objects::nonNull)
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	private static Map<String, TaskList.Tier> tiers(RemoteConfig clanConfig, MemberPanel panel, GameProgress game)
	{
		Map<String, TaskList.Tier> tiers = new LinkedHashMap<>();
		if (clanConfig != null)
		{
			TaskList.tiers(clanConfig).forEach(tier -> tiers.put(tier, TaskList.tier(clanConfig, tier, panel.getDoneTasks(), game)));
		}
		return tiers;
	}

	private static String altRankName(List<ClanRankDefinition> ranks)
	{
		return ranks.stream().filter(ClanRankDefinition::isAlt)
			.map(ClanRankDefinition::getName)
			.findFirst()
			.orElse(null);
	}

	private static String iconTitle(List<ClanRankDefinition> ranks, String rankName)
	{
		return rank(ranks, rankName).map(ClanRankDefinition::getIcon).filter(Objects::nonNull).findFirst().orElse(null);
	}

	private static Stream<ClanRankDefinition> rank(List<ClanRankDefinition> ranks, String rankName)
	{
		return ranks.stream().filter(rank -> Names.same(rank.getName(), rankName));
	}
}
