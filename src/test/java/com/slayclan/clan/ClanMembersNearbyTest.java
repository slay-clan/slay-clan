package com.slayclan.clan;

import com.slayclan.config.RemoteConfig;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Player;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class ClanMembersNearbyTest
{
	private final Map<Player, Sighting> sightings = new HashMap<>();
	private Instant now = Instant.parse("2026-12-28T12:00:00Z");
	private RemoteConfig clanConfig;
	private final ClanMembersNearby watch = new ClanMembersNearby(() -> clanConfig, sightings::get, () -> now);

	private final List<Player> alreadyThere = new ArrayList<>();

	@Test
	public void noClanMemberIsNearbyWhenOnlyStrangersWereSeen()
	{
		playedAloneFor(5);
		appears(Sighting.NOT_A_CLAN_MEMBER);

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void theFirstMinutesAfterTurningThePluginOnCannotTellThatNoClanMemberWasNearby()
	{
		playedAloneFor(4);

		assertFalse(watch.noClanMemberNearby());
	}

	@Test
	public void aClanMemberStandingNearbyForAnHourIsStillNearby()
	{
		playedAloneFor(5);
		appears(Sighting.CLAN_MEMBER);
		tick();
		minutesPass(60);

		assertFalse(watch.noClanMemberNearby());
	}

	@Test
	public void aClanMemberWhoAppearedThisVeryTickIsNearby()
	{
		playedAloneFor(5);
		appears(Sighting.CLAN_MEMBER);

		assertFalse(watch.noClanMemberNearby());
	}

	@Test
	public void aClanMemberWhoLeftFourMinutesAgoStillCountsAsNearby()
	{
		playedAloneFor(5);
		Player mate = appears(Sighting.CLAN_MEMBER);
		tick();
		watch.onPlayerGone(mate);
		minutesPass(4);

		assertFalse(watch.noClanMemberNearby());
	}

	@Test
	public void aClanMemberWhoLeftFiveMinutesAgoIsNoLongerNearby()
	{
		playedAloneFor(5);
		Player mate = appears(Sighting.CLAN_MEMBER);
		tick();
		watch.onPlayerGone(mate);
		minutesPass(5);

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void theClanConfigDecidesHowLongAClanMemberWhoLeftCountsAsNearby()
	{
		clanConfig = new RemoteConfig();
		clanConfig.setClanMemberNearbyMinutes(2);
		playedAloneFor(2);
		Player mate = appears(Sighting.CLAN_MEMBER);
		watch.onPlayerGone(mate);
		minutesPass(2);

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void aPlayerWhoseClanCannotBeReadMayBeAClanMemberNearby()
	{
		playedAloneFor(5);
		appears(Sighting.UNCHECKED);
		tick();

		assertFalse(watch.noClanMemberNearby());
	}

	@Test
	public void aPlayerWhoseClanCouldBeReadLaterTurnsOutToBeAStranger()
	{
		playedAloneFor(5);
		Player player = appears(Sighting.UNCHECKED);
		tick();
		sightings.put(player, Sighting.NOT_A_CLAN_MEMBER);

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void aPlayerWhoLeftBeforeTheirClanCouldBeReadCountsAsAClanMemberNearby()
	{
		playedAloneFor(5);
		Player player = appears(Sighting.UNCHECKED);
		watch.onPlayerGone(player);

		assertFalse(watch.noClanMemberNearby());
	}

	@Test
	public void aStrangerWhoLeftDoesNotCountAsAClanMemberNearby()
	{
		playedAloneFor(5);
		Player stranger = appears(Sighting.NOT_A_CLAN_MEMBER);
		watch.onPlayerGone(stranger);

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void hoppingAwayFromAClanMemberKeepsThemNearbyForFiveMinutes()
	{
		playedAloneFor(5);
		appears(Sighting.CLAN_MEMBER);
		tick();
		watch.onHop();
		watch.onWorldEntered();

		assertFalse(watch.noClanMemberNearby());
		minutesPass(5);
		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void hoppingWithoutAnyClanMemberAroundStillTellsThatNobodyWasNearby()
	{
		playedAloneFor(5);
		watch.onHop();
		watch.onWorldEntered();

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void theFirstMinutesAfterALostConnectionCannotTellThatNoClanMemberWasNearby()
	{
		playedAloneFor(60);
		watch.onLoggedOutOrDisconnected();
		watch.onWorldEntered();

		assertFalse(watch.noClanMemberNearby());
		minutesPass(5);
		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void turningThePluginOffAndOnForgetsWhoWasThere()
	{
		playedAloneFor(5);
		appears(Sighting.CLAN_MEMBER);
		watch.forget();
		playedAloneFor(5);

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void aStrangerSeenOnAnEarlierTickIsStillAStrangerWhenTheClanCannotBeReadDuringAHop()
	{
		playedAloneFor(5);
		Player stranger = appears(Sighting.NOT_A_CLAN_MEMBER);
		tick();
		sightings.put(stranger, Sighting.UNCHECKED);
		watch.onHop();
		watch.onWorldEntered();

		assertTrue(watch.noClanMemberNearby());
	}

	@Test
	public void aClanMemberAlreadyStandingThereWhenTheMemberArrivedIsNearby()
	{
		Player mate = mock(Player.class);
		sightings.put(mate, Sighting.CLAN_MEMBER);
		alreadyThere.add(mate);
		watch.onWorldEntered();
		tick();
		minutesPass(5);

		assertFalse(watch.noClanMemberNearby());
	}

	private void tick()
	{
		watch.onTick(() -> alreadyThere);
	}

	private void playedAloneFor(int minutes)
	{
		watch.onWorldEntered();
		minutesPass(minutes);
	}

	private void minutesPass(int minutes)
	{
		now = now.plus(Duration.ofMinutes(minutes));
	}

	private Player appears(Sighting sighting)
	{
		Player player = mock(Player.class);
		sightings.put(player, sighting);
		watch.onPlayerAppeared(player);
		return player;
	}
}
