package com.slayclan.panel;

import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class AccountListTest
{
	private static final String ALT_RANK = "Alt Account";

	@Test
	public void loggedInOnTheMainShowsTheMainsNameAndRank()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu2e", ALT_RANK);

		assertFalse(accounts.isOnAlt());
		assertEquals("Amu2e", accounts.getWho());
		assertEquals("", accounts.getWhoNote());
		assertEquals("Hero", accounts.getRankName());
		assertEquals("", accounts.getRankNote());
		assertEquals("Hero", accounts.getIconRank());
	}

	@Test
	public void loggedInOnAnAltShowsTheAltRankAndWhoseAltItIs()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu_Alt", ALT_RANK);

		assertTrue(accounts.isOnAlt());
		assertEquals("Amu Alt", accounts.getWho());
		assertEquals("alt of Amu2e", accounts.getWhoNote());
		assertEquals("Alt Account", accounts.getRankName());
		assertEquals("Hero on main", accounts.getRankNote());
		assertEquals("Alt Account", accounts.getIconRank());
	}

	@Test
	public void anAltKeepsTheMainsRankWhenTheClanHasNoAltRank()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "amuz3", null);

		assertEquals("Hero", accounts.getRankName());
		assertEquals("on main", accounts.getRankNote());
		assertEquals("Hero", accounts.getIconRank());
	}

	@Test
	public void theFoldOutListsTheMainFirstAndMarksTheAccountLoggedInOn()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu Alt", ALT_RANK);

		assertEquals("Your accounts · 3", accounts.heading());
		assertEquals(List.of("Amu2e main", "Amu Alt alt current", "amuz3 alt"), accounts.getEntries().stream()
			.map(entry -> entry.getName() + (entry.isMain() ? " main" : " alt") + (entry.isCurrent() ? " current" : ""))
			.collect(Collectors.toList()));
	}

	@Test
	public void anAccountTheBotDoesNotKnowIsShownAsTheMain()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Renamed", ALT_RANK);

		assertFalse(accounts.isOnAlt());
		assertEquals("Amu2e", accounts.getWho());
		assertTrue(accounts.getEntries().stream().noneMatch(AccountList.Entry::isCurrent));
	}
}
