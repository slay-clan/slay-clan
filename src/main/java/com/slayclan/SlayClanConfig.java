package com.slayclan;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(SlayClanConfig.GROUP)
public interface SlayClanConfig extends Config
{
	String GROUP = "slayclan";
	// Task memory is kept outside GROUP so that resetting the plugin settings does not repost completed tasks
	String MEMORY_GROUP = "slayclanmemory";
	String ENABLED_KEY = "enabled";
	String CONFIG_URL_KEY = "configUrl";
	String CLAN_TOKEN_KEY = "clanToken";
	String BOT_URL_KEY = "botUrl";
	String HIDE_PRIVATE_MESSAGES_KEY = "hidePrivateMessages";
	String SHOW_GAME_CHAT_KEY = "showGameChat";
	String HIDE_PLAYER_CHAT_KEY = "hidePlayerChat";
	String PB_ANSWERS_IN_CHAT_KEY = "pbAnswersInChat";
	String SHOW_SIDE_PANEL_KEY = "showSidePanel";
	String HIDE_DONE_TASKS_KEY = "hideDoneTasks";
	String SHOW_CLAN_RANKING_KEY = "showClanRanking";

	@ConfigItem(
		keyName = ENABLED_KEY,
		name = "Enable posting",
		description = "Post your completed clan tasks, drops and personal bests to your clan's Discord for staff to approve. It also lets the side panel read your clan numbers from your clan's bot, which sends the bot your Clan token and, as with any request, your IP address. Your account name is not sent for the panel",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		position = 0
	)
	default boolean enabled()
	{
		return false;
	}

	@ConfigItem(
		keyName = CONFIG_URL_KEY,
		name = "Clan config URL",
		description = "URL to the JSON config provided by your clan",
		position = 1
	)
	default String configUrl()
	{
		return "";
	}

	@ConfigItem(
		keyName = BOT_URL_KEY,
		name = "Clan bot URL",
		description = "Where your clan's bot receives posts, provided by your clan. Must be https",
		position = 2
	)
	default String botUrl()
	{
		return "";
	}

	@ConfigItem(
		keyName = CLAN_TOKEN_KEY,
		name = "Clan token",
		description = "Your personal token from the clan Discord: run /plugin token there and paste the answer here. It tells the clan's bot that the posts are yours",
		secret = true,
		position = 3
	)
	default String clanToken()
	{
		return "";
	}

	@ConfigItem(
		keyName = SHOW_GAME_CHAT_KEY,
		name = "Show game chat in screenshots",
		description = "Opens the chat on the All tab in screenshots so staff can see the kill count, time and drop lines they approve from. The chat flickers once when it is switched. On by default",
		position = 4
	)
	default boolean showGameChat()
	{
		return true;
	}

	@ConfigItem(
		keyName = HIDE_PLAYER_CHAT_KEY,
		name = "Hide player chat in screenshots",
		description = "Hides messages from players in screenshots so your and others' chat stays private. Game messages stay. The chat flickers once. On by default",
		position = 5
	)
	default boolean hidePlayerChat()
	{
		return true;
	}

	@ConfigItem(
		keyName = HIDE_PRIVATE_MESSAGES_KEY,
		name = "Hide private messages",
		description = "Hides the split private chat above the chatbox in screenshots so private messages are not posted. On by default",
		position = 6
	)
	default boolean hidePrivateMessages()
	{
		return true;
	}

	@ConfigItem(
		keyName = SHOW_SIDE_PANEL_KEY,
		name = "Show side panel",
		description = "Adds the Slay Clan panel to the sidebar with your rank, points, clan tasks, events and waiting posts. It shows numbers only while Enable posting is on, and also needs the Clan bot URL and your Clan token",
		position = 7
	)
	default boolean showSidePanel()
	{
		return true;
	}

	@ConfigItem(
		keyName = PB_ANSWERS_IN_CHAT_KEY,
		name = "PB answers",
		description = "Which personal best answers from the clan bot show in the chat. Refusals you can fix and questions waiting in Discord always show",
		position = 8
	)
	default PbAnswersInChat pbAnswersInChat()
	{
		return PbAnswersInChat.SENT_FOR_REVIEW_ONLY;
	}

	@ConfigItem(
		keyName = SHOW_CLAN_RANKING_KEY,
		name = "Show clan ranking",
		description = "Show your place in the clan by points on the side panel. Turning it off only hides the row from you, the clan ranking itself is unchanged",
		position = 9
	)
	default boolean showClanRanking()
	{
		return true;
	}

	@ConfigItem(
		keyName = HIDE_DONE_TASKS_KEY,
		name = "Hide done tasks",
		description = "Remembers the hide completed tasks choice on the side panel's Tasks tab",
		hidden = true
	)
	default boolean hideDoneTasks()
	{
		return false;
	}
}
