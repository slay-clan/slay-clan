package com.slayclan;

import java.awt.Color;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.client.util.ColorUtil;

/** The plugin's own lines in the game chat. Only from the client thread. */
public final class GameChat
{
	private GameChat()
	{
	}

	public static void say(Client client, String message)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
	}

	public static void warn(Client client, String message)
	{
		say(client, ColorUtil.wrapWithColorTag(message, Color.RED));
	}
}
