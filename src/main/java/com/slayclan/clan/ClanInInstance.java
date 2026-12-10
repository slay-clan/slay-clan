package com.slayclan.clan;

import com.slayclan.config.RemoteConfig;
import com.slayclan.task.Names;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Remembers whether a clan member has been seen in the instance the player is in, also one who died or left before
 * the kill. Only an instance the plugin saw being entered is judged: after logging in or hopping inside one, the
 * players who were there before are unknown. An instance entered soon after leaving one with a clan member is not
 * judged either, since it may be the same fight after a death; the clan config says how soon.
 */
public class ClanInInstance
{
	/** Gives null until the clan config has loaded. */
	private final Supplier<RemoteConfig> clanConfig;

	public ClanInInstance(Supplier<RemoteConfig> clanConfig)
	{
		this.clanConfig = clanConfig;
	}

	private boolean whereaboutsKnown;
	private boolean inside;
	private boolean watchedSinceEntry;
	private boolean playersAlreadyInsideUnseen;
	private boolean clanMemberSeen;
	private boolean uncheckedPlayerSeen;
	private boolean connectionLostInside;
	private Instant leftPossibleClanFightAt;

	/**
	 * Only game state changes say where the player is.
	 */
	public void onInstanceState(boolean inInstance, Instant now)
	{
		if (staysWhereItWas(inInstance))
		{
			return;
		}
		rememberLeavingPossibleClanFight(now);
		watchedSinceEntry = entersFromKnownOutside(inInstance) && !mayBeBackInAClanFight(now);
		playersAlreadyInsideUnseen = inInstance;
		inside = inInstance;
		clanMemberSeen = false;
		uncheckedPlayerSeen = false;
		connectionLostInside = false;
		whereaboutsKnown = true;
	}

	/**
	 * True on the first tick inside an instance. The players already standing there are looked at then and not when
	 * the game state changes, where the player list can still be the one from outside.
	 */
	public boolean onTick()
	{
		boolean firstTickInside = inside && playersAlreadyInsideUnseen;
		playersAlreadyInsideUnseen = false;
		return firstTickInside;
	}

	public boolean isInside()
	{
		return inside;
	}

	public void onOtherPlayer(boolean clanMember)
	{
		clanMemberSeen |= seesClanMemberInside(clanMember);
	}

	public void onUncheckedPlayer()
	{
		uncheckedPlayerSeen |= inside;
	}

	// Players who came and went meanwhile were never seen, but that says nothing about the next instance
	public void onConnectionLost()
	{
		connectionLostInside |= inside;
	}

	public void forget(Instant now)
	{
		rememberLeavingPossibleClanFight(now);
		whereaboutsKnown = false;
		inside = false;
		watchedSinceEntry = false;
		playersAlreadyInsideUnseen = false;
		clanMemberSeen = false;
		uncheckedPlayerSeen = false;
		connectionLostInside = false;
	}

	/**
	 * Empty when it cannot be told: outside an instance, in one not watched since it was entered, or when the team
	 * has no known clan member.
	 */
	public Optional<Boolean> withoutClanMembers(String account, List<String> teamClanMembers)
	{
		if (cannotTell(teamClanMembers))
		{
			return Optional.empty();
		}
		return Optional.of(noOtherClanMember(account, teamClanMembers));
	}

	private boolean staysWhereItWas(boolean inInstance)
	{
		return whereaboutsKnown && inInstance == inside;
	}

	private boolean entersFromKnownOutside(boolean inInstance)
	{
		return inInstance && whereaboutsKnown;
	}

	private void rememberLeavingPossibleClanFight(Instant now)
	{
		if (insideWithAPossibleClanMember())
		{
			leftPossibleClanFightAt = now;
		}
	}

	private boolean insideWithAPossibleClanMember()
	{
		return inside && (clanMemberSeen || uncheckedPlayerSeen);
	}

	private boolean mayBeBackInAClanFight(Instant now)
	{
		return leftPossibleClanFightAt != null && now.isBefore(leftPossibleClanFightAt.plus(sameFightWindow()));
	}

	private Duration sameFightWindow()
	{
		RemoteConfig config = clanConfig.get();
		return Duration.ofMinutes(config == null ? RemoteConfig.DEFAULT_SAME_FIGHT_MINUTES : config.getSameFightMinutes());
	}

	private boolean seesClanMemberInside(boolean clanMember)
	{
		return inside && clanMember;
	}

	private boolean cannotTell(List<String> teamClanMembers)
	{
		return !everyoneInsideWasChecked() || teamClanMembers.isEmpty();
	}

	private boolean everyoneInsideWasChecked()
	{
		return isWatchedInstance() && !playersAlreadyInsideUnseen && !uncheckedPlayerSeen && !connectionLostInside;
	}

	private boolean isWatchedInstance()
	{
		return inside && watchedSinceEntry;
	}

	private boolean noOtherClanMember(String account, List<String> teamClanMembers)
	{
		return !clanMemberSeen && teamClanMembers.stream().allMatch(name -> Names.same(name, account));
	}
}
