package com.slayclan.panel;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * The member's own numbers as the clan bot answers them on /api/v1/me. Field names are the bot's contract. Every
 * field may be missing in an answer from an older bot, so the lists are never null once {@link #withoutGaps()}
 * has run, and texts are read through {@link PanelText#trimmed(String)} where they are shown.
 */
@Data
public class MemberPanel
{
	private String rsn;
	private List<String> alts;
	private String rank;
	private Points points;
	private NextRank nextRank;
	private List<DoneTask> doneTasks;
	private List<WaitingPost> waitingForStaff;
	private List<AwaitedAnswer> answerInDiscord;
	/** Newest first. */
	private List<RecentDecision> recentDecisions;
	private BiggestDrop biggestDrop;
	/** The place in the clan by points; null for a member without points, and also from a bot too old to send it. */
	private ClanRanking clanRanking;
	/** "open" or "closed"; missing from a bot that does not know yet, or is too old to say. */
	private String rankUpRequest;
	/** Staff's reason, sent only with a closed request that staff rejected. */
	private String rankUpRejectReason;
	/** The panel keys the answer carried at all; Gson cannot tell a null value from a missing key. */
	@EqualsAndHashCode.Include
	private transient Set<String> sentKeys = Set.of();
	private List<PanelEvent> events;
	/**
	 * Null for a member without the Bot control role and from a bot too old to send it. It is read apart from the
	 * rest, so a block that cannot be read never takes the member's numbers with it.
	 */
	@EqualsAndHashCode.Include
	private transient StaffBlock staff;

	@Data
	public static class ClanRanking
	{
		private int place;
		private int of;
	}

	@Data
	public static class Points
	{
		private double total;
		private List<Category> categories;
	}

	@Data
	public static class Category
	{
		private String name;
		private double points;
	}

	@Data
	public static class NextRank
	{
		private String name;
		private double points;
		private double pointsToGo;
		/** Where the member's current rank starts, 0 for a rank without points; null from a bot that does not say. */
		private Double currentRankPoints;
		/** What the next rank asks for besides points, in the clan sheet's own words; empty or missing for none. */
		private String note;
		/** Null when the bot has nothing to say about the member's progress on the requirement, or from an older bot. */
		private WiseOldMan wiseOldMan;
	}

	@Data
	public static class WiseOldMan
	{
		/** The member's progress on the requirement as a finished sentence, shown as written. */
		private String line;
		/** Whether the member meets the requirement; null when the bot cannot tell, or from an older bot. */
		private Boolean met;
	}

	@Data
	public static class DoneTask
	{
		private String tier;
		private String task;
		private Integer count;

		/** The bot only lists a task it approved, so one without a count was done once. */
		int timesApproved()
		{
			return count == null ? 1 : count;
		}
	}

	@Data
	public static class WaitingPost
	{
		private String kind;
		private String title;
	}

	/** A post that waits for the member's own answer in Discord, such as a drop form asking for the splitters. */
	@Data
	public static class AwaitedAnswer
	{
		private String kind;
		private String title;
		/** The post in Discord; only discord.com links are ever opened. */
		private String url;
	}

	/** A staff member approved or rejected a post the member was in; points are the member's own share. */
	@Data
	public static class RecentDecision
	{
		private String kind;
		private String title;
		private boolean approved;
		private double points;
	}

	/** The member's biggest approved drop of the last 30 days; value is the whole drop, share the member's own part. */
	@Data
	public static class BiggestDrop
	{
		private String item;
		private double value;
		private double share;
		private String date;
		private String source;
	}

	boolean sends(String key)
	{
		return sentKeys.contains(key);
	}

	MemberPanel withoutGaps()
	{
		rsn = PanelText.trimmed(rsn);
		rank = PanelText.trimmed(rank);
		alts = present(alts);
		doneTasks = present(doneTasks);
		waitingForStaff = present(waitingForStaff);
		answerInDiscord = present(answerInDiscord);
		recentDecisions = recentDecisions == null ? null : present(recentDecisions);
		events = present(events);
		if (points == null)
		{
			points = new Points();
		}
		points.setCategories(present(points.getCategories()));
		return this;
	}

	static <T> List<T> present(List<T> list)
	{
		return list == null ? List.of() : list.stream().filter(Objects::nonNull).collect(Collectors.toUnmodifiableList());
	}
}
