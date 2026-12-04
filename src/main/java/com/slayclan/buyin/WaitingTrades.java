package com.slayclan.buyin;

import java.util.List;
import lombok.Value;

/** The trades waiting for a buy-in answer, and why one of them could not be asked about or sent, or null. */
@Value
public class WaitingTrades
{
	public static final WaitingTrades NONE = new WaitingTrades(List.of(), null);

	List<UnansweredTrade> trades;
	String notice;
}
