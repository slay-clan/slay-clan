package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.Optional;
import lombok.Builder;
import lombok.Value;

/**
 * What the member is told about getting the next rank. Reaching the points does not change the rank: staff do,
 * once the member asks with the button, which sends the request through the clan bot. A bot from before rank-up
 * requests cannot take it, so the clan's rank up channel and its link from the clan config are kept to fall back
 * on. The next rank's extra requirement comes from the bot, in the clan sheet's own words.
 */
@Value
@Builder(toBuilder = true)
public class RankUp
{
	public enum Progress
	{
		ASK, SENDING, WAITING
	}

	private static final String ASK_STAFF = "Ask staff for a rank up";
	private static final String UNNAMED_REQUIREMENT = "The next rank has a requirement you do not meet yet";

	boolean ready;
	/**
	 * The extra requirement and where to ask, for under the bar while the points are not reached or while they are
	 * but the bot says the requirement is not met; empty for none.
	 */
	@Builder.Default
	String barNote = "";
	/** For the ready box once the points are reached: the requirement to meet before asking; empty for none. */
	@Builder.Default
	String readyNote = "";
	/** The bot's own line about the member's progress on the requirement; empty for none. */
	@Builder.Default
	String stats = "";
	/** Where the member's own request is, so the box can show it instead of the button. */
	@Builder.Default
	Progress progress = Progress.ASK;
	/** Staff's reason for rejecting the member's latest request; empty when it was not rejected or the bot does not say. */
	@Builder.Default
	String rejectReason = "";
	/** Null when the member is not ready. */
	String buttonLabel;
	/** The rank up channel to open when the bot cannot take the request; null when the clan config has no link. */
	String fallbackUrl;
	/** Where to ask, for the chat when the bot cannot take the request and there is no link to open. */
	@Builder.Default
	String fallbackLine = "";

	RankUp withProgress(Progress progress)
	{
		return toBuilder().progress(progress).build();
	}

	/** Empty for a rank without a next rank reached by points. */
	public static Optional<RankUp> of(MemberPanel panel, PanelSettings settings)
	{
		return RankBar.of(panel).map(bar -> of(bar.isReady(), panel.getNextRank(), settings, BotRankUpRequest.rejectReasonIn(panel)));
	}

	boolean isRejected()
	{
		return progress == Progress.ASK && !rejectReason.isEmpty();
	}

	private static RankUp of(boolean ready, MemberPanel.NextRank next, PanelSettings settings, String rejectReason)
	{
		String channel = PanelText.trimmed(settings.getRankUpChannel());
		String requirement = requirementOf(next);
		String note = requirement(requirementOrUnnamed(next));
		String stats = note.isEmpty() ? "" : progressLine(next.getWiseOldMan());
		if (!ready)
		{
			return builder().stats(stats).barNote(note).rejectReason(rejectReason).build();
		}
		return builder().ready(true).stats(stats).readyNote(readyRequirement(requirement)).rejectReason(rejectReason)
			.buttonLabel(ASK_STAFF).fallbackUrl(settings.getRankUpUrl()).fallbackLine(whereToAsk(channel) + ".").build();
	}

	private static String progressLine(MemberPanel.WiseOldMan progress)
	{
		return progress == null ? "" : PanelText.trimmed(progress.getLine());
	}

	// Without this a member with the points but no button would not be told why
	private static String requirementOrUnnamed(MemberPanel.NextRank next)
	{
		return isMissedButUnnamed(next) ? UNNAMED_REQUIREMENT : requirementOf(next);
	}

	private static boolean isMissedButUnnamed(MemberPanel.NextRank next)
	{
		return RankBar.missesTheRequirement(next) && requirementOf(next).isEmpty();
	}

	private static String requirementOf(MemberPanel.NextRank next)
	{
		return PanelText.trimmed(next.getNote());
	}

	private static String readyRequirement(String note)
	{
		return note.isEmpty() ? "" : asASentence(note) + " Ask staff once you meet it.";
	}

	private static String requirement(String note)
	{
		if (note.isEmpty())
		{
			return "";
		}
		return note.equals(UNNAMED_REQUIREMENT) ? asASentence(note) : "Needs " + withoutFullStop(note);
	}

	private static String withoutFullStop(String note)
	{
		return note.endsWith(".") ? note.substring(0, note.length() - 1) : note;
	}

	private static String whereToAsk(String channel)
	{
		return channel.isEmpty() ? ASK_STAFF : "Ask staff in " + channel;
	}

	private static String asASentence(String note)
	{
		return note.matches(".*[.!?]$") ? note : note + ".";
	}
}
