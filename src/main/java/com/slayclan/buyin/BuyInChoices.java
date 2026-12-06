package com.slayclan.buyin;

import java.util.ArrayList;
import java.util.List;

/**
 * Staff who pass on the buy-ins they collected look like any member paying in, so a partner with a buy-in rank
 * gets both readings per event and the receiver picks the one that happened. Buy-ins are still passed on after
 * an event ended, so that reading is also offered for the ended events the bot still takes it for. Gp the
 * member gave away can only be a payout.
 */
public final class BuyInChoices
{
	private BuyInChoices()
	{
	}

	public static List<BuyInChoice> of(BuyInTrade trade, OpenEvents events)
	{
		String partner = trade.getTrade().getPartner();
		if (trade.getTrade().isGivenAway())
		{
			return payouts(events.getPayouts());
		}
		List<BuyInChoice> choices = new ArrayList<>();
		for (BuyInEvent event : events.getBuyIns())
		{
			if (trade.isPartnerHoldsBuyIns())
			{
				choices.add(heldBy(partner, event));
				choices.add(new BuyInChoice(event, BuyInChoice.Kind.BUY_IN, partner + "'s own buy-in: " + event.getTitle()));
			}
			else
			{
				choices.add(new BuyInChoice(event, BuyInChoice.Kind.BUY_IN, event.getTitle()));
			}
		}
		if (trade.isPartnerHoldsBuyIns())
		{
			events.getPassOn().forEach(event -> choices.add(heldBy(partner, event)));
		}
		return List.copyOf(choices);
	}

	private static List<BuyInChoice> payouts(List<BuyInEvent> events)
	{
		List<BuyInChoice> choices = new ArrayList<>();
		events.forEach(event -> choices.add(new BuyInChoice(event, BuyInChoice.Kind.PAYOUT, event.getTitle())));
		return List.copyOf(choices);
	}

	private static BuyInChoice heldBy(String partner, BuyInEvent event)
	{
		return new BuyInChoice(event, BuyInChoice.Kind.PASSED_ON, "Buy-ins " + partner + " was holding: " + event.getTitle());
	}
}
