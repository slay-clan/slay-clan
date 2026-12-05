package com.slayclan.buyin;

import java.time.Instant;
import lombok.Value;

@Value
public class UnansweredTrade
{
	BuyInTrade trade;
	/** When the trade was accepted, to the millisecond, so it reads the same after a restart. */
	Instant at;
}
