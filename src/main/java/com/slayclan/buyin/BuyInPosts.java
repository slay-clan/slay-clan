package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.activity.DeliveredSnapshots;
import com.slayclan.discord.MessageFormatter;
import com.slayclan.discord.PostKind;
import com.slayclan.discord.PostPayload;
import java.util.LinkedHashMap;
import java.util.Map;

/** The event goes by the bot's id, since two events may share a title. */
public final class BuyInPosts
{
	private static final int NONCE_LENGTH = 16;

	private BuyInPosts()
	{
	}

	public static PostPayload answer(UnansweredTrade unanswered, BuyInChoice choice)
	{
		return choice.isClanCash() ? clanCash(unanswered, choice.getKind()) : payload(unanswered, choice);
	}

	/** Clan cash belongs to no event, so the post names none. */
	public static PostPayload clanCash(UnansweredTrade given, BuyInChoice.Kind kind)
	{
		CompletedTrade trade = given.getTrade().getTrade();
		Account account = given.getTrade().getAccount();
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Member", trade.getPartner());
		fields.put("Gp", Long.toString(trade.getGp()));
		fields.put("Kind", kind.getName());
		PostPayload post = MessageFormatter.payload(PostKind.CLAN_CASH, account.getName(), fields, given.getAt());
		return account.stamp(post.withNonce(nonceOf(given)));
	}

	public static PostPayload payload(UnansweredTrade unanswered, BuyInChoice choice)
	{
		CompletedTrade trade = unanswered.getTrade().getTrade();
		Account account = unanswered.getTrade().getAccount();
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Member", trade.getPartner());
		fields.put("Gp", Long.toString(trade.getGp()));
		fields.put("Event", choice.getEvent().getId());
		fields.put("Kind", choice.getKind().getName());
		PostPayload post = MessageFormatter.payload(PostKind.BUY_IN, account.getName(), fields, unanswered.getAt());
		return account.stamp(post.withNonce(nonceOf(unanswered)));
	}

	/**
	 * The same for every answer to one trade. An answer whose reply was lost can then be given again, also after
	 * a restart, and the bot knows it already has the buy-in.
	 */
	static String nonceOf(UnansweredTrade unanswered)
	{
		BuyInTrade trade = unanswered.getTrade();
		String identity = String.join("|", Long.toString(trade.getAccount().getHash()), trade.getAccount().getName(),
			trade.getTrade().getPartner(), Long.toString(trade.getTrade().getGp()), Long.toString(unanswered.getAt().toEpochMilli()));
		return DeliveredSnapshots.fingerprint(identity).substring(0, NONCE_LENGTH);
	}
}
