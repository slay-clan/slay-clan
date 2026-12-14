package com.slayclan.panel;

import com.slayclan.config.RemoteConfig;
import com.slayclan.discord.PendingPost;
import com.slayclan.notsent.NotSentPost;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.OptionalLong;
import lombok.Builder;
import lombok.Value;

/** Everything the panel is drawn from: the bot's answer, the clan config, what the game says and what the plugin still holds. */
@Value
@Builder
public class PanelSources
{
	MemberPanel member;
	/** Null while it has not loaded. */
	RemoteConfig clanConfig;
	/** Null while logged out. */
	String loggedInName;
	@Builder.Default
	GameProgress game = GameProgress.UNKNOWN;
	@Builder.Default
	List<PendingPost> keptPosts = List.of();
	/** Until the plugin sends its kept posts again, empty when that is not known. */
	@Builder.Default
	OptionalLong secondsUntilRetry = OptionalLong.empty();
	/** Newest first. */
	@Builder.Default
	List<NotSentPost> notSent = List.of();
	Instant now;
	@Builder.Default
	ZoneId zone = ZoneId.systemDefault();
	/** The member's own setting, which only hides the row on this computer. */
	@Builder.Default
	boolean showClanRanking = true;
	/** False when the kept posts could not be read, so the panel can say something is missing. */
	@Builder.Default
	boolean keptPostsRead = true;
	/** Where the member's own rank-up request is, from what this client sent and what the bot says. */
	@Builder.Default
	RankUp.Progress rankUpProgress = RankUp.Progress.ASK;
	/** False when the bot's latest answer could not be had, so what is shown is from an earlier one. */
	@Builder.Default
	boolean botReached = true;
}
