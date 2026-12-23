package com.slayclan.clan;

import java.util.Arrays;
import java.util.List;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanSettings;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import org.junit.Test;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ClanMemberLookupTest
{
	private static final String NON_BREAKING_SPACE = "\u00a0";

	private final ClanMember ironRedFox = member("Iron Red Fox");
	private final ClanMember spacedOut = member(String.join(NON_BREAKING_SPACE, "S", "P", "A", "C", "E"));
	private final ClanMember nameless = member(null);
	private final ClanSettings clan = clanFindingOnlyNonBreakingSpaces(ironRedFox, nameless, spacedOut);

	@Test
	public void findsAMemberTheGameStoresWithNormalSpaces()
	{
		assertSame(ironRedFox, ClanMemberLookup.find(clan, "Iron Red Fox"));
	}

	@Test
	public void findsAMemberStoredWithNormalSpacesWhenTheRaidWritesNonBreakingOnes()
	{
		assertSame(ironRedFox, ClanMemberLookup.find(clan, String.join(NON_BREAKING_SPACE, "Iron", "Red", "Fox")));
	}

	@Test
	public void findsAMemberStoredWithNormalSpacesWhateverTheCase()
	{
		assertSame(ironRedFox, ClanMemberLookup.find(clan, "iron red fox"));
	}

	@Test
	public void findsAMemberTheGameStoresWithNonBreakingSpaces()
	{
		assertSame(spacedOut, ClanMemberLookup.find(clan, "S P A C E"));
	}

	@Test
	public void findsNobodyForAPlayerOutsideTheClan()
	{
		assertNull(ClanMemberLookup.find(clan, "Iron Red Dog"));
		assertNull(ClanMemberLookup.find(clan, "IronRedFox"));
	}

	@Test
	public void findsNobodyForAMissingOrBlankName()
	{
		assertNull(ClanMemberLookup.find(clan, null));
		assertNull(ClanMemberLookup.find(clan, " "));
	}

	private static ClanMember member(String name)
	{
		ClanMember member = mock(ClanMember.class);
		when(member.getName()).thenReturn(name);
		return member;
	}

	private static ClanSettings clanFindingOnlyNonBreakingSpaces(ClanMember... members)
	{
		List<ClanMember> all = Arrays.asList(members);
		ClanSettings clan = mock(ClanSettings.class);
		when(clan.getMembers()).thenReturn(all);
		when(clan.findMember(anyString())).thenAnswer(call ->
		{
			String searched = call.<String>getArgument(0).replace(" ", NON_BREAKING_SPACE);
			return all.stream().filter(member -> searched.equalsIgnoreCase(member.getName())).findFirst().orElse(null);
		});
		return clan;
	}
}
