package com.slayclan.buyin;

import lombok.Getter;
import lombok.Value;

@Value
public class BuyInChoice
{
	public enum Kind
	{
		BUY_IN("buy-in"),
		PASSED_ON("passed-on"),
		PAYOUT("payout"),
		PAID_OUT("paid-out");

		@Getter
		private final String name;

		Kind(String name)
		{
			this.name = name;
		}
	}

	BuyInEvent event;
	Kind kind;
	String label;

	public boolean isClanCash()
	{
		return event == null;
	}
}
