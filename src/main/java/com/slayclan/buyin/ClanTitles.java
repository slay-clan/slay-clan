package com.slayclan.buyin;

import com.slayclan.clan.ClanMemberLookup;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;

/** Ranks are compared by the title the clan gave them, since that is what staff see and write in the config. */
public final class ClanTitles
{
	private static final String UNTITLED = "";

	private ClanTitles()
	{
	}

	public static TradeRanks of(ClanSettings clan, String own, String partner)
	{
		return new TradeRanks(titleOf(clan, own), titleOf(clan, partner));
	}

	private static String titleOf(ClanSettings clan, String name)
	{
		ClanMember member = ClanMemberLookup.find(clan, name);
		if (member == null)
		{
			return null;
		}
		ClanTitle title = clan.titleForRank(member.getRank());
		return title == null ? UNTITLED : title.getName();
	}
}
