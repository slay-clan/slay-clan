package com.slayclan.buyin;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Value;

/** No choices means no event takes buy-ins right now, and the trade can only be dismissed or left waiting. */
@Value
@AllArgsConstructor
public class BuyInQuestion
{
	private static final String CLAN_CASH = "clan cash";

	UnansweredTrade trade;
	List<BuyInChoice> choices;
	/** True when the question is whether gp given away was clan cash, which no event is part of. */
	boolean aboutClanCash;

	public BuyInQuestion(UnansweredTrade trade, List<BuyInChoice> choices)
	{
		this(trade, choices, false);
	}

	public static BuyInQuestion aboutClanCash(UnansweredTrade given)
	{
		return new BuyInQuestion(given, List.of(BuyInChoices.clanCashTo(given.getTrade())), true);
	}

	public String subject()
	{
		return aboutClanCash ? CLAN_CASH : trade.getTrade().getTrade().mayBe();
	}

	/** True for a buy-in or payout question that names no event, though it may still offer clan cash. */
	public boolean offersNoEvent()
	{
		return !aboutClanCash && choices.stream().allMatch(BuyInChoice::isClanCash);
	}

	public String asked()
	{
		return trade.getTrade().getTrade().summary() + ". Was this " + (aboutClanCash ? CLAN_CASH : "a " + subject()) + "?";
	}

	public String noLabel()
	{
		return aboutClanCash ? "Not " + CLAN_CASH : "No, not a " + subject();
	}
}
