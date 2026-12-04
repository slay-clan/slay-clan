package com.slayclan.panel;

import com.slayclan.config.DiscordLink;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PostPayload;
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

	private WaitingPosts()
	{
	}

	/** Posts the bot has recorded and no staff member has approved or rejected yet. */
	public static List<String> forStaff(List<MemberPanel.WaitingPost> posts)
	{
		return posts.stream()
			.map(post -> labelled(PanelText.trimmed(post.getKind()), PanelText.trimmed(post.getTitle())))
			.collect(Collectors.toList());
	}

	public static List<AnswerInDiscord> inDiscord(List<MemberPanel.AwaitedAnswer> answers)
	{
		return answers.stream()
			.map(answer -> new AnswerInDiscord(labelled(PanelText.trimmed(answer.getKind()), PanelText.trimmed(answer.getTitle())),
				DiscordLink.checked(answer.getUrl()).orElse(null)))
			.collect(Collectors.toList());
	}

	@Value
	public static class AnswerInDiscord
	{
		String label;
		/** Null when the bot gave no Discord link, so the row opens nothing. */
		String url;
	}

	/** Posts the bot could not take yet, which the plugin keeps and sends again. */
	public static List<String> inPlugin(List<PendingPost> posts)
	{
		return posts.stream().map(post -> named(post.getPayload())).collect(Collectors.toList());
	}

	/** @param secondsUntilRetry until the plugin sends its kept posts again, empty when that is not known */
	public static String retryText(OptionalLong secondsUntilRetry)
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
