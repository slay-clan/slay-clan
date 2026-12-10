package com.slayclan.buyin;

import com.slayclan.panel.Numbers;
import lombok.Value;

/** A trade the player accepted: who with, and the coins and platinum tokens the player received in gp. */
@Value
public class CompletedTrade
{
	String partner;
	long gp;

	public String gaveYou()
	{
		return partner + " gave you " + Numbers.compact(gp);
	}
}
