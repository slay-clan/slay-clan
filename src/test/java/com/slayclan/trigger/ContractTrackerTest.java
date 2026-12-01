package com.slayclan.trigger;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import org.junit.Test;

public class ContractTrackerTest
{
	private final ContractTracker tracker = new ContractTracker();

	@Test
	public void reportsContractConsumedBeforeYamaKill()
	{
		tracker.onInventory(Set.of("Contract of Oathplate Acquisition", "Shark"), 100);
		tracker.onInventory(Set.of("Shark"), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Oathplate Acquisition"), tracker.onKill("KILL:Yama", 400));
	}

	@Test
	public void reportsContractOnlyOnce()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onKill("KILL:Yama", 400);

		assertFalse(tracker.onKill("KILL:Yama", 900).isPresent());
	}

	@Test
	public void ignoresKillOfOtherBoss()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);

		assertFalse(tracker.onKill("KILL:Zulrah", 200).isPresent());
	}

	@Test
	public void ignoresYamaKillLongAfterContractWasUsed()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);

		assertFalse(tracker.onKill("KILL:Yama", 110 + ContractTracker.MAX_FIGHT_TICKS + 1).isPresent());
	}

	@Test
	public void countsLongFightWithinLimit()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 110 + 1400));
	}

	@Test
	public void forgetsContractWhenPlayerDies()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onDeath();

		assertFalse(tracker.onKill("KILL:Yama", 300).isPresent());
	}

	@Test
	public void keepsContractWhileInsideTheInstance()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onInstanceState(true, 116);
		tracker.onInstanceState(true, 200);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 300));
	}

	@Test
	public void forgetsContractWhenLeavingTheInstance()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onInstanceState(true, 116);
		tracker.onInstanceState(false, 150);
		tracker.onInstanceState(true, 151);

		assertFalse(tracker.onKill("KILL:Yama", 300).isPresent());
	}

	@Test
	public void allowsMovingIntoTheInstanceRightAfterUsingTheContract()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onInstanceState(false, 111);
		tracker.onInstanceState(true, 113);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 300));
	}

	@Test
	public void ignoresYamaKillWithoutContract()
	{
		tracker.onInventory(Set.of("Shark"), 100);

		assertFalse(tracker.onKill("KILL:Yama", 200).isPresent());
	}

	@Test
	public void firstInventorySnapshotDoesNotCountAsConsumption()
	{
		tracker.onInventory(Set.of(), 100);

		assertFalse(tracker.onKill("KILL:Yama", 200).isPresent());
	}

	@Test
	public void countsSlowFightOfFiftyMinutes()
	{
		tracker.onInventory(Set.of("Contract of Glyphic Attenuation"), 100);
		tracker.onInventory(Set.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"), tracker.onKill("KILL:Yama", 110 + 5000));
	}

	@Test
	public void reportsTheUsedContractWhenCarryingTwoIdenticalOnes()
	{
		tracker.onInventory(List.of("Contract of Shard Acquisition", "Contract of Shard Acquisition"), 100);
		tracker.onInventory(List.of("Contract of Shard Acquisition"), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 400));
	}

	@Test
	public void fulfilledLineBeforeSuccessCountReportsOnceOnly()
	{
		tracker.onInventory(Set.of("Contract of Glyphic Attenuation"), 100);
		tracker.onInventory(Set.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"),
			tracker.onFulfilled("CONTRACT:Contract of Glyphic Attenuation", 500));
		assertFalse(tracker.onKill("KILL:Yama", 500).isPresent());
	}

	@Test
	public void fulfilledLineAfterSuccessCountDoesNotReportAgain()
	{
		tracker.onInventory(Set.of("Contract of Glyphic Attenuation"), 100);
		tracker.onInventory(Set.of(), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"), tracker.onKill("KILL:Yama", 500));
		assertFalse(tracker.onFulfilled("CONTRACT:Contract of Glyphic Attenuation", 501).isPresent());
	}

	@Test
	public void fulfilledLineWithoutSeenInventoryChangeStillReports()
	{
		assertEquals(Optional.of("CONTRACT:Contract of Oathplate Acquisition"),
			tracker.onFulfilled("CONTRACT:Contract of Oathplate Acquisition", 500));
	}

	@Test
	public void fulfilledLineHoursAfterFallbackKillIsStillTheSameFight()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onKill("KILL:Yama", 500);

		assertFalse(tracker.onFulfilled("CONTRACT:Contract of Shard Acquisition", 50000).isPresent());
	}

	@Test
	public void fulfilledLineAfterNewConsumptionReportsAgain()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onKill("KILL:Yama", 500);
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 900);
		tracker.onInventory(Set.of(), 910);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"),
			tracker.onFulfilled("CONTRACT:Contract of Shard Acquisition", 1200));
	}

	@Test
	public void fulfilledLineOfAnotherContractKeepsTheConsumedOneForTheFallback()
	{
		tracker.onInventory(Set.of("Contract of Shard Acquisition"), 100);
		tracker.onInventory(Set.of(), 110);
		tracker.onFulfilled("CONTRACT:Contract of Oathplate Acquisition", 300);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 400));
	}

	@Test
	public void reportsTheUsedContractFromANotedStack()
	{
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 2), 100);
		tracker.onInventory(Map.of("Contract of Shard Acquisition", 1), 110);

		assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"), tracker.onKill("KILL:Yama", 400));
	}
}
