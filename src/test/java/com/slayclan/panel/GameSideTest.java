package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigParser;
import com.slayclan.progress.TaskProgressStore;
import java.util.OptionalInt;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.SpriteManager;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GameSideTest
{
	private static final RemoteConfig CLAN_CONFIG = new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{\"Clogging\":["
		+ "{\"id\":\"fish\",\"name\":\"Gone Fishing\",\"trigger\":\"CLOG\",\"points\":200,\"once\":true,"
		+ "\"items\":[\"Big bass\",\"Big swordfish\",\"Big shark\"],\"required\":3}]}}").orElseThrow();

	private final TaskProgressStore progressStore = mock(TaskProgressStore.class);
	private GameSide game;

	@Before
	public void setUp()
	{
		Client client = mock(Client.class);
		Player player = mock(Player.class);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getName()).thenReturn("Amu2e");
		when(progressStore.loggedItems("fish")).thenReturn(Set.of());
		game = new GameSide(client, mock(ClientThread.class), mock(SpriteManager.class), mock(ConfigManager.class), progressStore);
	}

	@Test
	public void aLogTaskIsNotKnownUntilTheCollectionLogWasReadForIt()
	{
		assertEquals(OptionalInt.empty(), game.read(CLAN_CONFIG).getProgress().loggedItems("fish"));
	}

	@Test
	public void aLogTaskWithNoneOfItsItemsCountsAsZeroOnceTheCollectionLogWasRead()
	{
		when(progressStore.knowsLoggedItems("fish")).thenReturn(true);

		assertEquals(OptionalInt.of(0), game.read(CLAN_CONFIG).getProgress().loggedItems("fish"));
	}
}
