package com.slayclan.buyin;

import com.slayclan.panel.Numbers;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * A trade the player accepted: who with, and the coins and platinum tokens that changed hands in gp, after the
 * gp that went the other way is taken off.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CompletedTrade
{
	String partner;
	long gp;
	/** True when the player gave the gp to the partner, false when the partner gave it to the player. */
	boolean givenAway;

	public CompletedTrade(String partner, long gp)
	{
		this(partner, gp, false);
	}

	public static CompletedTrade givenTo(String partner, long gp)
	{
		return new CompletedTrade(partner, gp, true);
	}

	/** {@code netGp} is the gp the player received less the gp they gave, so below zero they gave gp away. */
	public static CompletedTrade ofNetGp(String partner, long netGp)
	{
		return new CompletedTrade(partner, Math.abs(netGp), netGp < 0);
	}

	public String summary()
	{
		String amount = Numbers.compact(gp);
		return givenAway ? "You gave " + partner + " " + amount : partner + " gave you " + amount;
	}

	/** What the member is asked whether the trade was. */
	public String mayBe()
	{
		return givenAway ? "payout" : "buy-in";
	}
}
