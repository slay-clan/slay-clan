package com.slayclan.buyin;

import java.util.Optional;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

/** A choice sends the trade, No forgets it, and closing the question keeps it unanswered. */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BuyInAnswer
{
	public static final BuyInAnswer NO = new BuyInAnswer(null, false);
	public static final BuyInAnswer CLOSED = new BuyInAnswer(null, true);

	BuyInChoice choice;
	boolean closed;

	public static BuyInAnswer chose(BuyInChoice choice)
	{
		return new BuyInAnswer(choice, false);
	}

	public Optional<BuyInChoice> chosen()
	{
		return Optional.ofNullable(choice);
	}
}
