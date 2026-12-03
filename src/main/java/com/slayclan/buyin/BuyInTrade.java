package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.BotTarget;
import lombok.Value;

/**
 * A trade worth asking about, with what was read on the client thread when it completed, so an answer given
 * much later still goes to the same bot under the same account.
 */
@Value
public class BuyInTrade
{
	CompletedTrade trade;
	boolean partnerHoldsBuyIns;
	Account account;
	BotTarget target;
}
