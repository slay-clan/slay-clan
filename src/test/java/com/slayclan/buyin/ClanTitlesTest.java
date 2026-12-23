package com.slayclan.buyin;

import java.util.List;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ClanTitlesTest
{
	private final ClanSettings clan = mock(ClanSettings.class);

	@Before
	public void setUp()
	{
		member("Xalchs", new ClanRank(100), "Captain");
		member("Muse", new ClanRank(10), "Recruit");
	}

	@Test
	public void bothSidesOfATradeAreKnownByTheirClanTitle()
	{
		assertEquals(new TradeRanks("Captain", "Recruit"), ClanTitles.of(clan, "Xalchs", "Muse"));
	}

	@Test
	public void aPartnerOutsideTheClanHasNoTitle()
	{
		assertEquals(new TradeRanks("Captain", null), ClanTitles.of(clan, "Xalchs", "Stranger"));
	}

	@Test
	public void aPartnerTheGameStoresWithNormalSpacesIsKnownByTheirClanTitle()
	{
		ClanMember ironRedFox = mock(ClanMember.class);
		when(ironRedFox.getName()).thenReturn("Iron Red Fox");
		when(ironRedFox.getRank()).thenReturn(new ClanRank(10));
		when(clan.getMembers()).thenReturn(List.of(ironRedFox));

		assertEquals(new TradeRanks("Captain", "Recruit"), ClanTitles.of(clan, "Xalchs", "Iron Red Fox"));
	}

	private void member(String name, ClanRank rank, String title)
	{
		ClanMember member = mock(ClanMember.class);
		when(member.getRank()).thenReturn(rank);
		when(clan.findMember(name)).thenReturn(member);
		when(clan.titleForRank(rank)).thenReturn(new ClanTitle(rank.getRank(), title));
	}
}
