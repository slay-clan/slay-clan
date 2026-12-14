package com.slayclan.buyin;

import java.util.List;
import lombok.Value;

/**
 * What the bot is collecting or paying out right now: the events whose buy-in list is open, the ended events
 * whose payout list staff approved and that still has payouts to make, and the ended events staff may still pass
 * the buy-ins they hold on for, which starts before the payout list is approved.
 */
@Value
public class OpenEvents
{
	public static final OpenEvents NONE = new OpenEvents(List.of(), List.of(), List.of());

	List<BuyInEvent> buyIns;
	List<BuyInEvent> payouts;
	List<BuyInEvent> passOn;
}
