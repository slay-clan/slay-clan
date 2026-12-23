package com.slayclan.clan;

import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanSettings;

/**
 * RuneLite's findMember only matches names stored with non-breaking spaces, but the game stores a few members
 * with normal ones. Those are found by comparing the names in the member list.
 */
public final class ClanMemberLookup
{
	private ClanMemberLookup()
	{
	}

	/** Null when nobody in the clan has the name. */
	public static ClanMember find(ClanSettings clan, String name)
	{
		String wanted = withNormalSpaces(name);
		if (wanted.isEmpty())
		{
			return null;
		}
		ClanMember member = clan.findMember(wanted);
		return member == null ? findInMemberList(clan, wanted) : member;
	}

	private static ClanMember findInMemberList(ClanSettings clan, String wanted)
	{
		return clan.getMembers().stream()
			.filter(member -> wanted.equalsIgnoreCase(withNormalSpaces(member.getName())))
			.findFirst()
			.orElse(null);
	}

	static String withNormalSpaces(String name)
	{
		return name == null ? "" : name.replace('\u00a0', ' ').trim();
	}
}
