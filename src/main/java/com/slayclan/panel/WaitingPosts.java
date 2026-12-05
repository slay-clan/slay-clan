package com.slayclan.panel;

import com.slayclan.config.DiscordLink;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PostPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.stream.Collectors;
import lombok.Value;

public final class WaitingPosts
{
	private static final String TASK = "task";
	private static final String DROP = "drop";
	private static final String PERSONAL_BEST = "pb";
	private static final String NEEDS_YOU_PILL = "needs you";
	private static final String IN_REVIEW_PILL = "in review";

	private WaitingPosts()
	{
	}

	/** Posts the bot has recorded and no staff member has approved or rejected yet. */
	static List<String> forStaff(List<MemberPanel.WaitingPost> posts)
	{
		return posts.stream()
			.map(post -> labelled(PanelText.trimmed(post.getKind()), PanelText.trimmed(post.getTitle())))
			.collect(Collectors.toList());
	}

	static List<YourPost> yours(List<MemberPanel.AwaitedAnswer> answersInDiscord, List<MemberPanel.WaitingPost> waitingForStaff,
		List<PendingPost> keptPosts, OptionalLong secondsUntilRetry)
	{
		String retry = retryText(secondsUntilRetry);
		List<YourPost> posts = new ArrayList<>(inDiscord(answersInDiscord));
		forStaff(waitingForStaff).forEach(label -> posts.add(new YourPost(label, null, Stage.IN_REVIEW, IN_REVIEW_PILL)));
		inPlugin(keptPosts).forEach(label -> posts.add(new YourPost(label, null, Stage.IN_PLUGIN, retry)));
		return posts;
	}

	static List<YourPost> inDiscord(List<MemberPanel.AwaitedAnswer> answers)
	{
		return answers.stream()
			.map(answer -> new YourPost(labelled(PanelText.trimmed(answer.getKind()), PanelText.trimmed(answer.getTitle())),
				DiscordLink.checked(answer.getUrl()).orElse(null), Stage.NEEDS_YOU, NEEDS_YOU_PILL))
			.collect(Collectors.toList());
	}

	public enum Stage
	{
		NEEDS_YOU,
		IN_REVIEW,
		IN_PLUGIN
	}

	@Value
	public static class YourPost
	{
		String label;
		/** Null when the bot gave no Discord link, so the row opens nothing. */
		String url;
		Stage stage;
		String pillText;
	}

	/** Posts the bot could not take yet, which the plugin keeps and sends again. */
	static List<String> inPlugin(List<PendingPost> posts)
	{
		return posts.stream().map(post -> named(post.getPayload())).collect(Collectors.toList());
	}

	/** @param secondsUntilRetry until the plugin sends its kept posts again, empty when that is not known */
	static String retryText(OptionalLong secondsUntilRetry)
	{
		long seconds = secondsUntilRetry.orElse(0);
		return seconds > 0 ? "retry " + (seconds + 59) / 60 + " min" : "will retry";
	}

	private static String labelled(String kind, String title)
	{
		switch (kind)
		{
			case DROP:
				return "Drop" + PanelText.SEPARATOR + title;
			case PERSONAL_BEST:
				return "PB" + PanelText.SEPARATOR + title;
			default:
				return title;
		}
	}

	private static String named(PostPayload payload)
	{
		Map<String, String> fields = payload.getFields() == null ? Map.of() : payload.getFields();
		String kind = PanelText.trimmed(payload.getKind());
		switch (kind)
		{
			case TASK:
				return fields.getOrDefault("Task", kind);
			case DROP:
				return labelled(DROP, fields.getOrDefault("Item", ""));
			case PERSONAL_BEST:
				return labelled(PERSONAL_BEST, (fields.getOrDefault("Boss", "") + " " + fields.getOrDefault("Time", "")).trim());
			case "clog":
				return "Collection log" + PanelText.SEPARATOR + fields.getOrDefault("Item", "");
			case "ca":
				return "Combat achievement" + PanelText.SEPARATOR + fields.getOrDefault("Task", "");
			case "status":
				return "Progress update";
			default:
				return kind;
		}
	}
}
