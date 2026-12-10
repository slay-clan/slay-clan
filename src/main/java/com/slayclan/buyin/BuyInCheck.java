package com.slayclan.buyin;

public final class BuyInCheck
{
	private BuyInCheck()
	{
	}

	public static boolean asks(BuyInSettings settings, TradeRanks ranks, CompletedTrade trade)
	{
		return isTradeWithClanMember(ranks) && settings.logsBuyIns(ranks.getOwn()) && isEnoughGp(settings, trade);
	}

	public static boolean partnerHoldsBuyIns(BuyInSettings settings, TradeRanks ranks)
	{
		return isTradeWithClanMember(ranks) && settings.logsBuyIns(ranks.getPartner());
	}

	/**
	 * A trade that moved no gp is neither a buy-in nor a payout, whatever the minimum. The minimum keeps everyday
	 * trades from being asked about as buy-ins. Gp given away has none, since that question only comes while staff
	 * have approved a payout list, and a prize may be split into small trades.
	 */
	private static boolean isEnoughGp(BuyInSettings settings, CompletedTrade trade)
	{
		if (trade.isGivenAway())
		{
			return trade.getGp() > 0;
		}
		return isBuyInSized(settings, trade.getGp());
	}

	private static boolean isBuyInSized(BuyInSettings settings, long gp)
	{
		return gp > 0 && gp >= settings.getMinimum();
	}

	private static boolean isTradeWithClanMember(TradeRanks ranks)
	{
		return ranks.getPartner() != null;
	}
}
