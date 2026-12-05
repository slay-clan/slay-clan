package com.slayclan.buyin;

import java.util.ArrayList;
import java.util.List;

/**
 * Staff who pass on the buy-ins they collected look like any member paying in, so a partner with a buy-in rank
 * gets both readings per event and the receiver picks the one that happened.
 */
public final class BuyInChoices
{
	private BuyInChoices()
	{
	}

	public static List<BuyInChoice> of(String partner, boolean partnerHoldsBuyIns, List<BuyInEvent> events)
	{
		List<BuyInChoice> choices = new ArrayList<>();
		for (BuyInEvent event : events)
		{
			if (partnerHoldsBuyIns)
			{
				choices.add(new BuyInChoice(event, BuyInChoice.Kind.PASSED_ON, "Buy-ins " + partner + " was holding: " + event.getTitle()));
				choices.add(new BuyInChoice(event, BuyInChoice.Kind.BUY_IN, partner + "'s own buy-in: " + event.getTitle()));
			}
			else
			{
				choices.add(new BuyInChoice(event, BuyInChoice.Kind.BUY_IN, event.getTitle()));
			}
		}
		return List.copyOf(choices);
	}
}
