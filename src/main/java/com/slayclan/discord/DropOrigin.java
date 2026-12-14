package com.slayclan.discord;

import com.slayclan.clan.ClanTeam;
import java.util.Optional;
import lombok.Value;

/**
 * Where a drop came from and who was there. {@code withoutClanMembers} is empty when it cannot be told whether a clan
 * member was in the instance.
 */
@Value
public class DropOrigin
{
	String source;
	ClanTeam team;
	Optional<Boolean> withoutClanMembers;
}
