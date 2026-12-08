package com.slayclan.panel;

import com.slayclan.progress.TaskProgressStore;
import java.util.EnumSet;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.SpriteManager;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.Silent.class)
public class GameSideTest
{
	@Mock
	private Client client;
	@Mock
	private ClientThread clientThread;
	@Mock
	private SpriteManager spriteManager;
	@Mock
	private ConfigManager configManager;
	@Mock
	private TaskProgressStore progressStore;
	@Mock
	private Player player;

	private GameSide game;

	@Before
	public void setUp()
	{
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getName()).thenReturn("Amu2e");
		when(client.getAccountHash()).thenReturn(1L);
		when(client.getSkillExperience(any(Skill.class))).thenReturn(13_034_431);
		when(client.getVarpValue(VarPlayerID.COLLECTION_COUNT)).thenReturn(141);
		game = new GameSide(client, clientThread, spriteManager, configManager, progressStore);
	}

	@Test
	public void onALeaguesWorldTheTaskBarsShowNoExperienceOrLogCountOfTheSeasonalAccount()
	{
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.SEASONAL));

		GameRead read = game.read(null);

		assertEquals(GameProgress.UNKNOWN, read.getProgress());
		assertEquals("Amu2e", read.getPlayerName());
		assertEquals(1L, read.getAccountHash());
	}

	@Test
	public void onAnOrdinaryMembersWorldTheTaskBarsShowTheAccountsExperienceAndLogCount()
	{
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));

		GameRead read = game.read(null);

		assertNotEquals(GameProgress.UNKNOWN, read.getProgress());
	}
}
