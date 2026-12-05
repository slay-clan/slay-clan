package com.slayclan.trigger;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class TriggersTest
{
	@Test
	public void everyTriggerTypeThePluginDetectsCountsAsDetectable()
	{
		for (String trigger : new String[]{Triggers.DROP, Triggers.CLOG, Triggers.LOOT, Triggers.PET_DUPLICATE,
			Triggers.DELVE, Triggers.EQUIP, Triggers.CLOG_COUNT, Triggers.HOLD, Triggers.XP_PREFIX + "Slayer",
			Triggers.contract("*"), Triggers.kill("Zulrah"), Triggers.combatAchievement("Just To Be Safe"),
			Triggers.combatAchievementId(123), Triggers.raid("Chambers of Xeric*")})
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
	}

	@Test
	public void aWildcardThatCoversNoDetectableTriggerIsNotDetectable()
	{
		assertFalse(Triggers.isDetectable("VOYAGE*"));
	}

	@Test
	public void aTriggerTypeFromANewerPluginIsNotDetectable()
	{
		assertFalse(Triggers.isDetectable("VOYAGE:Port Sarim"));
		assertFalse(Triggers.isDetectable("BOT"));
		assertFalse(Triggers.isDetectable("CLOGGING"));
	}

	@Test
	public void aTaskWithoutATriggerIsNotDetectable()
	{
		assertFalse(Triggers.isDetectable(""));
		assertFalse(Triggers.isDetectable(null));
	}

	@Test
	public void aTaskWithoutATriggerHasNoAlternatives()
	{
		assertTrue(Triggers.alternatives(null).isEmpty());
	}
}
