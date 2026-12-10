package com.slayclan.buyin;

public final class BuyInCheck
{
	private BuyInCheck()
	{
	}

	public static boolean asks(BuyInSettings settings, TradeRanks ranks, long gp)
	{
		return isTradeWithClanMember(ranks) && settings.logsBuyIns(ranks.getOwn()) && isEnoughGp(settings, gp);
	}

	public static boolean partnerHoldsBuyIns(BuyInSettings settings, TradeRanks ranks)
	{
		return isTradeWithClanMember(ranks) && settings.logsBuyIns(ranks.getPartner());
	}

	// A trade where the member only gave items or gp away pays no buy-in, whatever the minimum
	private static boolean isEnoughGp(BuyInSettings settings, long gp)
	{
		return gp > 0 && gp >= settings.getMinimum();
	}

	private static boolean isTradeWithClanMember(TradeRanks ranks)
	{
		return ranks.getPartner() != null;
	}
}
