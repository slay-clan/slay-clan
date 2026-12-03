package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import com.slayclan.config.PanelSettings;
import com.slayclan.config.RemoteConfig;
import com.slayclan.notsent.NotSentPost;
import com.slayclan.task.Names;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Value;

/** Everything the three tabs draw, worked out from the bot's answer, the clan config and the game. */
@Value
public class PanelView
{
	AccountList accounts;
	String points;
	/** In-game clan title names; null when the clan config gives the rank no picture. */
	String rankIconTitle;
	/** The main account's rank picture, which the rank bar starts from even when an alt is logged in. */
	String mainRankIconTitle;
	RankBar rankBar;
	/** Null when the rank has no next rank reached by points. */
	RankUp rankUp;
	String nextRankIconTitle;
	PointCategories categories;
	/** By tier name, in the clan's order. Empty while the clan config has not loaded. */
	Map<String, TaskList.Tier> tiers;
	List<EventCard> events;
	List<WaitingPosts.YourPost> yourPosts;
	/** Null when the bot sends no decisions. */
	List<StaffDecisions.Line> recentDecisions;
	/** Newest first. */
	List<NotSentPost> notSent;
	ClosestToDone closestToDone;
	/** Null when the bot is too old to send the drop. */
	BiggestDropView biggestDrop;
	/** Null when the member hid it or the bot is too old to send the ranking. */
	ClanRankingView clanRanking;

	public static PanelView of(PanelSources sources)
	{
		MemberPanel panel = sources.getMember();
		RemoteConfig clanConfig = sources.getClanConfig();
		List<ClanRankDefinition> ranks = clanConfig == null ? List.of() : clanConfig.getRanks();
		PanelSettings names = clanConfig == null ? PanelSettings.DEFAULTS : clanConfig.getPanel();
		AccountList accounts = AccountList.of(panel, sources.getLoggedInName(), altRankName(ranks));
		RankBar rankBar = RankBar.of(panel).orElse(null);
		Map<String, TaskList.Tier> tiers = tiers(sources);
		return new PanelView(
			accounts,
			Numbers.whole(panel.getPoints().getTotal()),
			iconTitle(ranks, accounts.getIconRank()),
			iconTitle(ranks, panel.getRank()),
			rankBar,
			RankUp.of(panel, names).orElse(null),
			rankBar == null ? null : iconTitle(ranks, rankBar.getNextRank()),
			PointCategories.of(panel.getPoints().getCategories(), names.getManualCategory()),
			tiers,
			EventCards.of(panel, ranks, names.getOneOffEventKinds(), sources.getNow()),
			WaitingPosts.yours(panel.getAnswerInDiscord(), panel.getWaitingForStaff(), sources.getKeptPosts(), sources.getSecondsUntilRetry()),
			StaffDecisions.of(panel.getRecentDecisions()),
			sources.getNotSent(),
			ClosestToDone.of(tiers),
			BiggestDropView.of(panel),
			ClanRankingView.of(panel, sources.isShowClanRanking()));
	}

	public Set<String> iconTitles()
	{
		return Stream.concat(Stream.of(rankIconTitle, mainRankIconTitle, nextRankIconTitle), events.stream().map(EventCard::getIconTitle))
			.filter(Objects::nonNull)
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	private static Map<String, TaskList.Tier> tiers(PanelSources sources)
	{
		Map<String, TaskList.Tier> tiers = new LinkedHashMap<>();
		RemoteConfig clanConfig = sources.getClanConfig();
		if (clanConfig != null)
		{
			TaskList.tiers(clanConfig).forEach(tier ->
				tiers.put(tier, TaskList.tier(clanConfig, tier, sources.getMember().getDoneTasks(), sources.getGame())));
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
