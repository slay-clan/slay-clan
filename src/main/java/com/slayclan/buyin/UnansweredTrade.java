package com.slayclan.buyin;

import java.time.Instant;
import java.util.List;
import lombok.Value;

@Value
public class UnansweredTrade
{
	BuyInTrade trade;
	List<BuyInChoice> choices;
	Instant at;
}
