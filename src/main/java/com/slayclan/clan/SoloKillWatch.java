package com.slayclan.clan;

import com.slayclan.config.RemoteConfig;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.runelite.api.Actor;
import net.runelite.api.Hitsplat;
import net.runelite.api.NPC;
import net.runelite.api.Player;

/**
 * Remembers for a few minutes, set by the clan config, whether a clan member was in view and whether somebody else
 * hurt a monster the player hurt. The second one catches a clan mate on an account outside the clan, who looks like
 * any stranger.
 */
public class SoloKillWatch
{
	/** Gives null until the clan config has loaded. */
	private final Supplier<RemoteConfig> clanConfig;
	private final Function<Player, Sighting> clanCheck;
	private final Supplier<Instant> clock;

	private final Set<Player> clanMembersInView = new HashSet<>();
	private final Set<Player> uncheckedInView = new HashSet<>();
	private final Set<NPC> hurtByPlayer = new HashSet<>();
	private final Set<NPC> hurtByOthers = new HashSet<>();
	private boolean playersAlreadyThereUnseen;
	private Instant watchingSince;
	private Instant possibleClanMemberLeftAt;
	private Instant lastHitInSharedFightAt;

	public SoloKillWatch(Supplier<RemoteConfig> clanConfig, Function<Player, Sighting> clanCheck, Supplier<Instant> clock)
	{
		this.clanConfig = clanConfig;
		this.clanCheck = clanCheck;
		this.clock = clock;
	}

	public void onWorldEntered()
	{
		playersAlreadyThereUnseen = true;
		if (watchingSince == null)
		{
			watchingSince = clock.get();
		}
	}

	// During a login neither the clan's member list nor the player's own character has to be there yet, so the clan
	// is checked on the next tick
	public void onPlayerAppeared(Player player)
	{
		uncheckedInView.add(player);
	}

	public void onPlayerGone(Player player)
	{
		if (isPossibleClanMemberInView(player))
		{
			possibleClanMemberLeftAt = clock.get();
		}
		clanMembersInView.remove(player);
		uncheckedInView.remove(player);
	}

	/**
	 * @param playersInView only read on the first tick after the world was entered or a region loaded, since a player
	 * already standing there may never spawn again
	 */
	public void onTick(Supplier<? extends Iterable<? extends Player>> playersInView)
	{
		if (playersAlreadyThereUnseen)
		{
			playersAlreadyThereUnseen = false;
			for (Player player : playersInView.get())
			{
				onPlayerAppeared(player);
			}
		}
		uncheckedInView.removeIf(this::isCheckedNow);
	}

	public void onHit(Actor target, Hitsplat hit)
	{
		if (!hurtsMonster(target, hit))
		{
			return;
		}
		NPC npc = (NPC) target;
		if (hit.isMine())
		{
			hurtByPlayer.add(npc);
		}
		else if (hit.isOthers())
		{
			hurtByOthers.add(npc);
		}
		if (isSharedFight(npc))
		{
			lastHitInSharedFightAt = clock.get();
		}
	}

	public void onNpcGone(NPC npc)
	{
		hurtByPlayer.remove(npc);
		hurtByOthers.remove(npc);
	}

	public void onHop()
	{
		if (isPossibleClanMemberInView())
		{
			possibleClanMemberLeftAt = clock.get();
		}
		clanMembersInView.clear();
		uncheckedInView.clear();
		hurtByPlayer.clear();
		hurtByOthers.clear();
	}

	// The member can play on another device meanwhile, and after a lost connection the character stays in the game for a
	// while, so nobody sees who they meet
	public void onLoggedOutOrDisconnected()
	{
		onHop();
		watchingSince = null;
	}

	public void forget()
	{
		onLoggedOutOrDisconnected();
		playersAlreadyThereUnseen = false;
		possibleClanMemberLeftAt = null;
		lastHitInSharedFightAt = null;
	}

	/** False also when it cannot be told, because the plugin has not been watching for long enough. */
	public boolean noClanMemberNearby()
	{
		return hasWatchedLongEnough() && !isPossibleClanMemberInView() && !isRecent(possibleClanMemberLeftAt);
	}

	public boolean foughtWithOthers()
	{
		return isRecent(lastHitInSharedFightAt);
	}

	private boolean isCheckedNow(Player player)
	{
		Sighting sighting = clanCheck.apply(player);
		if (sighting == Sighting.CLAN_MEMBER)
		{
			clanMembersInView.add(player);
		}
		return sighting != Sighting.UNCHECKED;
	}

	private static boolean hurtsMonster(Actor target, Hitsplat hit)
	{
		return target instanceof NPC && hit.getAmount() > 0;
	}

	private boolean isPossibleClanMemberInView(Player player)
	{
		return clanMembersInView.contains(player) || (uncheckedInView.contains(player) && mayBeClanMember(player));
	}

	private boolean isPossibleClanMemberInView()
	{
		return !clanMembersInView.isEmpty() || uncheckedInView.stream().anyMatch(this::mayBeClanMember);
	}

	private boolean mayBeClanMember(Player player)
	{
		return clanCheck.apply(player) != Sighting.NOT_A_CLAN_MEMBER;
	}

	private boolean isSharedFight(NPC npc)
	{
		return hurtByPlayer.contains(npc) && hurtByOthers.contains(npc);
	}

	private boolean hasWatchedLongEnough()
	{
		return watchingSince != null && !isRecent(watchingSince);
	}

	private boolean isRecent(Instant time)
	{
		return time != null && clock.get().isBefore(time.plus(nearbyWindow()));
	}

	private Duration nearbyWindow()
	{
		RemoteConfig config = clanConfig.get();
		return Duration.ofMinutes(config == null ? RemoteConfig.DEFAULT_CLAN_MEMBER_NEARBY_MINUTES : config.getClanMemberNearbyMinutes());
	}
}
