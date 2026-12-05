package com.slayclan.buyin;

import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PostPayload;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** The plugin's posting rules as buy-ins see them, read again for every question and every answer. */
public interface BuyInPosting
{
	/** Empty while the member's settings or the world allow no post. */
	Optional<BotTarget> target();

	String whyNothingIsPosted();

	/** Sent once and never kept for retry: a buy-in that did not get through stays an unanswered trade. */
	CompletableFuture<BotReply> send(BotTarget target, PostPayload payload);
}
