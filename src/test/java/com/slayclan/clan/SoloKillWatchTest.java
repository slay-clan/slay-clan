package com.slayclan.clan;

import com.slayclan.config.RemoteConfig;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

public class SoloKillWatchTest
{
	private final Map<Player, Sighting> sightings = new HashMap<>();
	private Instant now = Instant.parse("2026-12-28T12:00:00Z");
	private RemoteConfig clanConfig;
	private final SoloKillWatch watch = new SoloKillWatch(() -> clanConfig, sightings::get, () -> now);

	private final List<Player> alreadyThere = new ArrayList<>();
	private final NPC boss = mock(NPC.class);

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
	public void aMonsterHurtByBothTheMemberAndSomebodyElseIsASharedFight()
	{
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		hit(boss, HitsplatID.DAMAGE_OTHER, 10);

		assertTrue(watch.foughtWithOthers());
	}

	@Test
	public void aMonsterSomebodyElseHurtFirstIsASharedFight()
	{
		hit(boss, HitsplatID.DAMAGE_OTHER, 10);
		hit(boss, HitsplatID.DAMAGE_ME, 10);

		assertTrue(watch.foughtWithOthers());
	}

	@Test
	public void aStrangerFightingTheirOwnMonsterNextToTheMemberIsNotASharedFight()
	{
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		hit(mock(NPC.class), HitsplatID.DAMAGE_OTHER, 10);

		assertFalse(watch.foughtWithOthers());
	}

	@Test
	public void aHitOfZeroFromSomebodyElseIsNotASharedFight()
	{
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		hit(boss, HitsplatID.BLOCK_OTHER, 0);

		assertFalse(watch.foughtWithOthers());
	}

	@Test
	public void poisonOnTheMembersMonsterIsNotASharedFight()
	{
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		hit(boss, HitsplatID.POISON, 6);

		assertFalse(watch.foughtWithOthers());
	}

	@Test
	public void hitsOnAPlayerAreNotASharedFight()
	{
		Player player = mock(Player.class);
		watch.onHit(player, hitsplat(HitsplatID.DAMAGE_ME, 10));
		watch.onHit(player, hitsplat(HitsplatID.DAMAGE_OTHER, 10));

		assertFalse(watch.foughtWithOthers());
	}

	@Test
	public void aSharedFightIsRememberedForFiveMinutesAfterTheMonsterDied()
	{
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		hit(boss, HitsplatID.DAMAGE_OTHER, 10);
		watch.onNpcGone(boss);

		minutesPass(4);
		assertTrue(watch.foughtWithOthers());
		minutesPass(1);
		assertFalse(watch.foughtWithOthers());
	}

	@Test
	public void aLongFightSomebodyElseHelpedWithEarlyOnIsStillShared()
	{
		hit(boss, HitsplatID.DAMAGE_OTHER, 10);
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		minutesPass(20);
		hit(boss, HitsplatID.DAMAGE_ME, 10);

		assertTrue(watch.foughtWithOthers());
	}

	@Test
	public void aMonsterThatDiedAndCameBackIsANewFight()
	{
		hit(boss, HitsplatID.DAMAGE_OTHER, 10);
		watch.onNpcGone(boss);
		hit(boss, HitsplatID.DAMAGE_ME, 10);

		assertFalse(watch.foughtWithOthers());
	}

	@Test
	public void turningThePluginOffAndOnForgetsWhoWasThere()
	{
		hit(boss, HitsplatID.DAMAGE_ME, 10);
		hit(boss, HitsplatID.DAMAGE_OTHER, 10);
		playedAloneFor(5);
		appears(Sighting.CLAN_MEMBER);
		watch.forget();
		playedAloneFor(5);

		assertTrue(watch.noClanMemberNearby());
		assertFalse(watch.foughtWithOthers());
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

	private void hit(NPC npc, int type, int amount)
	{
		watch.onHit(npc, hitsplat(type, amount));
	}

	private static Hitsplat hitsplat(int type, int amount)
	{
		Hitsplat hitsplat = mock(Hitsplat.class, CALLS_REAL_METHODS);
		doReturn(type).when(hitsplat).getHitsplatType();
		doReturn(amount).when(hitsplat).getAmount();
		return hitsplat;
	}
}
