package com.slayclan.buyin;

import com.slayclan.discord.MessageFormatter;
import com.slayclan.discord.PostKind;
import com.slayclan.discord.PostPayload;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** The event goes by the bot's id, since two events may share a title. */
public final class BuyInPosts
{
	private BuyInPosts()
	{
	}

	public static PostPayload payload(String account, CompletedTrade trade, BuyInChoice choice, Instant at)
	{
		Map<String, String> fields = new LinkedHashMap<>();
		fields.put("Member", trade.getPartner());
		fields.put("Gp", Long.toString(trade.getGp()));
		fields.put("Event", choice.getEvent().getId());
		fields.put("Kind", choice.getKind().getName());
		return MessageFormatter.payload(PostKind.BUY_IN, account, fields, at);
	}
}
