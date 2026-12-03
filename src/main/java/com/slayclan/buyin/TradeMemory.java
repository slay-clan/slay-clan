package com.slayclan.buyin;

import java.util.List;

/** Where unanswered trades wait between sessions, so a restart does not lose them. */
public interface TradeMemory
{
	List<UnansweredTrade> restore();

	void keep(List<UnansweredTrade> trades);
}
