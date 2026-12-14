package com.slayclan.panel;

import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class InitialismTest
{
	@Test
	public void aRankNamedAfterAnEventKindIsRecognisedByItsInitials()
	{
		assertTrue(Initialism.of("botw").isSpelledBy(Words.in("Boss of the Week")));
		assertTrue(Initialism.of("SOTW").isSpelledBy(Words.in("Skill of the Week")));
	}

	@Test
	public void aRankNamedAfterAnotherKindOrNoKindIsNotRecognised()
	{
		assertFalse(Initialism.of("botw").isSpelledBy(Words.in("Skill of the Week")));
		assertFalse(Initialism.of("botw").isSpelledBy(Words.in("Hero")));
	}

	@Test
	public void anEmptyKindOrRankNameIsNeverRecognised()
	{
		assertFalse(Initialism.of("").isSpelledBy(Words.in("")));
		assertFalse(Initialism.of("botw").isSpelledBy(Words.in(null)));
	}

	@Test
	public void theEventKindIsTakenOutOfACompetitionTitle()
	{
		assertEquals(List.of("Nex", "Farming", "The Fractured Archive", "Nex (week 48)"), List.of(
			without("BOTW - Nex", "botw"),
			without("Farming SOTW", "sotw"),
			without("Raid of the Month: The Fractured Archive", "rotm"),
			without("Boss Of The Week Nex (week 48)", "botw")));
	}

	@Test
	public void aTitleThatDoesNotNameTheKindIsKeptWhole()
	{
		assertEquals("Sweatfest - PvM Bingo", without("Sweatfest - PvM Bingo", "unique"));
		assertEquals("Nex week", without("Nex week", "botw"));
		assertEquals("Robotwars", without("Robotwars", "botw"));
	}

	@Test
	public void aTitleThatIsOnlyTheKindLeavesNoName()
	{
		assertEquals("", without("BOTW", "botw"));
	}

	private static String without(String title, String kind)
	{
		return Initialism.of(kind).takenOutOf(Words.in(title)).orElse(title);
	}
}
