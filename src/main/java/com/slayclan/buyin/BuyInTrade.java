package com.slayclan.buyin;

import com.slayclan.activity.Account;
import lombok.Value;

/**
 * A trade worth asking about, with what was read on the client thread when it completed, so an answer given
 * much later still goes under the same account. Where it goes is decided when it is answered.
 */
@Value
public class BuyInTrade
{
	CompletedTrade trade;
	boolean partnerHoldsBuyIns;
	Account account;
}
