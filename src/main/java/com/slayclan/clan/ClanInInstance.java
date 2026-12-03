package com.slayclan.clan;

import com.slayclan.task.Names;
import java.util.List;
import java.util.Optional;

/**
 * Remembers whether a clan member has been seen in the instance the player is in, also one who died or left before
 * the kill. Only an instance the plugin saw being entered is judged: after logging in or hopping inside one, the
 * players who were there before are unknown.
 */
public class ClanInInstance
{
	private boolean whereaboutsKnown;
	private boolean inside;
	private boolean watchedSinceEntry;
	private boolean clanMemberSeen;

	/**
	 * Only game state changes say where the player is. True when this moves the player into an instance, so the
	 * players already standing there are looked at once.
	 */
	public boolean onInstanceState(boolean inInstance)
	{
		if (staysWhereItWas(inInstance))
		{
			return false;
		}
		watchedSinceEntry = entersFromKnownOutside(inInstance);
		inside = inInstance;
		clanMemberSeen = false;
		whereaboutsKnown = true;
		return inInstance;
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
		watchedSinceEntry = false;
	}

	public void forget()
	{
		whereaboutsKnown = false;
		inside = false;
		watchedSinceEntry = false;
		clanMemberSeen = false;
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

	private boolean seesClanMemberInside(boolean clanMember)
	{
		return inside && clanMember;
	}

	private boolean cannotTell(List<String> teamClanMembers)
	{
		return !isWatchedInstance() || teamClanMembers.isEmpty();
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
