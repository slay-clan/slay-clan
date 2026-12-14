package com.slayclan.panel;

import com.slayclan.config.DiscordLink;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PostPayload;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Value;

public final class WaitingPosts
{
	private static final String TASK = "task";
	private static final String DROP = "drop";
	private static final String PERSONAL_BEST = "pb";
	private static final String NEEDS_YOU_PILL = "needs you";
	private static final String IN_REVIEW_PILL = "in review";
	private static final String SPLITTERS_TO_PICK = "splitters to pick";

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
			.map(WaitingPosts::awaited)
			.collect(Collectors.toList());
	}

	private static YourPost awaited(MemberPanel.AwaitedAnswer answer)
	{
		String kind = PanelText.trimmed(answer.getKind());
		String item = labelled(kind, PanelText.trimmed(answer.getTitle()));
		String line = DROP.equals(kind) ? PanelText.trimmed(answer.getTitle()) + PanelText.SEPARATOR + SPLITTERS_TO_PICK : item;
		return new YourPost(line, DiscordLink.checked(answer.getUrl()).orElse(null), Stage.NEEDS_YOU, NEEDS_YOU_PILL, item);
	}

	@Getter
	@RequiredArgsConstructor
	public enum Stage
	{
		NEEDS_YOU(PanelColors.ACCENT, PillLook.NEEDS_YOU),
		IN_REVIEW(PanelColors.REVIEW_BLUE, PillLook.WAIT),
		IN_PLUGIN(PanelColors.WAIT_YELLOW, PillLook.WAIT);

		private final Color dot;
		private final PillLook pill;
	}

	@Value
	@AllArgsConstructor
	public static class YourPost
	{
		String label;
		/** Null when the bot gave no Discord link, so the row opens nothing. */
		String url;
		Stage stage;
		String pillText;
		/** The whole text shown when hovering the line, which may say more than the line itself. */
		String hover;

		public YourPost(String label, String url, Stage stage, String pillText)
		{
			this(label, url, stage, pillText, label);
		}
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

	static String labelled(String kind, String title)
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
