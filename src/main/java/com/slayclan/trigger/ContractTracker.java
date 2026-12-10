package com.slayclan.trigger;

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
	private boolean fallbackReportAwaitsTheGamesLine;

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
					fallbackReportAwaitsTheGamesLine = false;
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
		fallbackReportAwaitsTheGamesLine = true;
		return Optional.of(Triggers.contract(contract));
	}

	/**
	 * Reports a contract the game confirmed, once per consumed contract. Whichever comes first settles the fight:
	 * a confirmation after the Yama kill already reported a contract is swallowed, whatever contract it names,
	 * and a confirmation before the kill means the kill posts no contract.
	 */
	public Optional<String> onFulfilled(String contractTrigger)
	{
		if (fallbackReportAwaitsTheGamesLine)
		{
			fallbackReportAwaitsTheGamesLine = false;
			return Optional.empty();
		}
		consumedContract = null;
		return Optional.of(contractTrigger);
	}

	private boolean noFreshYamaContractConsumed(String killTrigger, int tick)
	{
		return consumedContract == null || !YAMA_KILL.equals(killTrigger) || tick - consumedTick > MAX_FIGHT_TICKS;
	}
}
