package com.slayclan.panel;

import com.slayclan.config.PanelSettings;
import java.util.Optional;
import lombok.Builder;
import lombok.Value;

/**
 * What the member is told about getting the next rank. Reaching the points does not change the rank: staff do,
 * when the member asks in the clan's rank up channel. The channel and its link come from the clan config and the
 * next rank's extra requirement from the bot, in the clan sheet's own words.
 */
@Value
@Builder
public class RankUp
{
	private static final String ASK_WITHOUT_A_CHANNEL = "Ask staff for a rank up";

	boolean ready;
	/** The extra requirement and where to ask, for under the bar while the points are not reached; empty for none. */
	@Builder.Default
	String barNote = "";
	/** For the ready box once the points are reached: the same text, or where to ask when there is no button to say it; empty for none. */
	@Builder.Default
	String readyNote = "";
	/** The bot's own line about the member's progress on the requirement; empty for none. */
	@Builder.Default
	String stats = "";
	/** Null when the member is not ready or the clan config has no link to open. */
	String buttonLabel;
	String buttonUrl;

	/** Empty for a rank without a next rank reached by points. */
	public static Optional<RankUp> of(MemberPanel panel, PanelSettings settings)
	{
		return RankBar.of(panel).map(bar -> of(bar.isReady(), panel.getNextRank(), settings));
	}

	private static RankUp of(boolean ready, MemberPanel.NextRank next, PanelSettings settings)
	{
		String channel = PanelText.trimmed(settings.getRankUpChannel());
		String note = requirement(PanelText.trimmed(next.getNote()), channel);
		String stats = note.isEmpty() ? "" : progressLine(next.getWiseOldMan());
		if (!ready)
		{
			return builder().stats(stats).barNote(note).build();
		}
		String url = settings.getRankUpUrl();
		if (url == null)
		{
			return builder().ready(true).stats(stats).readyNote(note.isEmpty() ? whereToAsk(channel) + "." : note).build();
		}
		return builder().ready(true).stats(stats).readyNote(note).buttonLabel(buttonLabel(channel)).buttonUrl(url).build();
	}

	private static String progressLine(MemberPanel.WiseOldMan progress)
	{
		return progress == null ? "" : PanelText.trimmed(progress.getLine());
	}

	private static String buttonLabel(String channel)
	{
		return channel.isEmpty() ? ASK_WITHOUT_A_CHANNEL : "Open " + channel;
	}

	private static String requirement(String note, String channel)
	{
		if (note.isEmpty())
		{
			return "";
		}
		return asASentence(note) + " " + whereToAsk(channel) + " once you meet it.";
	}

	private static String whereToAsk(String channel)
	{
		return channel.isEmpty() ? ASK_WITHOUT_A_CHANNEL : "Ask staff in " + channel;
	}

	private static String asASentence(String note)
	{
		return note.matches(".*[.!?]$") ? note : note + ".";
	}
}
