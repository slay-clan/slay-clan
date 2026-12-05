package com.slayclan.clan;

import com.slayclan.config.RemoteConfig;
import java.time.Duration;
import java.time.Instant;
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
	private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");

	private RemoteConfig clanConfig;
	private final ClanInInstance clanInInstance = new ClanInInstance(() -> clanConfig);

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
		clanInInstance.onInstanceState(false, NOW);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInAnInstanceEnteredLongAfterLeavingOneWithAClanMemberSaysItWasWithoutClanMembers()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(11)));

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterDyingAndComingBackToAnInstanceWhereAClanMemberWasSeenLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(3)));

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterComingBackLaterThanTheClansOwnSameFightMinutesSaysItWasWithoutClanMembers()
	{
		clanCountsAReturnAsTheSameFightFor(2);
		enterInstance();
		clanInInstance.onOtherPlayer(true);
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(3)));

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterComingBackWithinTheClansLongerSameFightMinutesLeavesOutWhetherClanMembersWereThere()
	{
		clanCountsAReturnAsTheSameFightFor(30);
		enterInstance();
		clanInInstance.onOtherPlayer(true);
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(11)));

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterComingBackToAnInstanceWhereAPlayersClanCouldNotBeReadLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.onUncheckedPlayer();
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(3)));

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterLoggingOutOfAnInstanceWithAClanMemberAndEnteringOneAgainLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);
		clanInInstance.forget(NOW);
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(3)));

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInAnInstanceEnteredRightAfterLeavingOneWithoutClanMembersSaysItWasWithoutClanMembers()
	{
		enterInstance();
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(1)));

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropBeforeThePlayersAlreadyInTheInstanceCouldBeSeenLeavesOutWhetherClanMembersWereThere()
	{
		clanInInstance.onInstanceState(false, NOW);
		clanInInstance.onInstanceState(true, NOW);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterSeeingAClanMemberOutsideTheInstanceSaysItWasWithoutClanMembers()
	{
		clanInInstance.onInstanceState(false, NOW);
		clanInInstance.onOtherPlayer(true);

		enterInstanceAt(NOW);

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInAnInstanceTheMemberLoggedIntoLeavesOutWhetherClanMembersWereThere()
	{
		clanInInstance.onInstanceState(true, NOW);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterALogoutOrWorldHopInsideTheInstanceLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.forget(NOW);

		clanInInstance.onInstanceState(true, NOW);

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterTheSameInstanceLoadsAgainStillSaysAClanMemberWasThere()
	{
		enterInstance();
		clanInInstance.onOtherPlayer(true);

		clanInInstance.onInstanceState(true, NOW);

		assertEquals(Optional.of(false), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterTheConnectionWasLostInsideTheInstanceLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();

		clanInInstance.onConnectionLost();

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropInAnInstanceEnteredRightAfterLeavingOneWhereOnlyTheConnectionWasLostSaysItWasWithoutClanMembers()
	{
		enterInstance();
		clanInInstance.onConnectionLost();
		clanInInstance.onInstanceState(false, NOW);

		enterInstanceAt(NOW.plus(Duration.ofMinutes(3)));

		assertEquals(Optional.of(true), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void dropAfterAPlayerWhoseClanCouldNotBeReadLeavesOutWhetherClanMembersWereThere()
	{
		enterInstance();
		clanInInstance.onUncheckedPlayer();

		assertEquals(Optional.empty(), clanInInstance.withoutClanMembers(ME, ME_ALONE));
	}

	@Test
	public void playersAlreadyInAnInstanceAreLookedAtOnTheFirstGameTickAfterEnteringAndNotAgain()
	{
		clanInInstance.onInstanceState(false, NOW);
		clanInInstance.onInstanceState(true, NOW);

		assertTrue(clanInInstance.onTick());
		assertFalse(clanInInstance.onTick());
	}

	@Test
	public void noPlayersAreLookedAtOnAGameTickOutsideAnInstance()
	{
		clanInInstance.onInstanceState(false, NOW);

		assertFalse(clanInInstance.onTick());
	}

	private void clanCountsAReturnAsTheSameFightFor(int minutes)
	{
		clanConfig = new RemoteConfig();
		clanConfig.setSameFightMinutes(minutes);
	}

	private void enterInstance()
	{
		clanInInstance.onInstanceState(false, NOW);
		enterInstanceAt(NOW);
	}

	private void enterInstanceAt(Instant at)
	{
		clanInInstance.onInstanceState(true, at);
		clanInInstance.onTick();
	}
}
