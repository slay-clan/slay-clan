package com.slayclan.trigger;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class TriggersTest
{
	@Test
	public void everyTriggerTypeThePluginDetectsCountsAsDetectable()
	{
		for (String trigger : new String[]{"DROP", "CLOG", "LOOT", "PET_DUPLICATE", "DELVE", "EQUIP", "CLOG_COUNT", "HOLD",
			"XP:Slayer", "CONTRACT:*", "KILL:Zulrah", "CA:Just To Be Safe", "CA:#123", "RAID:Chambers of Xeric*"})
		{
			assertTrue(trigger, Triggers.isDetectable(trigger));
		}
	}

	@Test
	public void aTriggerWrittenInAnotherCaseOrWithSpacesAroundItIsStillDetectable()
	{
		assertTrue(Triggers.isDetectable("kill:zulrah"));
		assertTrue(Triggers.isDetectable(" clog "));
	}

	@Test
	public void severalTriggersCombinedAreDetectableWhenAnyOfThemIs()
	{
		assertTrue(Triggers.isDetectable("VOYAGE:Port Sarim|KILL:Zulrah"));
		assertFalse(Triggers.isDetectable("VOYAGE:Port Sarim|BOT"));
	}

	@Test
	public void aWildcardThatCoversADetectableTriggerIsDetectable()
	{
		assertTrue(Triggers.isDetectable("KILL*"));
		assertTrue(Triggers.isDetectable("CLOG*"));
		assertTrue(Triggers.isDetectable("*"));
		assertFalse(Triggers.isDetectable("VOYAGE*"));
	}

	@Test
	public void aTriggerTypeFromANewerPluginOrNoTriggerAtAllIsNotDetectable()
	{
		assertFalse(Triggers.isDetectable("VOYAGE:Port Sarim"));
		assertFalse(Triggers.isDetectable("BOT"));
		assertFalse(Triggers.isDetectable("CLOGGING"));
		assertFalse(Triggers.isDetectable(""));
		assertFalse(Triggers.isDetectable(null));
	}

	@Test
	public void aTaskWithoutATriggerHasNoAlternatives()
	{
		assertTrue(Triggers.alternatives(null).isEmpty());
	}
}
