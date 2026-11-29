package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class InitialismTest
{
	@Test
	public void aRankNamedAfterAnEventKindIsRecognisedByItsInitials()
	{
		assertTrue(Initialism.spells("Boss of the Week", "botw"));
		assertTrue(Initialism.spells("Skill of the Week", "SOTW"));
		assertFalse(Initialism.spells("Skill of the Week", "botw"));
		assertFalse(Initialism.spells("Hero", "botw"));
		assertFalse(Initialism.spells("", ""));
		assertFalse(Initialism.spells(null, "botw"));
	}

	@Test
	public void theEventKindIsTakenOutOfACompetitionTitle()
	{
		assertEquals("Nex", Initialism.without("BOTW - Nex", "botw"));
		assertEquals("Farming", Initialism.without("Farming SOTW", "sotw"));
		assertEquals("The Fractured Archive", Initialism.without("Raid of the Month: The Fractured Archive", "rotm"));
		assertEquals("Nex (week 48)", Initialism.without("Boss Of The Week Nex (week 48)", "botw"));
	}

	@Test
	public void aTitleThatDoesNotNameTheKindIsKeptWhole()
	{
		assertEquals("Sweatfest - PvM Bingo", Initialism.without("Sweatfest - PvM Bingo", "unique"));
		assertEquals("Nex week", Initialism.without("Nex week", "botw"));
		assertEquals("Robotwars", Initialism.without("Robotwars", "botw"));
	}

	@Test
	public void aTitleThatIsOnlyTheKindLeavesNoName()
	{
		assertEquals("", Initialism.without("BOTW", "botw"));
	}
}
