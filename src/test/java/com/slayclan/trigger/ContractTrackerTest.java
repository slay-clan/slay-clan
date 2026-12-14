package com.slayclan.trigger;

import java.util.Map;
import java.util.Optional;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import org.junit.Test;

public class ContractTrackerTest
{
	private final ContractTracker tracker = new ContractTracker();

	@Test
	public void aContractHandedInBeforeAYamaKillIsPostedWithTheKill()
	{
		tracker.onInventory(Map.of("Contract of Oathplate Acquisition", 1, "Shark", 1), 100);
		tracker.onInventory(Map.of("Shark", 1), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Oathplate Acquisition"), tracker.onKill("KILL:Yama", 400));
	}

	@Test
	public void aSecondYamaKillDoesNotPostTheSameContractAgain()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onKill("KILL:Yama", 400);

		assertFalse(tracker.onKill("KILL:Yama", 900).isPresent());
	}

	@Test
	public void killingAnotherBossAfterHandingInAContractPostsNoContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);

		assertFalse(tracker.onKill("KILL:Zulrah", 200).isPresent());
	}

	@Test
	public void aYamaKillMoreThanAnHourAfterHandingInTheContractPostsNoContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);

		assertFalse(tracker.onKill("KILL:Yama", 110 + ContractTracker.MAX_FIGHT_TICKS + 1).isPresent());
	}

	@Test
	public void aFourteenMinuteYamaFightStillPostsTheContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 110 + 1400));
	}

	@Test
	public void dyingAfterHandingInAContractMeansTheNextYamaKillPostsNoContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onDeath();

		assertFalse(tracker.onKill("KILL:Yama", 300).isPresent());
	}

	@Test
	public void stayingInYamasInstanceUntilTheKillPostsTheContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onInstanceState(true, 116);
		tracker.onInstanceState(true, 200);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 300));
	}

	@Test
	public void leavingYamasInstanceAfterHandingInAContractMeansTheNextKillPostsNoContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onInstanceState(true, 116);
		tracker.onInstanceState(false, 150);
		tracker.onInstanceState(true, 151);

		assertFalse(tracker.onKill("KILL:Yama", 300).isPresent());
	}

	@Test
	public void enteringYamasInstanceRightAfterHandingInTheContractStillPostsItAtTheKill()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onInstanceState(false, 111);
		tracker.onInstanceState(true, 113);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 300));
	}

	@Test
	public void aYamaKillWithoutAHandedInContractPostsNoContract()
	{
		tracker.onInventory(Map.of("Shark", 1), 100);

		assertFalse(tracker.onKill("KILL:Yama", 200).isPresent());
	}

	@Test
	public void anEmptyInventoryRightAfterLoginIsNotTakenForAHandedInContract()
	{
		tracker.onInventory(Map.of(), 100);

		assertFalse(tracker.onKill("KILL:Yama", 200).isPresent());
	}

	@Test
	public void aFiftyMinuteYamaFightStillPostsTheContract()
	{
		tracker.onInventory(Map.of("Contract of Glyphic Attenuation", 1), 100);
		tracker.onInventory(Map.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"), tracker.onKill("KILL:Yama", 110 + 5000));
	}

	@Test
	public void handingInOneOfTwoIdenticalContractsPostsItAtTheKill()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 2), 100);
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 400));
	}

	@Test
	public void theGamesFulfilledLineBeforeTheKillPostsTheContractOnlyOnce()
	{
		tracker.onInventory(Map.of("Contract of Glyphic Attenuation", 1), 100);
		tracker.onInventory(Map.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"),
			tracker.onFulfilled("CONTRACT:Contract of Glyphic Attenuation"));
		assertFalse(tracker.onKill("KILL:Yama", 500).isPresent());
	}

	@Test
	public void theGamesFulfilledLineAfterTheKillDoesNotPostTheContractAgain()
	{
		tracker.onInventory(Map.of("Contract of Glyphic Attenuation", 1), 100);
		tracker.onInventory(Map.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"), tracker.onKill("KILL:Yama", 500));
		assertFalse(tracker.onFulfilled("CONTRACT:Contract of Glyphic Attenuation").isPresent());
	}

	@Test
	public void theGamesFulfilledLinePostsTheContractAlsoWhenItWasNeverSeenInTheInventory()
	{
		assertEquals(Optional.of("CONTRACT:Contract of Oathplate Acquisition"),
			tracker.onFulfilled("CONTRACT:Contract of Oathplate Acquisition"));
	}

	@Test
	public void theGamesFulfilledLineLongAfterTheKillDoesNotPostTheContractAgain()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onKill("KILL:Yama", 500);

		assertFalse(tracker.onFulfilled("CONTRACT:Contract of Shard Acquisition").isPresent());
	}

	@Test
	public void theGamesFulfilledLineForTheNextHandedInContractPostsItAgain()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onKill("KILL:Yama", 500);
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 900);
		tracker.onInventory(Map.of(), 910);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"),
			tracker.onFulfilled("CONTRACT:Contract of Shard Acquisition"));
	}

	@Test
	public void theGamesFulfilledLineForAnotherContractMeansTheHandedInOneIsNotPostedAgainAtTheKill()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onFulfilled("CONTRACT:Contract of Oathplate Acquisition");

		assertFalse(tracker.onKill("KILL:Yama", 400).isPresent());
	}

	@Test
	public void theGamesFulfilledLineAfterTheKillPostsNothingMoreAlsoWhenItNamesAnotherContract()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 100);
		tracker.onInventory(Map.of(), 110);
		tracker.onKill("KILL:Yama", 500);

		assertFalse(tracker.onFulfilled("CONTRACT:Contract of Oathplate Acquisition").isPresent());
	}
}
