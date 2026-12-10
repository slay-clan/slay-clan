package com.slayclan.activity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class ClogUnlockPairingTest
{
	private static final int ROOFTOP_GRACEFUL_HOOD = 11850;
	private static final int BRIMHAVEN_GRACEFUL_HOOD = 30000;
	private static final int NOTED_BRIMHAVEN_GRACEFUL_HOOD = 30001;
	private static final int FIRST_MEDALLION_FRAGMENT = 32388;
	private static final int SECOND_MEDALLION_FRAGMENT = 32395;
	private static final int BONES = 526;
	private static final int GRACEFUL_HOOD_OUTSIDE_THE_LOG = 30010;
	private static final int MOTHERLODE_PROSPECTOR_HELMET = 12013;
	private static final int VOLCANIC_PROSPECTOR_HELMET = 29472;
	private static final String ARRIVAL = "Clanmate at 18:00 with 141 slots";
	private static final Map<Integer, Integer> LISTED_UNDER_ANOTHER_ID = Map.of(
		NOTED_BRIMHAVEN_GRACEFUL_HOOD, BRIMHAVEN_GRACEFUL_HOOD,
		VOLCANIC_PROSPECTOR_HELMET, MOTHERLODE_PROSPECTOR_HELMET);
	private static final Map<Integer, String> NAMES = Map.of(
		ROOFTOP_GRACEFUL_HOOD, "Graceful hood",
		BRIMHAVEN_GRACEFUL_HOOD, "Graceful hood",
		NOTED_BRIMHAVEN_GRACEFUL_HOOD, "Graceful hood",
		FIRST_MEDALLION_FRAGMENT, "Medallion fragment",
		SECOND_MEDALLION_FRAGMENT, "Medallion fragment",
		BONES, "Bones",
		VOLCANIC_PROSPECTOR_HELMET, "Prospector helmet",
		GRACEFUL_HOOD_OUTSIDE_THE_LOG, "Graceful hood");

	private final List<ClogUnlock> posted = new ArrayList<>();
	private final List<String> arrivals = new ArrayList<>();
	private final ClogUnlockPairing<String> pairing = new ClogUnlockPairing<>(
		NAMES::get,
		ClogUnlockPairingTest::logIdOf,
		name -> name.equals("Graceful hood") ? ROOFTOP_GRACEFUL_HOOD : FIRST_MEDALLION_FRAGMENT,
		(unlock, arrival) ->
		{
			posted.add(unlock);
			arrivals.add(arrival);
		});

	@Test
	public void unlockOfAnItemReceivedJustBeforeIsPostedAtOnceWithThatItemsId()
	{
		pairing.onReceived(BRIMHAVEN_GRACEFUL_HOOD, 100);
		pairing.onUnlock("Graceful hood", 101, ARRIVAL);

		assertEquals(List.of(received("Graceful hood", BRIMHAVEN_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void unlockWaitsForAnItemThatArrivesAFewTicksLaterAndTakesItsId()
	{
		pairing.onUnlock("Medallion fragment", 100, ARRIVAL);
		pairing.onTick(101);
		pairing.onReceived(BONES, 102);
		assertEquals(List.of(), posted);

		pairing.onReceived(SECOND_MEDALLION_FRAGMENT, 102);

		assertEquals(List.of(received("Medallion fragment", SECOND_MEDALLION_FRAGMENT)), posted);
	}

	@Test
	public void unlockOfANotedDropTakesTheUnnotedItemsId()
	{
		pairing.onReceived(NOTED_BRIMHAVEN_GRACEFUL_HOOD, 100);
		pairing.onUnlock("Graceful hood", 100, ARRIVAL);

		assertEquals(List.of(received("Graceful hood", BRIMHAVEN_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void unlockOfALookAlikeTheGameCountsAsOneSlotTakesTheIdTheLogListsItUnder()
	{
		pairing.onReceived(VOLCANIC_PROSPECTOR_HELMET, 100);
		pairing.onUnlock("Prospector helmet", 100, ARRIVAL);

		assertEquals(List.of(received("Prospector helmet", MOTHERLODE_PROSPECTOR_HELMET)), posted);
	}

	@Test
	public void twoUnlocksOfTheSameNameReceivedTogetherEachTakeTheirOwnItem()
	{
		pairing.onReceived(FIRST_MEDALLION_FRAGMENT, 100);
		pairing.onReceived(SECOND_MEDALLION_FRAGMENT, 100);
		pairing.onUnlock("Medallion fragment", 100, ARRIVAL);
		pairing.onUnlock("Medallion fragment", 100, ARRIVAL);

		assertEquals(List.of(
			received("Medallion fragment", FIRST_MEDALLION_FRAGMENT),
			received("Medallion fragment", SECOND_MEDALLION_FRAGMENT)), posted);
	}

	@Test
	public void anItemReportedByTheLootAndByTheInventoryIsTakenForOnlyOneOfTwoSameNameUnlocks()
	{
		pairing.onReceived(BRIMHAVEN_GRACEFUL_HOOD, 100);
		pairing.onReceived(BRIMHAVEN_GRACEFUL_HOOD, 100);
		pairing.onUnlock("Graceful hood", 100, ARRIVAL);
		pairing.onUnlock("Graceful hood", 101, ARRIVAL);
		pairing.onTick(102 + ClogUnlockPairing.WINDOW_TICKS);

		assertEquals(List.of(received("Graceful hood", BRIMHAVEN_GRACEFUL_HOOD), guessed("Graceful hood", ROOFTOP_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void anItemReportedAgainByTheInventoryAfterItWasTakenIsNotTakenForTheNextSameNameUnlock()
	{
		pairing.onUnlock("Graceful hood", 100, ARRIVAL);
		pairing.onReceived(BRIMHAVEN_GRACEFUL_HOOD, 100);
		pairing.onReceived(BRIMHAVEN_GRACEFUL_HOOD, 101);
		pairing.onUnlock("Graceful hood", 101, ARRIVAL);
		pairing.onTick(102 + ClogUnlockPairing.WINDOW_TICKS);

		assertEquals(List.of(received("Graceful hood", BRIMHAVEN_GRACEFUL_HOOD), guessed("Graceful hood", ROOFTOP_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void unlockWithoutAMatchingItemWithinTheWindowIsPostedWithTheIdGuessedFromItsName()
	{
		pairing.onUnlock("Graceful hood", 100, ARRIVAL);
		pairing.onTick(100 + ClogUnlockPairing.WINDOW_TICKS);
		assertEquals(List.of(), posted);

		pairing.onTick(101 + ClogUnlockPairing.WINDOW_TICKS);

		assertEquals(List.of(guessed("Graceful hood", ROOFTOP_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void itemReceivedLongBeforeTheUnlockIsNotPairedWithIt()
	{
		pairing.onReceived(BRIMHAVEN_GRACEFUL_HOOD, 100);
		pairing.onTick(101 + ClogUnlockPairing.WINDOW_TICKS);
		pairing.onUnlock("Graceful hood", 101 + ClogUnlockPairing.WINDOW_TICKS, ARRIVAL);
		pairing.onTick(102 + 2 * ClogUnlockPairing.WINDOW_TICKS);

		assertEquals(List.of(guessed("Graceful hood", ROOFTOP_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void sameNameItemThatIsNoLogEntryIsNotTakenForTheUnlockWhicheverArrivesFirst()
	{
		pairing.onReceived(GRACEFUL_HOOD_OUTSIDE_THE_LOG, 100);
		pairing.onUnlock("Graceful hood", 100, ARRIVAL);
		pairing.onReceived(GRACEFUL_HOOD_OUTSIDE_THE_LOG, 101);
		pairing.onTick(101 + ClogUnlockPairing.WINDOW_TICKS);

		assertEquals(List.of(guessed("Graceful hood", ROOFTOP_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void unlockStillWaitingWhenTheSessionEndsIsPostedWithTheGuessedIdRightAway()
	{
		pairing.onUnlock("Graceful hood", 100, ARRIVAL);

		pairing.flush();

		assertEquals(List.of(guessed("Graceful hood", ROOFTOP_GRACEFUL_HOOD)), posted);
	}

	@Test
	public void unlocksPostedLateGoOutWithWhatWasTrueWhenEachLineArrived()
	{
		pairing.onUnlock("Medallion fragment", 100, "first line");
		pairing.onUnlock("Bones", 100, "second line");
		pairing.onUnlock("Graceful hood", 101, "third line");

		pairing.onReceived(SECOND_MEDALLION_FRAGMENT, 101);
		pairing.onTick(101 + ClogUnlockPairing.WINDOW_TICKS);
		pairing.flush();

		assertEquals(List.of("first line", "second line", "third line"), arrivals);
	}

	private static OptionalInt logIdOf(int itemId)
	{
		return itemId == GRACEFUL_HOOD_OUTSIDE_THE_LOG
			? OptionalInt.empty()
			: OptionalInt.of(LISTED_UNDER_ANOTHER_ID.getOrDefault(itemId, itemId));
	}

	private static ClogUnlock received(String name, int id)
	{
		return new ClogUnlock(name, id, ClogUnlock.IdSource.RECEIVED);
	}

	private static ClogUnlock guessed(String name, int id)
	{
		return new ClogUnlock(name, id, ClogUnlock.IdSource.NAME);
	}
}
