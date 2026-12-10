package com.slayclan.buyin;

import java.util.List;
import lombok.Value;

/** No choices means no event takes buy-ins right now, and the trade can only be dismissed or left waiting. */
@Value
public class BuyInQuestion
{
	UnansweredTrade trade;
	List<BuyInChoice> choices;
}
