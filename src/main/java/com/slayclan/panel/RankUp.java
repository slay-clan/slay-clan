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
@Builder
public class RankUp
{
	private static final String ASK_STAFF = "Ask staff for a rank up";

	boolean ready;
	/** The extra requirement and where to ask, for under the bar while the points are not reached; empty for none. */
	@Builder.Default
	String barNote = "";
	/** For the ready box once the points are reached: the requirement to meet before asking; empty for none. */
	@Builder.Default
	String readyNote = "";
	/** The bot's own line about the member's progress on the requirement; empty for none. */
	@Builder.Default
	String stats = "";
	/** Null when the member is not ready. */
	String buttonLabel;
	/** The rank up channel to open when the bot cannot take the request; null when the clan config has no link. */
	String fallbackUrl;
	/** Where to ask, for the chat when the bot cannot take the request and there is no link to open. */
	@Builder.Default
	String fallbackLine = "";

	/** Empty for a rank without a next rank reached by points. */
	public static Optional<RankUp> of(MemberPanel panel, PanelSettings settings)
	{
		return RankBar.of(panel).map(bar -> of(bar.isReady(), panel.getNextRank(), settings));
	}

	private static RankUp of(boolean ready, MemberPanel.NextRank next, PanelSettings settings)
	{
		String channel = PanelText.trimmed(settings.getRankUpChannel());
		String requirement = PanelText.trimmed(next.getNote());
		String note = requirement(requirement, channel);
		String stats = note.isEmpty() ? "" : progressLine(next.getWiseOldMan());
		if (!ready)
		{
			return builder().stats(stats).barNote(note).build();
		}
		return builder().ready(true).stats(stats).readyNote(readyRequirement(requirement))
			.buttonLabel(ASK_STAFF).fallbackUrl(settings.getRankUpUrl()).fallbackLine(whereToAsk(channel) + ".").build();
	}

	private static String progressLine(MemberPanel.WiseOldMan progress)
	{
		return progress == null ? "" : PanelText.trimmed(progress.getLine());
	}

	private static String readyRequirement(String note)
	{
		return note.isEmpty() ? "" : asASentence(note) + " Ask staff once you meet it.";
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
		return channel.isEmpty() ? ASK_STAFF : "Ask staff in " + channel;
	}

	private static String asASentence(String note)
	{
		return note.matches(".*[.!?]$") ? note : note + ".";
	}
}
