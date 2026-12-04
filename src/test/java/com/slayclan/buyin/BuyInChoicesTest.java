package com.slayclan.buyin;

import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class BuyInChoicesTest
{
	private static final List<BuyInEvent> SWEATFEST = List.of(new BuyInEvent("100", "Sweatfest"));

	@Test
	public void aClanMembersBuyInOffersOneChoicePerEvent()
	{
		List<BuyInChoice> choices = BuyInChoices.of("Muse", false, SWEATFEST);

		assertEquals(List.of("Sweatfest"), labels(choices));
	}

	@Test
	public void staffPassingGpOnOfferTheirHeldBuyInsAndTheirOwnBuyInPerEvent()
	{
		List<BuyInChoice> choices = BuyInChoices.of("Woo", true, SWEATFEST);

		assertEquals(List.of("Buy-ins Woo was holding: Sweatfest", "Woo's own buy-in: Sweatfest"), labels(choices));
	}

	@Test
	public void theHeldBuyInsChoiceIsSentAsBuyInsPassedOn()
	{
		BuyInChoice held = BuyInChoices.of("Woo", true, SWEATFEST).get(0);

		assertEquals(BuyInChoice.Kind.PASSED_ON, held.getKind());
	}

	private static List<String> labels(List<BuyInChoice> choices)
	{
		return choices.stream().map(BuyInChoice::getLabel).collect(Collectors.toList());
	}
}
