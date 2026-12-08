package com.slayclan.buyin;

import java.util.List;

/** Where unanswered trades wait between sessions, so a restart does not lose them. */
public interface TradeMemory
{
	List<UnansweredTrade> restore();

	/** Replaces the kept trades of that one account; the other accounts' trades are left as stored. */
	void keep(long accountHash, List<UnansweredTrade> trades);
}
