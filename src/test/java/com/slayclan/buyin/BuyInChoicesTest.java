package com.slayclan.buyin;

import com.slayclan.activity.Account;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class BuyInChoicesTest
{
	private static final List<BuyInEvent> SWEATFEST = List.of(new BuyInEvent("100", "Sweatfest"));
	private static final List<BuyInEvent> RAID_RACE = List.of(new BuyInEvent("90", "Raid Race"));
	private static final OpenEvents BUY_INS_OPEN = new OpenEvents(SWEATFEST, List.of(), List.of());
	private static final OpenEvents BOTH_OPEN = new OpenEvents(SWEATFEST, RAID_RACE, List.of());
	private static final OpenEvents RAID_RACE_ENDED = new OpenEvents(SWEATFEST, List.of(), RAID_RACE);

	@Test
	public void aClanMembersBuyInOffersOneChoicePerEvent()
	{
		List<BuyInChoice> choices = BuyInChoices.of(gpFrom("Muse", false), BUY_INS_OPEN);

		assertEquals(List.of("Sweatfest"), labels(choices));
	}

	@Test
	public void staffPassingGpOnOfferTheirHeldBuyInsAndTheirOwnBuyInPerEvent()
	{
		List<BuyInChoice> choices = BuyInChoices.of(gpFrom("Woo", true), BUY_INS_OPEN);

		assertEquals(List.of("Buy-ins Woo was holding: Sweatfest", "Woo's own buy-in: Sweatfest"), labels(choices));
	}

	@Test
	public void theHeldBuyInsChoiceIsSentAsBuyInsPassedOn()
	{
		BuyInChoice held = BuyInChoices.of(gpFrom("Woo", true), BUY_INS_OPEN).get(0);

		assertEquals(BuyInChoice.Kind.PASSED_ON, held.getKind());
	}

	@Test
	public void gpGivenAwayOffersOneChoicePerEventWithAnOpenPayoutListAndNoEventTakingBuyIns()
	{
		List<BuyInChoice> choices = BuyInChoices.of(gpTo("Muse"), BOTH_OPEN);

		assertEquals(List.of("Raid Race"), labels(choices));
	}

	@Test
	public void gpGivenAwayIsSentAsAPayout()
	{
		BuyInChoice payout = BuyInChoices.of(gpTo("Muse"), BOTH_OPEN).get(0);

		assertEquals(BuyInChoice.Kind.PAYOUT, payout.getKind());
	}

	@Test
	public void gpGivenAwayWhileNoPayoutListIsOpenOffersNothing()
	{
		assertEquals(List.of(), BuyInChoices.of(gpTo("Muse"), BUY_INS_OPEN));
	}

	@Test
	public void gpFromStaffAlsoOffersTheBuyInsTheyWereHoldingForAnEndedEventWhosePayoutsAreNotConfirmed()
	{
		List<BuyInChoice> choices = BuyInChoices.of(gpFrom("Woo", true), RAID_RACE_ENDED);

		assertEquals(List.of("Buy-ins Woo was holding: Sweatfest", "Woo's own buy-in: Sweatfest", "Buy-ins Woo was holding: Raid Race"), labels(choices));
	}

	@Test
	public void gpFromStaffIsNeverOfferedAnEventOnlyBecauseStaffPayItOut()
	{
		List<BuyInChoice> choices = BuyInChoices.of(gpFrom("Woo", true), BOTH_OPEN);

		assertEquals(List.of("Buy-ins Woo was holding: Sweatfest", "Woo's own buy-in: Sweatfest"), labels(choices));
	}

	@Test
	public void gpGivenAwayIsNeverOfferedAsBuyInsPassedOn()
	{
		assertEquals(List.of(), BuyInChoices.of(gpTo("Muse"), RAID_RACE_ENDED));
	}

	@Test
	public void gpFromAMemberWhoHoldsNoBuyInsNeverOffersAnEventWhoseBuyInListIsClosed()
	{
		List<BuyInChoice> choices = BuyInChoices.of(gpFrom("Muse", false), RAID_RACE_ENDED);

		assertEquals(List.of("Sweatfest"), labels(choices));
	}

	private static BuyInTrade gpFrom(String partner, boolean partnerHoldsBuyIns)
	{
		return new BuyInTrade(new CompletedTrade(partner, 100_000_000), partnerHoldsBuyIns, new Account("Xalchs", 7L));
	}

	private static BuyInTrade gpTo(String partner)
	{
		return new BuyInTrade(CompletedTrade.givenTo(partner, 100_000_000), false, new Account("Xalchs", 7L));
	}

	private static List<String> labels(List<BuyInChoice> choices)
	{
		return choices.stream().map(BuyInChoice::getLabel).collect(Collectors.toList());
	}
}
