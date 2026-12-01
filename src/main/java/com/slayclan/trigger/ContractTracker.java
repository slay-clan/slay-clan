package com.slayclan.trigger;

import com.slayclan.task.Names;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/**
 * Yama contracts are handed to Yama inside his instance and consumed when the fight starts. The game's own
 * "Contract of X, fulfilled." line is the primary signal. As a fallback, a contract that disappears and is
 * followed by a Yama kill counts as fulfilled, unless the player died or left the instance in between. The
 * Judge of Yama phase moves the player within the same instance, so it does not reset anything.
 * Contracts are never refunded on death, only some are dropped again after a win.
 */
@Slf4j
public class ContractTracker
{
	// 60 minutes, a safety net for contracts that leave the inventory without being used
	static final int MAX_FIGHT_TICKS = 6000;
	private static final int INSTANCE_ENTRY_TICKS = 5;
	private static final String CONTRACT_PREFIX = "Contract of ";
	private static final String YAMA_KILL = Triggers.kill("Yama");

	private Map<String, Integer> heldContracts;
	private String consumedContract;
	private int consumedTick;
	private String reportedByFallback;

	public void onInventory(Collection<String> itemNames, int tick)
	{
		Map<String, Integer> counts = new HashMap<>();
		itemNames.forEach(name -> counts.merge(name, 1, Integer::sum));
		onInventory(counts, tick);
	}

	public void onInventory(Map<String, Integer> itemCounts, int tick)
	{
		Map<String, Integer> contracts = new HashMap<>();
		itemCounts.forEach((name, count) ->
		{
			if (name.startsWith(CONTRACT_PREFIX))
			{
				contracts.put(name, count);
			}
		});
		if (heldContracts != null)
		{
			for (Map.Entry<String, Integer> held : heldContracts.entrySet())
			{
				if (contracts.getOrDefault(held.getKey(), 0) < held.getValue())
				{
					log.info("{} left the inventory, counting the next Yama kill within {} ticks", held.getKey(), MAX_FIGHT_TICKS);
					consumedContract = held.getKey();
					consumedTick = tick;
					reportedByFallback = null;
				}
			}
		}
		heldContracts = contracts;
	}

	/**
	 * Called every tick. A short grace period after the contract is used covers any move into the instance.
	 */
	public void onInstanceState(boolean inInstance, int tick)
	{
		if (consumedContract != null && !inInstance && tick - consumedTick >= INSTANCE_ENTRY_TICKS)
		{
			log.info("Forgetting {}: left the instance", consumedContract);
			consumedContract = null;
		}
	}

	public void onDeath()
	{
		if (consumedContract != null)
		{
			log.info("Forgetting {}: player died", consumedContract);
		}
		consumedContract = null;
	}

	public Optional<String> onKill(String killTrigger, int tick)
	{
		if (noFreshYamaContractConsumed(killTrigger, tick))
		{
			return Optional.empty();
		}
		String contract = consumedContract;
		consumedContract = null;
		log.info("{} fulfilled", contract);
		reportedByFallback = Triggers.contract(contract);
		return Optional.of(reportedByFallback);
	}

	/**
	 * Reports a contract the game confirmed, once per consumed contract: if the Yama kill already reported it,
	 * the confirmation that arrives after it is swallowed.
	 */
	public Optional<String> onFulfilled(String contractTrigger, int tick)
	{
		if (reportedByFallback != null && Names.matches(reportedByFallback, contractTrigger))
		{
			reportedByFallback = null;
			return Optional.empty();
		}
		if (consumedContract != null && Names.matches(Triggers.contract(consumedContract), contractTrigger))
		{
			consumedContract = null;
		}
		return Optional.of(contractTrigger);
	}

	private boolean noFreshYamaContractConsumed(String killTrigger, int tick)
	{
		return consumedContract == null || !YAMA_KILL.equals(killTrigger) || tick - consumedTick > MAX_FIGHT_TICKS;
	}
}
