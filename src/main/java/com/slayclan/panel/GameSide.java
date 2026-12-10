package com.slayclan.panel;

import com.slayclan.GameChat;
import com.slayclan.SlayClanConfig;
import com.slayclan.activity.PersonalBestReader;
import com.slayclan.activity.StoredPersonalBest;
import com.slayclan.clan.ClanTitleIcons;
import com.slayclan.clan.MainGameWorld;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.TaskDefinition;
import com.slayclan.progress.TaskProgressStore;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.SpriteManager;

/**
 * What the panel takes from the game and from what RuneLite remembers of the account: who is logged in, their
 * experience, collection log and stored bests, and the game's own clan title pictures.
 */
@Singleton
public class GameSide
{
	// The player stays in the game while a new area loads or a world hop runs, and keeps its name meanwhile
	private static final Set<GameState> STATES_WITH_A_PLAYER = EnumSet.of(GameState.LOGGED_IN, GameState.LOADING, GameState.HOPPING);

	private final Client client;
	private final ClientThread clientThread;
	private final SpriteManager spriteManager;
	private final ConfigManager configManager;
	private final TaskProgressStore progressStore;

	@Inject
	public GameSide(Client client, ClientThread clientThread, SpriteManager spriteManager, ConfigManager configManager, TaskProgressStore progressStore)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.spriteManager = spriteManager;
		this.configManager = configManager;
		this.progressStore = progressStore;
	}

	boolean isLoggedIn()
	{
		return client.getGameState() == GameState.LOGGED_IN;
	}

	void withAccountHash(LongConsumer receiver)
	{
		clientThread.invoke(() -> receiver.accept(client.getAccountHash()));
	}

	void onClientThread(Runnable work)
	{
		clientThread.invoke(work);
	}

	// Lines go to the chat from the client thread, whichever thread calls these
	void sayInChat(String line)
	{
		clientThread.invoke(() -> GameChat.say(client, "Slay Clan: " + line));
	}

	void warnInChat(String line)
	{
		clientThread.invoke(() -> GameChat.warn(client, "Slay Clan: " + line));
	}

	RankIcons rankIcons()
	{
		return new RankIcons(clientThread, new ClanTitleIcons(client), spriteManager);
	}

	/** Reads game data, so it must be called on the client thread. */
	boolean hasANamedPlayer()
	{
		Player player = client.getLocalPlayer();
		return player != null && player.getName() != null && STATES_WITH_A_PLAYER.contains(client.getGameState());
	}

	/**
	 * Reads game data, so it must be called on the client thread. The stored bests stay empty here, as they are
	 * read from RuneLite's saved config by {@link #storedBests()} off that thread.
	 *
	 * @param clanConfig null while it has not loaded
	 */
	GameRead read(RemoteConfig clanConfig)
	{
		if (!hasANamedPlayer())
		{
			return GameRead.WITHOUT_A_PLAYER;
		}
		String playerName = client.getLocalPlayer().getName();
		if (!MainGameWorld.sharesMainGameProgress(client.getWorldType()))
		{
			return new GameRead(playerName, client.getAccountHash(), GameProgress.UNKNOWN);
		}
		Map<String, Integer> experience = new HashMap<>();
		for (Skill skill : Skill.values())
		{
			experience.put(skill.getName(), client.getSkillExperience(skill));
		}
		Map<String, Integer> loggedItems = new HashMap<>();
		if (clanConfig != null)
		{
			for (TaskDefinition task : clanConfig.getAllTasks())
			{
				if (progressStore.knowsLoggedItems(task.getId()))
				{
					loggedItems.put(task.getId(), progressStore.loggedItems(task.getId()).size());
				}
			}
		}
		GameProgress progress = new GameProgress(experience, client.getVarpValue(VarPlayerID.COLLECTION_COUNT),
			List.of(), loggedItems);
		return new GameRead(playerName, client.getAccountHash(), progress);
	}

	void rememberHidesDoneTasks(boolean hides)
	{
		configManager.setConfiguration(SlayClanConfig.GROUP, SlayClanConfig.HIDE_DONE_TASKS_KEY, hides);
	}

	List<StoredPersonalBest> storedBests()
	{
		return new PersonalBestReader(configManager).read();
	}
}
