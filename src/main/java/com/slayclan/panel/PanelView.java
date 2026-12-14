package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import com.slayclan.config.PanelSettings;
import com.slayclan.config.RemoteConfig;
import com.slayclan.task.Names;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

/** Everything the tabs draw, worked out from the bot's answer, the clan config and the game. */
@Slf4j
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
	List<NotSentLine> notSent;
	ClosestToDone closestToDone;
	/** Null when the bot is too old to send the drop. */
	BiggestDropView biggestDrop;
	/** Null when the member hid it or the bot is too old to send the ranking. */
	ClanRankingView clanRanking;
	/** Null for a member the bot sends no staff block, who then has no Staff tab. */
	StaffView staff;
	boolean complete;

	/**
	 * The points, the rank and the way to the next rank are the panel itself, so a failure there fails the whole
	 * view. Every other part is built on its own and left empty when it breaks, so one unreadable task or event
	 * never hides the numbers.
	 */
	public static PanelView of(PanelSources sources)
	{
		MemberPanel panel = sources.getMember();
		RemoteConfig clanConfig = sources.getClanConfig();
		List<ClanRankDefinition> ranks = clanConfig == null ? List.of() : clanConfig.getRanks();
		PanelSettings names = clanConfig == null ? PanelSettings.DEFAULTS : clanConfig.getPanel();
		AccountList accounts = AccountList.of(panel, sources.getLoggedInName(), altRankName(ranks));
		RankBar rankBar = RankBar.of(panel).orElse(null);
		Parts parts = new Parts();
		Map<String, TaskList.Tier> tiers = tiers(sources, parts);
		return new PanelView(
			accounts,
			Numbers.whole(panel.getPoints().getTotal()),
			iconTitle(ranks, accounts.getIconRank()),
			iconTitle(ranks, panel.getRank()),
			rankBar,
			RankUp.of(panel, names).map(rankUp -> rankUp.withProgress(sources.getRankUpProgress())).orElse(null),
			rankBar == null ? null : iconTitle(ranks, rankBar.getNextRank()),
			PointCategories.of(panel.getPoints().getCategories(), names.getManualCategory()),
			tiers,
			parts.built("events", List.of(), () -> EventCards.of(sources, ranks, names)),
			parts.built("your posts", List.of(),
				() -> WaitingPosts.yours(panel.getAnswerInDiscord(), panel.getWaitingForStaff(), sources.getKeptPosts(), sources.getSecondsUntilRetry())),
			parts.built("recent decisions", null, () -> StaffDecisions.sentBy(panel)),
			parts.built("not sent", List.of(), () -> notSentLines(sources)),
			parts.built("closest to done", ClosestToDone.of(Map.of()), () -> ClosestToDone.of(tiers)),
			parts.built("biggest drop", null, () -> BiggestDropView.of(panel)),
			parts.built("clan ranking", null, () -> sources.isShowClanRanking() ? ClanRankingView.of(panel) : null),
			parts.built("staff tab", null, () -> StaffView.of(panel.getStaff(), sources.getNow())),
			sources.isKeptPostsRead() && !parts.anyLeftOut);
	}

	private static List<NotSentLine> notSentLines(PanelSources sources)
	{
		return sources.getNotSent().stream()
			.map(post -> NotSentLine.of(post, sources.getNow(), sources.getZone()))
			.collect(Collectors.toList());
	}

	private static class Parts
	{
		private boolean anyLeftOut;

		<T> T built(String name, T whenBroken, Supplier<T> part)
		{
			try
			{
				return part.get();
			}
			catch (RuntimeException failure)
			{
				log.debug("The side panel leaves out its {}", name, failure);
				anyLeftOut = true;
				return whenBroken;
			}
		}
	}

	public Set<String> iconTitles()
	{
		return Stream.concat(Stream.of(rankIconTitle, mainRankIconTitle, nextRankIconTitle), events.stream().map(EventCard::getIconTitle))
			.filter(Objects::nonNull)
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	private static Map<String, TaskList.Tier> tiers(PanelSources sources, Parts parts)
	{
		Map<String, TaskList.Tier> tiers = new LinkedHashMap<>();
		RemoteConfig clanConfig = sources.getClanConfig();
		if (clanConfig == null)
		{
			return tiers;
		}
		for (String name : parts.built("task tiers", List.<String>of(), () -> TaskList.tiers(clanConfig)))
		{
			TaskList.Tier tier = parts.built("tier " + name, null,
				() -> TaskList.tier(clanConfig, name, sources.getMember().getDoneTasks(), sources.getGame()));
			if (tier != null)
			{
				tiers.put(name, tier);
			}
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
