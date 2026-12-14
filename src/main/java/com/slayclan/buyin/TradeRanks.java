package com.slayclan.buyin;

import lombok.Value;

/** The clan rank titles of both sides of a trade; null for a side that is not a member of the clan. */
@Value
public class TradeRanks
{
	String own;
	String partner;
}
