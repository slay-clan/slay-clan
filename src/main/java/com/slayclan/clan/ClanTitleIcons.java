package com.slayclan.clan;

import com.slayclan.task.Names;
import java.util.Arrays;
import java.util.OptionalInt;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;

/**
 * Finds the picture of an in-game clan title by the title's name, from the game's own title list. The clan
 * config names a title per clan rank, so which ranks exist and which picture each has is never written here.
 */
public class ClanTitleIcons
{
	private final Client client;

	public ClanTitleIcons(Client client)
	{
		this.client = client;
	}

	/**
	 * Reads game data, so it must be called on the client thread. When several titles share the name, the first
	 * one that has a picture is used.
	 */
	public OptionalInt spriteId(String titleName)
	{
		EnumComposition names = client.getEnum(EnumID.CLAN_RANK_NAME);
		EnumComposition graphics = client.getEnum(EnumID.CLAN_RANK_GRAPHIC);
		if (titlesNotLoaded(names, graphics))
		{
			return OptionalInt.empty();
		}
		return Arrays.stream(names.getKeys())
			.filter(title -> Names.same(names.getStringValue(title), titleName))
			.map(graphics::getIntValue)
			.filter(sprite -> sprite > 0)
			.findFirst();
	}

	private static boolean titlesNotLoaded(EnumComposition names, EnumComposition graphics)
	{
		return names == null || graphics == null;
	}
}
