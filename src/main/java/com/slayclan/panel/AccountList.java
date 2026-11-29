package com.slayclan.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.Value;

/**
 * The member's main and alts, and which of them is logged in. Points and rank belong to the member, so an alt
 * shows the clan's alt rank with the main's rank beside it.
 */
@Value
public class AccountList
{
	String who;
	String whoNote;
	String rankName;
	String rankNote;
	/** The clan rank whose picture stands beside the name. */
	String iconRank;
	boolean onAlt;
	List<Entry> entries;

	@Value
	public static class Entry
	{
		String name;
		boolean main;
		boolean current;
	}

	/**
	 * @param altRankName the clan's rank for alt accounts, null when the clan has none
	 */
	public static AccountList of(MemberPanel panel, String loggedInName, String altRankName)
	{
		String main = panel.getRsn();
		List<Entry> entries = new ArrayList<>();
		entries.add(new Entry(main, true, sameAccount(main, loggedInName)));
		panel.getAlts().forEach(alt -> entries.add(new Entry(alt, false, sameAccount(alt, loggedInName))));
		Optional<Entry> currentAlt = entries.stream().filter(AccountList::isTheAltLoggedInOn).findFirst();
		if (currentAlt.isEmpty())
		{
			return new AccountList(main, "", panel.getRank(), "", panel.getRank(), false, entries);
		}
		if (altRankName == null)
		{
			return new AccountList(currentAlt.get().getName(), "alt of " + main, panel.getRank(), "on main", panel.getRank(), true, entries);
		}
		return new AccountList(currentAlt.get().getName(), "alt of " + main, altRankName, panel.getRank() + " on main", altRankName, true, entries);
	}

	public String heading()
	{
		return "Your accounts" + PanelText.SEPARATOR + entries.size();
	}

	/** The game writes a name with spaces, underscores or hyphens alike, and with any casing. */
	public static boolean sameAccount(String a, String b)
	{
		return a != null && b != null && asTyped(a).equals(asTyped(b));
	}

	private static boolean isTheAltLoggedInOn(Entry entry)
	{
		return entry.isCurrent() && !entry.isMain();
	}

	private static String asTyped(String name)
	{
		return name.replaceAll("[\\u00A0_-]", " ").trim().toLowerCase(Locale.ROOT);
	}
}
