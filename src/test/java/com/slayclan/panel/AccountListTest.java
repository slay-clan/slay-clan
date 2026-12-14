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
	public void loggedInOnTheMainShowsTheMainsName()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu2e", ALT_RANK);

		assertFalse(accounts.isOnAlt());
		assertEquals("Amu2e", accounts.getWho());
		assertEquals("Ready to rank up", accounts.rankUpHeading());
	}

	@Test
	public void loggedInOnTheMainShowsTheMainsRankWithItsPicture()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu2e", ALT_RANK);

		assertEquals("Hero", accounts.getRankName());
		assertEquals("Hero", accounts.getIconRank());
	}

	@Test
	public void loggedInOnAnAltShowsTheAltAndNamesTheMainInTheRankUpHeading()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu_Alt", ALT_RANK);

		assertTrue(accounts.isOnAlt());
		assertEquals("Amu Alt", accounts.getWho());
		assertEquals("Amu2e is ready to rank up", accounts.rankUpHeading());
	}

	@Test
	public void loggedInOnAnAltShowsTheAltRankWithItsPicture()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu_Alt", ALT_RANK);

		assertEquals("Alt Account", accounts.getRankName());
		assertEquals("Alt Account", accounts.getIconRank());
	}

	@Test
	public void anAltKeepsTheMainsRankWhenTheClanHasNoAltRank()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "amuz3", null);

		assertEquals("Hero", accounts.getRankName());
		assertEquals("Amu2e is ready to rank up", accounts.rankUpHeading());
		assertEquals("Hero", accounts.getIconRank());
	}

	@Test
	public void theFoldOutListsTheMainFirstAndMarksTheAccountLoggedInOn()
	{
		AccountList accounts = AccountList.of(PanelJson.member(), "Amu Alt", ALT_RANK);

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

	@Test
	public void theMainAndEveryAltAreTheMembersOwnAccountsWhateverTheCaseOrSeparator()
	{
		MemberPanel member = PanelJson.member();

		assertTrue(AccountList.isOwnAccount(member, "Amu2e"));
		assertTrue(AccountList.isOwnAccount(member, "AMU2E"));
		assertTrue(AccountList.isOwnAccount(member, "Amu_Alt"));
		assertTrue(AccountList.isOwnAccount(member, "amu\u00A0alt"));
		assertTrue(AccountList.isOwnAccount(member, "AMUZ3"));
	}

	@Test
	public void anotherPlayerIsNotTheMembersOwnAccount()
	{
		assertFalse(AccountList.isOwnAccount(PanelJson.member(), "Muse"));
	}

	@Test
	public void beforeTheMemberNumbersAreLoadedNoAccountIsKnownToBeOwn()
	{
		assertFalse(AccountList.isOwnAccount(null, "Amu2e"));
	}
}
