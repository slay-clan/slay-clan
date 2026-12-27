package com.slayclan.discord;

import com.slayclan.clan.ClanTeam;
import java.util.Optional;
import lombok.Value;

/**
 * Where a drop came from and who was there. {@code team} is empty when nobody can tell who was in it, such as on an
 * open world. {@code withoutClanMembers} is empty when it cannot be told whether a clan member was there.
 */
@Value
public class DropOrigin
{
	String source;
	Optional<ClanTeam> team;
	Optional<Boolean> withoutClanMembers;
}
