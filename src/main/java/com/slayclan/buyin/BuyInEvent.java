package com.slayclan.buyin;

import lombok.Value;

/** An event the bot collects buy-ins for; the id is the bot's and goes back with the post. */
@Value
public class BuyInEvent
{
	String id;
	String title;
}
