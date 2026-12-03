package com.slayclan.clan;

import java.util.List;
import java.util.Optional;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class ClanInInstanceTest
{
	private static final String ME = "Clanmate";
	private static final List<String> ME_ALONE = List.of(ME);

	private final ClanInInstance clanInInstance = new ClanInInstance();

	@Test
	public void dropInAnInstanceWhereNoClanMemberWasSeenSaysItWasWithoutClanMembers()
	{
		enterInstance();

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInAnInstanceWithOnlyRandomsSaysItWasWithoutClanMembers()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(false);

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterAClanMemberLeftBeforeTheKillSaysAClanMemberWasThere()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);

		assertEquals(Optional.of(false), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void raidDropWithAClanMemberInThePartySaysAClanMemberWasThere()
	{
		enterInstance();

		assertEquals(Optional.of(false), clanInInstance.withoutClanMembers(ME, List.of(ME, "Raidbuddy")));
	}

	@Test
	public void dropWhereTheTeamHasNoKnownClanMemberLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, List.of()));
	}

	@Test
	public void dropOutsideAnInstanceLeavesOutWhetherClanMembersWereThere()
	{
		clanInInstance.onInstanceState(false);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInANewInstanceAfterLeavingOneWithAClanMemberSaysItWasWithoutClanMembers()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);
		clanInInstance.onInstanceState(false);

		clanInInstance.onInstanceState(true);

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterSeeingAClanMemberOutsideTheInstanceSaysItWasWithoutClanMembers()
	{
		clanInInstance.onInstanceState(false);
		clanInInstance.onOtherPlayer(true);

		clanInInstance.onInstanceState(true);

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInAnInstanceTheMemberLoggedIntoLeavesOutWhetherClanMembersWereThere()
	{
		clanInInstance.onInstanceState(true);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterALogoutOrWorldHopInsideTheInstanceLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.forget();

		clanInInstance.onInstanceState(true);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterReconnectingIntoTheSameInstanceStillSaysAClanMemberWasThere()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);

		clanInInstance.onInstanceState(true);

		assertEquals(Optional.of(false), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterAPlayerWhoseClanCouldNotBeReadLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.onUncheckedPlayer();

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void playersAreLookedAtOnEnteringAnInstanceAndNotAgainWhileStayingInIt()
	{
		clanInInstance.onInstanceState(false);

		assertTrue(clanInInstance.onInstanceState(true));
		assertFalse(clanInInstance.onInstanceState(true));
	}

	private void enterInstance()
	{
		clanInInstance.onInstanceState(false);
		clanInInstance.onInstanceState(true);
	}
}
