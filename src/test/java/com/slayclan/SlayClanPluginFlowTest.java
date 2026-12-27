package com.slayclan;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.google.gson.Gson;
import com.slayclan.activity.Account;
import com.slayclan.activity.ClogUnlockPairing;
import com.slayclan.activity.CollectionLogCacheMock;
import com.slayclan.activity.CollectionLogCapture;
import com.slayclan.activity.CombatAchievementReader;
import com.slayclan.buyin.BuyInPosting;
import com.slayclan.buyin.BuyInSettings;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.BuyIns;
import com.slayclan.buyin.ClanCashQuestions;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigService;
import com.slayclan.config.TaskDefinition;
import com.slayclan.discord.BotClient;
import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.KeptScreenshots;
import com.slayclan.discord.MessageFormatter;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PendingPostStore;
import com.slayclan.discord.PostKind;
import com.slayclan.discord.ScreenshotService;
import com.slayclan.discord.PostPayload;
import com.slayclan.activity.CollectionLogCacheMock;
import com.slayclan.config.CollectionLogFallback;
import com.slayclan.drop.UntrackedDrops;
import com.slayclan.drop.PricedItem;
import com.slayclan.PluginVersion;
import com.slayclan.notsent.NotSentPost;
import com.slayclan.notsent.NotSentPosts;
import com.slayclan.notsent.NotSentRecorder;
import com.slayclan.notsent.NotSentReason;
import com.slayclan.panel.RetryRounds;
import com.slayclan.panel.SidePanel;
import com.slayclan.progress.TaskProgressStore;
import com.slayclan.raid.RaidParticipantReader;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;
import net.runelite.api.ChatMessageType;
import net.runelite.api.WorldType;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ScriptEvent;
import net.runelite.api.StructComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.http.api.item.ItemPrice;
import net.runelite.http.api.loottracker.LootRecordType;
import static com.slayclan.drop.DropTasks.countingSingleStackables;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.LoggerFactory;

/**
 * Drives the plugin through game events and checks what reaches Discord. Memory is faked with sets so the
 * per-account baseline and one-time logic run for real.
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class SlayClanPluginFlowTest
{
	private static final String API = "https://bot.example/api/v1/posts";
	private static final String TOKEN = "sc_test";
	private static final BotTarget TARGET = new BotTarget(API, TOKEN);
	private static final String ME = "Clanmate";
	private static final String OUTSIDER = "Stranger";
	private static final String WITHOUT_CLAN_MEMBERS = "Without clan members";
	private static final int HORN_OF_BRAN = 32000;
	private static final int RING_OF_ENDURANCE = 24844;
	private static final int SHARK = 385;
	private static final int DRAGON_DART_TIP = 11232;
	private static final int TWISTED_BOW = 20997;
	private static final String RING_NAME = "Ring of endurance (uncharged)";
	private static final String GRAND_COFFIN = "Grand Hallowed Coffin";
	private static final int MEDALLION_FRAGMENT_BY_NAME = 32388;
	private static final int SECOND_MEDALLION_FRAGMENT = 32395;
	private static final int BRIMHAVEN_GRACEFUL_HOOD = 30000;
	private static final int COINS = 995;
	private static final int GRACEFUL_HOOD_OUTSIDE_THE_LOG = 30010;
	private static final int MOTHERLODE_PROSPECTOR_HELMET = 12013;
	private static final int VOLCANIC_PROSPECTOR_HELMET = 29472;
	private static final int NOXIOUS_HALBERD = 29796;
	private static final byte[] PLAIN_SCREENSHOT = {1};

	@Mock
	private Client client;
	@Mock
	private SlayClanConfig config;
	@Mock
	private ScheduledExecutorService executor;
	@Mock
	private RemoteConfigService remoteConfigService;
	@Mock
	private RaidParticipantReader participantReader;
	@Mock
	private ScreenshotService screenshotService;
	@Mock
	private BotClient botClient;
	@Mock
	private ItemManager itemManager;
	@Mock
	private TaskProgressStore progressStore;
	@Mock
	private PendingPostStore pendingPostStore;
	@Mock
	private KeptScreenshots keptScreenshots;
	@Mock
	private SidePanel sidePanel;
	@Mock
	private PluginManager pluginManager;
	@Mock
	private ConfigManager configManager;
	@Mock
	private ClientThread clientThread;
	@Mock
	private ClanSettings clan;
	@Mock
	private Player localPlayer;
	@Mock
	private WorldView worldView;
	@Mock
	private BuyIns buyIns;
	@Mock
	private ClanCashQuestions clanCashQuestions;

	@Spy
	private Gson gson = new Gson();
	@Spy
	private NotSentRecorder notSent = new NotSentRecorder(new NotSentPosts());

	@InjectMocks
	private SlayClanPlugin plugin;

	private final RemoteConfig remoteConfig = new RemoteConfig();
	private final ListAppender<ILoggingEvent> pluginLog = new ListAppender<>();
	private final Set<String> completed = new HashSet<>();
	private final Set<String> judged = new HashSet<>();
	private final List<Player> playersInView = new ArrayList<>();
	private int tick = 100;
	private Instant now = Instant.parse("2026-12-28T12:00:00Z");

	@Before
	public void setUp()
	{
		pluginLog.start();
		pluginLogger().addAppender(pluginLog);
		remoteConfig.setClanName("Slay Clan");
		when(remoteConfigService.current()).thenReturn(remoteConfig);
		when(remoteConfigService.refresh(any())).thenReturn(CompletableFuture.completedFuture(null));
		// Like the real service, no URL clears the config at once
		when(remoteConfigService.refresh(isNull())).thenAnswer(invocation ->
		{
			when(remoteConfigService.current()).thenReturn(null);
			return CompletableFuture.completedFuture(null);
		});
		when(config.enabled()).thenReturn(true);
		when(config.pbAnswersInChat()).thenReturn(PbAnswersInChat.SENT_FOR_REVIEW_ONLY);
		when(config.configUrl()).thenReturn("https://example.test/config.json");
		when(config.botUrl()).thenReturn(API);
		when(config.clanToken()).thenReturn(TOKEN);
		ConfigProfile syncedProfile = mock(ConfigProfile.class);
		when(syncedProfile.isSync()).thenReturn(true);
		when(configManager.getProfile()).thenReturn(syncedProfile);
		when(pluginManager.getPlugins()).thenReturn(List.of());
		when(client.getLocalPlayer()).thenReturn(localPlayer);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(localPlayer.getName()).thenReturn(ME);
		when(client.getTickCount()).thenAnswer(invocation -> tick);
		when(client.getAccountHash()).thenReturn(1L);
		when(client.getTopLevelWorldView()).thenReturn(worldView);
		Map<String, String> memory = new HashMap<>();
		when(configManager.getConfiguration(anyString(), anyString()))
			.thenAnswer(invocation -> memory.get(invocation.getArgument(0) + "." + invocation.getArgument(1)));
		doAnswer(invocation -> memory.put(invocation.getArgument(0) + "." + invocation.getArgument(1), invocation.getArgument(2)))
			.when(configManager).setConfiguration(anyString(), anyString(), anyString());
		when(worldView.isInstance()).thenReturn(true);
		IndexedObjectSet<Player> players = mock(IndexedObjectSet.class);
		when(players.iterator()).thenAnswer(invocation -> new ArrayList<>(playersInView).iterator());
		doReturn(players).when(worldView).players();
		doAnswer(invocation ->
		{
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		when(client.getClanSettings()).thenReturn(clan);
		EnumComposition noTasks = mock(EnumComposition.class);
		when(noTasks.getIntVals()).thenReturn(new int[0]);
		when(noTasks.getKeys()).thenReturn(new int[0]);
		when(client.getEnum(anyInt())).thenReturn(noTasks);
		when(clan.getName()).thenReturn("Slay Clan");
		when(clan.findMember(ME)).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME));
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(BotReply.recorded(null)));
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(BotReply.recorded(null)));
		doAnswer(invocation ->
		{
			Consumer<byte[]> onCaptured = invocation.getArgument(0);
			onCaptured.accept(PLAIN_SCREENSHOT);
			return null;
		}).when(screenshotService).capture(any());
		doAnswer(invocation ->
		{
			invocation.<Runnable>getArgument(0).run();
			return null;
		}).when(executor).execute(any(Runnable.class));
		when(progressStore.isCompleted(anyString())).thenAnswer(invocation -> completed.contains(invocation.<String>getArgument(0)));
		doAnswer(invocation -> completed.add(invocation.getArgument(0))).when(progressStore).markCompleted(anyString());
		doAnswer(invocation -> completed.remove(invocation.<String>getArgument(0))).when(progressStore).clearCompleted(anyString());
		when(progressStore.isJudgedFromGameData(anyString(), anyLong()))
			.thenAnswer(invocation -> judged.contains(judgementKey(invocation.getArgument(0), invocation.getArgument(1))));
		doAnswer(invocation -> judged.add(judgementKey(invocation.getArgument(0), invocation.getArgument(1))))
			.when(progressStore).markJudgedFromGameData(anyString(), anyLong());
		plugin.clock = () -> now;
		plugin.startUp();
	}

	@After
	public void tearDown()
	{
		pluginLogger().detachAppender(pluginLog);
		pluginLogger().setLevel(null);
		pluginLog.stop();
		plugin.shutDown();
	}

	@Test
	public void postsRaidWhenTimeAndKillCountArriveOnDifferentTicks()
	{
		tasks(task("lone-raider", "RAID:Chambers of Xeric*", "16:00", 1, false));

		chat("Team size: <col=ff0000>Solo</col> Duration:</col> <col=ff0000>15:00.00</col> Personal best: 14:00");
		tick++;
		chat("Your completed Chambers of Xeric count is: <col=ff0000>5</col>.");
		ticks(2);

		assertEquals(List.of("Lone Raider"), postedTasks());
	}

	@Test
	public void skipsSpeedTaskOverTheLimit()
	{
		tasks(task("lone-raider", "RAID:Chambers of Xeric*", "16:00", 1, false));

		chat("Team size: <col=ff0000>Solo</col> Duration:</col> <col=ff0000>16:00.20</col> Personal best: 14:00");
		chat("Your completed Chambers of Xeric count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void skipsCoxWhenFewerPlayersAreFoundThanTheTeamSize()
	{
		tasks(task("clan-raid", "RAID:Chambers of Xeric*", null, 0, true));
		when(participantReader.read(anyString())).thenReturn(List.of(ME));

		chat("Team size: <col=ff0000>2 players</col> Duration:</col> <col=ff0000>30:00.00</col> Personal best: 14:00");
		chat("Your completed Chambers of Xeric count is: <col=ff0000>5</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
	}

	@Test
	public void raidTaskPostNamesTheClanMembersInTheTeam()
	{
		tasks(task("clan-raid", "RAID:*", null, 0, true));
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(clan.findMember("Third")).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Raidbuddy", "Third"));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		assertEquals("Clanmate, Raidbuddy, Third", payload.getValue().getFields().get("Party"));
	}

	@Test
	public void bossTaskOutsideAnInstanceNamesNobody()
	{
		tasks(task("any-kill", "KILL:*", null, 0, false));
		when(worldView.isInstance()).thenReturn(false);
		when(clan.findMember("Bystander")).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Bystander"));

		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of("Any Kill"), postedTasks());
		assertNull(postedField("Party"));
	}

	@Test
	public void clanOnlyTaskNeedsEveryoneInTheClanWhileSoloTaskDoesNot()
	{
		tasks(task("clan-raid", "RAID:*", null, 0, true), task("any-raid", "RAID:*", null, 0, false));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of("Any Raid"), postedTasks());
	}

	@Test
	public void postsOneTimeTaskOnlyOnce()
	{
		TaskDefinition task = task("cave-runner", "KILL:TzTok-Jad", null, 0, false);
		task.setOnce(true);
		tasks(task);

		chat("Your TzTok-Jad kill count is: <col=ff0000>1</col>.");
		ticks(3);
		chat("Your TzTok-Jad kill count is: <col=ff0000>2</col>.");
		ticks(3);

		assertEquals(List.of("Cave Runner"), postedTasks());
	}

	@Test
	public void onlyLoginAfterLoggingInOrHoppingRefreshesTheConfig()
	{
		gameState(GameState.LOGGING_IN);
		gameState(GameState.LOADING);
		gameState(GameState.LOGGED_IN);
		gameState(GameState.LOADING);
		gameState(GameState.LOGGED_IN);
		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);

		verify(remoteConfigService, times(2)).refresh(any());
	}

	@Test
	public void capeAlreadyWornAtLoginIsPosted()
	{
		tasks(withItems(task("quest-completed", "EQUIP", null, 0, false), "Quest point cape"));
		wearing("Quest point cape");

		login();
		ticks(6);

		assertEquals(List.of("Quest Completed"), postedTasks());
		assertEquals(Set.of("quest-completed"), completed);
	}

	@Test
	public void postsEquipmentWornAfterTheFirstCheck()
	{
		tasks(withItems(task("quest-completed", "EQUIP", null, 0, false), "Quest point cape"));
		wearing();
		login();
		ticks(6);

		wearing("Quest point cape");
		plugin.onStatChanged(null);
		ticks(1);

		assertEquals(List.of("Quest Completed"), postedTasks());
	}

	@Test
	public void keepsUndeliveredPostForRetry()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(BotReply.undelivered(null)));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(pendingPostStore).add(any(), any(), anyBoolean());
	}

	@Test
	public void retriesThePostsKeptForTheAccountThatIsLoggedIn()
	{
		tasks();

		login();
		ticks(16);

		verify(pendingPostStore, atLeastOnce()).load(eq(1L), any());
		verify(pendingPostStore, never()).load(eq(2L), any());
	}

	@Test
	public void runsOneRetryRoundAtATime()
	{
		tasks();
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Old post"));
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(pending));
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(new CompletableFuture<>());

		login();
		ticks(16);
		login();
		ticks(16);

		verify(botClient, times(1)).send(eq(TARGET), resendOf(pending.getPayload()), (byte[]) any());
	}

	@Test
	public void startsANewRetryRoundOnceTheLastOneFinished()
	{
		tasks();
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Old post"));
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(pending));
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(BotReply.undelivered(null)));

		login();
		ticks(16);
		login();
		ticks(16);

		verify(botClient, times(2)).send(eq(TARGET), resendOf(pending.getPayload()), (byte[]) any());
	}

	@Test
	public void theSidePanelIsToldARetryRoundIsOverOnlyOnceItsKeptPostsHaveBeenSent()
	{
		tasks();
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Old post"));
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(pending));
		CompletableFuture<BotReply> reply = new CompletableFuture<>();
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(reply);
		ArgumentCaptor<RetryRounds> rounds = ArgumentCaptor.forClass(RetryRounds.class);
		verify(sidePanel).startUp(rounds.capture(), any());

		login();
		ticks(16);
		long finishedWhileSending = rounds.getValue().finished();
		reply.complete(BotReply.undelivered(null));

		assertEquals(0, finishedWhileSending);
		assertEquals(1, rounds.getValue().finished());
	}

	@Test
	public void releasesTheRetryLockWhenLoadingThePendingPostsFails()
	{
		tasks();
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Old post"));
		when(pendingPostStore.load(anyLong(), any())).thenThrow(new IllegalStateException("broken")).thenReturn(List.of(pending));

		login();
		ticks(16);
		login();
		ticks(16);

		verify(botClient, times(1)).send(eq(TARGET), resendOf(pending.getPayload()), (byte[]) any());
	}

	@Test
	public void enablingThePluginDuringLoadingStillRunsTheLoginChecks()
	{
		tasks(withItems(task("quest-completed", "EQUIP", null, 0, false), "Quest point cape"));
		wearing();
		when(client.getGameState()).thenReturn(GameState.LOADING);
		plugin.startUp();
		gameState(GameState.LOGGED_IN);
		ticks(6);

		wearing("Quest point cape");
		plugin.onStatChanged(null);
		ticks(1);

		assertEquals(List.of("Quest Completed"), postedTasks());
	}

	@Test
	public void postsANewCollectionLogItemNotSeenArrivingWithTheIdLookedUpByItsName()
	{
		tasks();
		ItemPrice vorki = new ItemPrice();
		vorki.setId(21992);
		vorki.setName("Vorki");
		when(itemManager.search("Vorki")).thenReturn(List.of(vorki));

		chat("New item added to your collection log: <col=ff0000>Vorki</col>");
		ticks(ClogUnlockPairing.WINDOW_TICKS);
		verify(botClient, never()).send(any(), any(), (byte[]) isNull());
		ticks(1);

		Map<String, String> fields = postedClogUnlock();
		assertEquals("Vorki", fields.get("Item"));
		assertEquals("21992", fields.get("Item id"));
		assertEquals("name", fields.get("Item id source"));
	}

	@Test
	public void postsANewCollectionLogItemWithTheIdOfTheDropThatArrivesJustAfterTheLine()
	{
		tasks();
		item(MEDALLION_FRAGMENT_BY_NAME, "Medallion fragment");
		item(SECOND_MEDALLION_FRAGMENT, "Medallion fragment");
		collectionLogHolds(MEDALLION_FRAGMENT_BY_NAME, SECOND_MEDALLION_FRAGMENT);
		ItemPrice byName = new ItemPrice();
		byName.setId(MEDALLION_FRAGMENT_BY_NAME);
		byName.setName("Medallion fragment");
		when(itemManager.search("Medallion fragment")).thenReturn(List.of(byName));

		chat("New item added to your collection log: <col=ff0000>Medallion fragment</col>");
		ticks(1);
		plugin.onLootReceived(new LootReceived("Moons of Peril", 0, LootRecordType.EVENT,
			List.of(new ItemStack(SECOND_MEDALLION_FRAGMENT, 1)), 1, null));

		Map<String, String> fields = postedClogUnlock();
		assertEquals(String.valueOf(SECOND_MEDALLION_FRAGMENT), fields.get("Item id"));
		assertEquals("received", fields.get("Item id source"));
	}

	@Test
	public void postsANewCollectionLogItemReceivedUnderALookAlikeIdWithTheIdTheFullLogListsItUnder()
	{
		tasks();
		item(MOTHERLODE_PROSPECTOR_HELMET, "Prospector helmet");
		item(VOLCANIC_PROSPECTOR_HELMET, "Prospector helmet");
		new CollectionLogCacheMock(client, itemManager)
			.logPages(new int[]{MOTHERLODE_PROSPECTOR_HELMET}, new int[]{VOLCANIC_PROSPECTOR_HELMET});
		inventory();

		inventory(new Item(VOLCANIC_PROSPECTOR_HELMET, 1));
		chat("New item added to your collection log: <col=ff0000>Prospector helmet</col>");

		Map<String, String> fields = postedClogUnlock();
		assertEquals(String.valueOf(MOTHERLODE_PROSPECTOR_HELMET), fields.get("Item id"));
		assertEquals("received", fields.get("Item id source"));
	}

	@Test
	public void postsANewCollectionLogItemBoughtIntoTheInventoryWithTheIdOfTheItemBought()
	{
		tasks();
		item(COINS, "Coins");
		item(BRIMHAVEN_GRACEFUL_HOOD, "Graceful hood");
		collectionLogHolds(BRIMHAVEN_GRACEFUL_HOOD);
		inventory(new Item(COINS, 100));

		inventory(new Item(COINS, 100), new Item(BRIMHAVEN_GRACEFUL_HOOD, 1));
		chat("New item added to your collection log: <col=ff0000>Graceful hood</col>");

		Map<String, String> fields = postedClogUnlock();
		assertEquals(String.valueOf(BRIMHAVEN_GRACEFUL_HOOD), fields.get("Item id"));
		assertEquals("received", fields.get("Item id source"));
	}

	@Test
	public void postsANewCollectionLogItemWithTheIdLookedUpByNameWhenOnlyASameNameItemOutsideTheLogIsTakenFromTheBank()
	{
		tasks();
		item(COINS, "Coins");
		item(BRIMHAVEN_GRACEFUL_HOOD, "Graceful hood");
		item(GRACEFUL_HOOD_OUTSIDE_THE_LOG, "Graceful hood");
		collectionLogHolds(BRIMHAVEN_GRACEFUL_HOOD);
		ItemPrice byName = new ItemPrice();
		byName.setId(BRIMHAVEN_GRACEFUL_HOOD);
		byName.setName("Graceful hood");
		when(itemManager.search("Graceful hood")).thenReturn(List.of(byName));
		inventory(new Item(COINS, 100));

		chat("New item added to your collection log: <col=ff0000>Graceful hood</col>");
		inventory(new Item(COINS, 100), new Item(GRACEFUL_HOOD_OUTSIDE_THE_LOG, 1));
		ticks(ClogUnlockPairing.WINDOW_TICKS + 1);

		Map<String, String> fields = postedClogUnlock();
		assertEquals(String.valueOf(BRIMHAVEN_GRACEFUL_HOOD), fields.get("Item id"));
		assertEquals("name", fields.get("Item id source"));
	}

	@Test
	public void rateLimitedResendsStopWhenThePluginIsSwitchedOffNotLaterWhenTheGameThreadPostsTheWaitingUnlock()
	{
		tasks();
		chat("New item added to your collection log: <col=ff0000>Vorki</col>");
		List<Runnable> gameThread = new ArrayList<>();
		doAnswer(invocation -> gameThread.add(invocation.getArgument(0))).when(clientThread).invoke(any(Runnable.class));

		plugin.shutDown();
		verify(botClient).cancelRetries();
		gameThread.forEach(Runnable::run);

		verify(botClient, times(1)).cancelRetries();
		assertEquals("Vorki", postedClogUnlock().get("Item"));
	}

	@Test
	public void newCollectionLogItemStillWaitingWhenThePluginIsSwitchedOffIsPostedOnlyOnTheGameThread()
	{
		tasks();
		chat("New item added to your collection log: <col=ff0000>Vorki</col>");
		List<Runnable> gameThread = new ArrayList<>();
		doAnswer(invocation -> gameThread.add(invocation.getArgument(0))).when(clientThread).invoke(any(Runnable.class));

		plugin.shutDown();
		boolean postedBeforeTheGameThreadRan = !posted("clog").isEmpty();
		gameThread.forEach(Runnable::run);

		assertFalse(postedBeforeTheGameThreadRan);
		assertEquals("Vorki", postedClogUnlock().get("Item"));
	}

	@Test
	public void newCollectionLogItemStillWaitingAtLogoutIsPostedOnceUnderTheAccountOfTheLine()
	{
		PostPayload unlock = clogLineWaitingWhileAnotherAccountLogsIn();

		assertEquals(ME, unlock.getAccount());
		assertEquals("1", unlock.getAccountHash());
	}

	@Test
	public void newCollectionLogItemStillWaitingAtLogoutIsPostedWithTheTimeAndLogSlotsOfTheLine()
	{
		PostPayload unlock = clogLineWaitingWhileAnotherAccountLogsIn();

		assertEquals("141", unlock.getFields().get("Log slots"));
		assertFalse(Instant.parse(unlock.getAt()).isAfter(clogLineArrivedBy));
	}

	private Instant clogLineArrivedBy;

	private PostPayload clogLineWaitingWhileAnotherAccountLogsIn()
	{
		tasks();
		when(client.getVarpValue(VarPlayerID.COLLECTION_COUNT)).thenReturn(141);
		chat("New item added to your collection log: <col=ff0000>Vorki</col>");
		clogLineArrivedBy = Instant.now();
		waitUntilTheClockPasses(clogLineArrivedBy);

		gameState(GameState.LOGIN_SCREEN);
		when(localPlayer.getName()).thenReturn("Other account");
		when(client.getAccountHash()).thenReturn(2L);
		when(client.getVarpValue(VarPlayerID.COLLECTION_COUNT)).thenReturn(900);
		login();
		ticks(ClogUnlockPairing.WINDOW_TICKS + 1);

		List<PostPayload> unlocks = posted("clog");
		assertEquals(1, unlocks.size());
		return unlocks.get(0);
	}

	@Test
	public void newCollectionLogItemStillWaitingWhenTheMemberHopsIsPostedAtOnceAndOnlyOnce()
	{
		tasks();
		chat("New item added to your collection log: <col=ff0000>Vorki</col>");

		gameState(GameState.HOPPING);
		assertEquals(1, posted("clog").size());

		login();
		ticks(ClogUnlockPairing.WINDOW_TICKS + 1);
		assertEquals(1, posted("clog").size());
	}

	@Test
	public void newCollectionLogItemStillWaitingWhenTheConnectionDropsIsPostedAtOnce()
	{
		tasks();
		chat("New item added to your collection log: <col=ff0000>Vorki</col>");

		gameState(GameState.CONNECTION_LOST);

		assertEquals(1, posted("clog").size());
	}

	@Test
	public void itemInTheFirstInventorySeenAfterAHopIsNotTakenAsTheNewCollectionLogItem()
	{
		tasks();
		item(COINS, "Coins");
		item(BRIMHAVEN_GRACEFUL_HOOD, "Graceful hood");
		inventory(new Item(COINS, 100));
		gameState(GameState.HOPPING);
		login();

		inventory(new Item(COINS, 100), new Item(BRIMHAVEN_GRACEFUL_HOOD, 1));
		chat("New item added to your collection log: <col=ff0000>Graceful hood</col>");
		ticks(ClogUnlockPairing.WINDOW_TICKS + 1);

		assertEquals("name", postedClogUnlock().get("Item id source"));
	}

	@Test
	public void postsEveryCombatAchievementToTheActivityWebhook()
	{
		tasks();

		chat("CA_ID:398|Congratulations, you've completed an easy combat task: @ach_comp@Into the Den of Giants</col> (1 point).");

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) isNull());
		Map<String, String> fields = payload.getValue().getFields();
		assertEquals("398", fields.get("Task id"));
		assertEquals("Easy", fields.get("Tier"));
	}

	@Test
	public void postsAClogSetTaskWhenTheOpenedLogHoldsEnoughOfItsItems()
	{
		TaskDefinition petHoarder = withItems(task("pet-hoarder", "CLOG", null, 0, false), "Vorki", "Olmlet", "Pet snakeling");
		petHoarder.setRequired(2);
		petHoarder.setOnce(true);
		tasks(petHoarder);
		login();

		openCollectionLogWith("Olmlet", "Bandos chestplate", "Pet snakeling");
		ticks(3);

		assertEquals(List.of("Pet Hoarder"), postedTasks());
		assertTrue(completed.contains("pet-hoarder"));
	}

	@Test
	public void postsNoClogSetTaskWhenTheOpenedLogHoldsTooFewOfItsItems()
	{
		TaskDefinition petHoarder = withItems(task("pet-hoarder", "CLOG", null, 0, false), "Vorki", "Olmlet", "Pet snakeling");
		petHoarder.setRequired(2);
		petHoarder.setOnce(true);
		tasks(petHoarder);
		login();

		openCollectionLogWith("Olmlet", "Bandos chestplate");
		ticks(3);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void keepsItemsAlreadyCountedForAClogSetTaskWhenTheOpenedLogLacksThem()
	{
		TaskDefinition petHoarder = withItems(task("pet-hoarder", "CLOG", null, 0, false), "Vorki", "Olmlet", "Pet snakeling");
		petHoarder.setRequired(3);
		petHoarder.setOnce(true);
		tasks(petHoarder);
		when(progressStore.loggedItems("pet-hoarder")).thenReturn(Set.of("Vorki"));
		login();

		openCollectionLogWith("Olmlet");
		ticks(3);

		verify(progressStore).saveLoggedItems("pet-hoarder", Set.of("Vorki", "Olmlet"));
	}

	@Test
	public void postsASingleItemClogTaskWithTheItemNamedWhenTheOpenedLogHoldsIt()
	{
		TaskDefinition fireCape = withItems(task("fire-cape", "CLOG", null, 0, false), "Fire cape");
		fireCape.setOnce(true);
		tasks(fireCape);
		login();

		openCollectionLogWith("Bandos chestplate", "Fire cape");
		ticks(3);

		assertEquals(List.of("Fire Cape"), postedTasks());
		assertEquals("Fire cape", postedField("Item"));
		assertTrue(completed.contains("fire-cape"));
	}

	@Test
	public void postsASingleItemClogTaskOnlyOnceWhenTheItemLaterArrivesInChatToo()
	{
		TaskDefinition fireCape = withItems(task("fire-cape", "CLOG", null, 0, false), "Fire cape");
		fireCape.setOnce(true);
		tasks(fireCape);
		login();

		openCollectionLogWith("Fire cape");
		ticks(3);
		chat("New item added to your collection log: <col=ff0000>Fire cape</col>");

		assertEquals(List.of("Fire Cape"), postedTasks());
	}

	@Test
	public void judgesARepeatableClogTaskOnlyPerNewItemNotOnTheOpenedLog()
	{
		TaskDefinition pets = withItems(task("new-pets", "CLOG", null, 0, false), "Vorki", "Olmlet", "Pet snakeling");
		pets.setRequired(2);
		tasks(pets);
		login();

		openCollectionLogWith("Olmlet", "Pet snakeling");
		ticks(3);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void leavesTheCollectionLogAloneWhenPostingIsOff()
	{
		tasks();
		when(config.enabled()).thenReturn(false);
		login();

		plugin.onScriptPostFired(new ScriptPostFired(CollectionLogCapture.COLLECTION_LOG_SETUP));

		verify(client, never()).runScript(anyInt());
	}

	@Test
	public void sendsStatusAndCaSnapshotAfterLogin()
	{
		tasks();
		EnumComposition empty = mock(EnumComposition.class);
		when(empty.getIntVals()).thenReturn(new int[0]);
		when(client.getEnum(anyInt())).thenReturn(empty);

		login();
		ticks(6);

		assertEquals(List.of("ca-snapshot", "status"), postedKinds());
	}

	@Test
	public void waitsWithStatusAndSnapshotsUntilTheGameHasSentTheAccountHash()
	{
		tasks();
		when(client.getAccountHash()).thenReturn(-1L);
		login();
		ticks(6);

		verify(botClient, never()).send(eq(TARGET), any(), (byte[]) any());

		when(client.getAccountHash()).thenReturn(1L);
		ticks(1);

		verify(botClient, times(2)).send(eq(TARGET), any(), (byte[]) any());
	}

	@Test
	public void waitsWithTheCaSnapshotUntilTheCacheHasLoadedTheTaskLists()
	{
		tasks();
		EnumComposition empty = mock(EnumComposition.class);
		when(empty.getIntVals()).thenReturn(new int[0]);
		when(client.getEnum(anyInt())).thenReturn(null);
		login();
		ticks(6);

		assertEquals(List.of("status"), postedKinds());

		when(client.getEnum(anyInt())).thenReturn(empty);
		ticks(1);

		assertEquals(List.of("status", "ca-snapshot"), postedKinds());
	}

	@Test
	public void sendsStatusAgainOnlyWhenACollectionLogOrCombatAchievementValueChanges()
	{
		tasks();
		login();
		ticks(6);
		assertEquals(1, postedCount("status"));

		plugin.onVarbitChanged(varbitChanged(VarbitID.CHAT_FILTER_ASSISTSYSTEM, -1));
		ticks(1);
		assertEquals(1, postedCount("status"));

		when(client.getVarbitValue(VarbitID.CA_TOTAL_TASKS_COMPLETED_EASY)).thenReturn(1);
		plugin.onVarbitChanged(varbitChanged(VarbitID.CA_TOTAL_TASKS_COMPLETED_EASY, -1));
		ticks(1);
		assertEquals(2, postedCount("status"));
	}

	@Test
	public void postsANewPersonalBestWithScreenshotToThePbWebhook()
	{
		tasks();

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		Map<String, String> fields = payload.getValue().getFields();
		assertEquals("Zulrah", fields.get("Boss"));
		assertEquals("0:55", fields.get("Time"));
		assertEquals("yes", fields.get("New"));
	}

	@Test
	public void postsTheFirstKillAtAScaleButNeverTheGamesStoredBestForTheBoss()
	{
		tasks();
		login();

		chat("Fight duration: <col=ff0000>1:10</col>. Personal best: 0:55");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		List<PostPayload> bests = posted("pb");
		assertEquals(1, bests.size());
		Map<String, String> fastest = bests.get(0).getFields();
		assertEquals("no", fastest.get("New"));
		assertEquals("1:10", fastest.get("Time"));
		assertEquals("1", fastest.get("Team size"));
		assertEquals("no", fastest.get("Stored best"));

		chat("Fight duration: <col=ff0000>1:12</col>. Personal best: 0:55");
		chat("Your Zulrah kill count is: <col=ff0000>11</col>.");
		ticks(3);
		login();
		chat("Fight duration: <col=ff0000>1:12</col>. Personal best: 0:55");
		chat("Your Zulrah kill count is: <col=ff0000>12</col>.");
		ticks(3);

		assertEquals(1, postedCount("pb"));
	}

	@Test
	public void postsNothingForARaidWithoutANewRecordEvenAsTheFirstRaidAfterLogin()
	{
		tasks();
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Raidbuddy"));
		login();

		chat("Tombs of Amascut: Expert Mode challenge completion time: <col=ff0000>28:38</col>. Personal best: 26:43");
		chat("Tombs of Amascut total completion time: <col=ff0000>31:30.00</col>. Personal best: 29:57.60");
		chat("Your completed Tombs of Amascut: Expert Mode count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(0, postedCount("pb"));
	}

	@Test
	public void reportsAFasterKillAtTheSameScaleEvenWhenTheGameKnowsABetterTime()
	{
		tasks();

		chat("Fight duration: <col=ff0000>5:57</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>10</col>.");
		ticks(3);
		chat("Fight duration: <col=ff0000>5:40</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>11</col>.");
		ticks(3);

		List<PostPayload> bests = posted("pb");
		assertEquals(2, bests.size());
		Map<String, String> faster = bests.get(1).getFields();
		assertEquals("no", faster.get("New"));
		assertEquals("5:40", faster.get("Time"));
	}

	@Test
	public void aNewPbSeasonInTheClanConfigReportsTheFirstKillAgainEvenWhenLastSeasonWasFaster()
	{
		tasks();
		chat("Fight duration: <col=ff0000>5:40</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>10</col>.");
		ticks(3);
		chat("Fight duration: <col=ff0000>5:57</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>11</col>.");
		ticks(3);
		assertEquals(1, postedCount("pb"));

		remoteConfig.setPbSeasonStart("2026-11-16");
		chat("Fight duration: <col=ff0000>5:57</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>12</col>.");
		ticks(3);

		List<PostPayload> bests = posted("pb");
		assertEquals(2, bests.size());
		assertEquals("5:57", bests.get(1).getFields().get("Time"));
	}

	@Test
	public void endingThePbSeasonGoesBackToTheKillsRememberedSinceInstall()
	{
		tasks();
		chat("Fight duration: <col=ff0000>5:40</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>10</col>.");
		ticks(3);
		remoteConfig.setPbSeasonStart("2026-11-16");
		chat("Fight duration: <col=ff0000>5:57</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>11</col>.");
		ticks(3);
		assertEquals(2, postedCount("pb"));

		remoteConfig.setPbSeasonStart("");
		chat("Fight duration: <col=ff0000>5:57</col>. Personal best: 3:09");
		chat("Your Yama kill count is: <col=ff0000>12</col>.");
		ticks(3);

		assertEquals(2, postedCount("pb"));
	}

	@Test
	public void sendsStoredPersonalBestsAfterLogin()
	{
		tasks();
		when(configManager.getRSProfileKey()).thenReturn("rsprofile.abc");
		when(configManager.getRSProfileConfigurationKeys("personalbest", "rsprofile.abc", "")).thenReturn(List.of("zulrah"));
		when(configManager.getRSProfileConfiguration("personalbest", "zulrah", double.class)).thenReturn(55.0);

		login();
		ticks(6);

		List<PostPayload> snapshots = posted("pb-snapshot");
		assertEquals(1, snapshots.size());
		assertTrue(gson.toJson(snapshots.get(0).getEntries()).contains("\"boss\":\"zulrah\""));
	}

	@Test
	public void storedBestsSentAfterLoginCarryTheToaTotalRecordInsteadOfRuneLitesChallengeTime()
	{
		tasks();
		storedPersonalBests(Map.of("zulrah", 55.0, "tombs of amascut expert mode 3 players", 1603.0));
		when(participantReader.toaTeamSize()).thenReturn(3);
		login();

		finishExpertToaWithATotalRecordOf2957();
		login();
		ticks(6);

		String entries = latestStoredBests();
		assertTrue(entries.contains("\"boss\":\"zulrah\""));
		assertFalse(entries.contains("\"boss\":\"tombs of amascut expert mode 3 players\""));
		assertTrue(entries.contains("{\"boss\":\"tombs of amascut expert mode 3 players total\",\"seconds\":1797.6,\"time\":\"29:57.60\"}"));
	}

	@Test
	public void aToaTotalRecordOnASeasonalWorldIsNotSentWithTheMainGameStoredBests()
	{
		tasks();
		storedPersonalBests(Map.of("zulrah", 55.0));
		when(participantReader.toaTeamSize()).thenReturn(3);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.SEASONAL));
		login();

		finishExpertToaWithATotalRecordOf2957();
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		login();
		ticks(6);

		assertFalse(latestStoredBests().contains("tombs of amascut"));
	}

	@Test
	public void aToaTotalRecordIsNotSentWhenTheGameShowsNoPartyToTellTheTeamSize()
	{
		tasks();
		storedPersonalBests(Map.of("zulrah", 55.0));
		when(participantReader.toaTeamSize()).thenReturn(0);
		login();

		finishExpertToaWithATotalRecordOf2957();
		login();
		ticks(6);

		assertFalse(latestStoredBests().contains("tombs of amascut"));
	}

	@Test
	public void aOneTimeToaTaskIsStillJudgedFromRuneLitesStoredBestThatTheStoredBestsSentLeaveOut()
	{
		TaskDefinition task = task("desert-dash", "RAID:Tombs of Amascut: Expert Mode", null, 0, false);
		task.setOnce(true);
		tasks(task);
		storedPersonalBest("tombs of amascut expert mode solo", 1400.0);

		login();
		ticks(6);

		assertEquals(List.of("Desert Dash"), postedTasks());
		assertFalse(latestStoredBests().contains("tombs of amascut"));
	}

	@Test
	public void aNewToaTotalRecordSendsTheStoredBestsAgainAtTheNextLogin()
	{
		tasks();
		storedPersonalBests(Map.of("zulrah", 55.0));
		when(participantReader.toaTeamSize()).thenReturn(1);
		login();
		ticks(6);
		login();
		ticks(6);
		assertEquals(1, postedCount("pb-snapshot"));

		chat("Tombs of Amascut total completion time: <col=ff0000>25:00</col> (new personal best)");
		chat("Your completed Tombs of Amascut count is: <col=ff0000>10</col>.");
		ticks(3);
		login();
		ticks(6);

		List<PostPayload> snapshots = posted("pb-snapshot");
		assertEquals(2, snapshots.size());
		assertTrue(gson.toJson(snapshots.get(1).getEntries()).contains("\"boss\":\"tombs of amascut solo total\""));
	}

	@Test
	public void countsTheClanmatesAtTheBossAsTheTeamSizeAndNamesThem()
	{
		tasks();
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Raidbuddy"));

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		Map<String, String> fields = payload.getValue().getFields();
		assertEquals("2", fields.get("Team size"));
		assertEquals(ME + ", Raidbuddy", fields.get("Party"));
	}

	@Test
	public void takesTheTeamSizeFromTheGameWhenItPrintsOne()
	{
		tasks();
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(clan.findMember("Thirdmate")).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Raidbuddy", "Thirdmate"));

		chat("Team size: <col=ff0000>3 players</col> Duration:</col> <col=ff0000>30:00.00</col> (new personal best)");
		chat("Your completed Chambers of Xeric count is: <col=ff0000>5</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		assertEquals("3", payload.getValue().getFields().get("Team size"));
	}

	@Test
	public void postsNoChambersPersonalBestWhenFewerPlayersAreFoundThanTheGamesTeamSize()
	{
		tasks();
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Raidbuddy"));

		chat("Team size: <col=ff0000>3 players</col> Duration:</col> <col=ff0000>30:00.00</col> (new personal best)");
		chat("Your completed Chambers of Xeric count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(0, postedCount("pb"));
	}

	@Test
	public void postsAFracturedArchiveTaskFromTheTotalTimeAndTheGamesPartyList()
	{
		tasks(task("archive-crew", "RAID:Fractured Archive", "20:00", 3, true));
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(clan.findMember("Third")).thenReturn(mock(ClanMember.class));
		when(participantReader.read("RAID:Fractured Archive")).thenReturn(List.of(ME, "Raidbuddy", "Third"));

		chat("Challenge complete: Ocellus. Duration: <col=ef1020>8:50.40</col>. Total: <col=ef1020>19:07.80</col>. Personal best: 7:52.20");
		chat("The Fractured Archive: Total completion time: <col=ef1020>19:07.80</col>. Personal best: 18:41.40");
		chat("Your completed Fractured Archive count is: <col=ff0000>56</col>.");
		ticks(3);

		assertEquals(List.of("Archive Crew"), postedTasks());
	}

	@Test
	public void postsNothingForContentTheClanHasSwitchedOff()
	{
		tasks(task("archive-crew", "RAID:Fractured Archive", "20:00", 3, true), task("any-raid", "RAID:*", null, 0, false));
		remoteConfig.setIgnoredContent(List.of("Fractured Archive"));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, "Raidbuddy", "Third"));
		when(clan.findMember(anyString())).thenReturn(mock(ClanMember.class));

		chat("The Fractured Archive: Total completion time: <col=ef1020>2:25.80</col> (new personal best)");
		chat("Your completed Fractured Archive count is: <col=ff0000>1</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
	}

	@Test
	public void postsAYamaContractWhenTheGameSaysItIsFulfilled()
	{
		tasks(task("severance", "CONTRACT:Contract of Divine Severance", null, 0, false));

		chat("Contract of divine severance, fulfilled.");
		ticks(2);

		assertEquals(List.of("Severance"), postedTasks());
	}

	@Test
	public void postsAYamaContractThatLeftTheInventoryWhenYamaIsKilled()
	{
		tasks(task("severance", "CONTRACT:Contract of Divine Severance", null, 0, false));

		inventoryHolding("Contract of Divine Severance", "Shark");
		inventoryHolding("Shark");
		chat("Your Yama success count is: <col=ff0000>12</col>.");
		ticks(2);

		assertEquals(List.of("Severance"), postedTasks());
	}

	@Test
	public void postsAYamaContractTakenFromANotedStackWhenYamaIsKilled()
	{
		tasks(task("severance", "CONTRACT:Contract of Divine Severance", null, 0, false));

		inventoryStack("Contract of Divine Severance", 2);
		inventoryStack("Contract of Divine Severance", 1);
		chat("Your Yama success count is: <col=ff0000>12</col>.");
		ticks(2);

		assertEquals(List.of("Severance"), postedTasks());
	}

	@Test
	public void postsNothingWhenYamaIsKilledAfterUsingAContractTheClanHasSwitchedOff()
	{
		tasks(task("severance", "CONTRACT:Contract of Divine Severance", null, 0, false));
		remoteConfig.setIgnoredContent(List.of("Contract of Divine Severance"));

		inventoryHolding("Contract of Divine Severance", "Shark");
		inventoryHolding("Shark");
		chat("Your Yama success count is: <col=ff0000>12</col>.");
		ticks(2);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void postsNothingForAYamaContractTheClanHasSwitchedOff()
	{
		tasks(task("severance", "CONTRACT:Contract of Divine Severance", null, 0, false));
		remoteConfig.setIgnoredContent(List.of("Contract of Divine Severance"));

		chat("Contract of divine severance, fulfilled.");
		ticks(2);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void keepsPostingOtherContentWhenOneRaidIsSwitchedOff()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		remoteConfig.setIgnoredContent(List.of("Fractured Archive"));

		chat("Tombs of Amascut total completion time: <col=ff0000>25:00</col> (new personal best)");
		chat("Your completed Tombs of Amascut count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of("Any Raid"), postedTasks());
	}

	@Test
	public void postsAFracturedArchivePersonalBestWithTheTotalTimeAndTeamSize()
	{
		tasks();
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(clan.findMember("Third")).thenReturn(mock(ClanMember.class));
		when(participantReader.read("RAID:Fractured Archive")).thenReturn(List.of(ME, "Raidbuddy", "Third"));

		chat("The Fractured Archive: Total completion time: <col=ef1020>2:25.80</col> (new personal best)");
		chat("Your completed Fractured Archive count is: <col=ff0000>1</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		Map<String, String> fields = payload.getValue().getFields();
		assertEquals("Fractured Archive", fields.get("Boss"));
		assertEquals("2:25.80", fields.get("Time"));
		assertEquals("total", fields.get("Time type"));
		assertEquals("3", fields.get("Team size"));
		assertEquals("yes", fields.get("New"));
	}

	@Test
	public void postsNoFracturedArchivePersonalBestWhenFewerNamesAreReadThanTheGamesPartySlots()
	{
		tasks(task("any-raid", "RAID:*", null, 0, true));
		when(clan.findMember("Raidbuddy")).thenReturn(mock(ClanMember.class));
		when(participantReader.read("RAID:Fractured Archive")).thenReturn(List.of(ME, "Raidbuddy"));
		when(participantReader.gamesTeamSize("RAID:Fractured Archive")).thenReturn(3);

		chat("The Fractured Archive: Total completion time: <col=ef1020>2:25.80</col> (new personal best)");
		chat("Your completed Fractured Archive count is: <col=ff0000>1</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
	}

	@Test
	public void postsNoRaidPersonalBestWhenAnOutsiderWasInTheParty()
	{
		tasks();
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Tombs of Amascut total completion time: <col=ff0000>25:00</col> (new personal best)");
		chat("Your completed Tombs of Amascut count is: <col=ff0000>10</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
	}

	@Test
	public void raidPersonalBestWithAnOutsiderIsNotPostedAndTheLogNamesWhoWasNotFound()
	{
		pluginLogger().setLevel(Level.DEBUG);
		tasks();
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Tombs of Amascut total completion time: <col=ff0000>25:00</col> (new personal best)");
		chat("Your completed Tombs of Amascut count is: <col=ff0000>10</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
		assertEquals(List.of("Personal best at Tombs of Amascut not posted: only clan teams count, ["
				+ OUTSIDER + "] not found in the clan list, party was [" + ME + ", " + OUTSIDER + "]"),
			logLinesContaining("only clan teams count"));
	}

	@Test
	public void clanOnlyRaidTaskWithAnOutsiderIsNotPostedAndTheLogNamesWhoWasNotFound()
	{
		tasks(task("any-raid", "RAID:*", null, 0, true));
		when(clan.getMembers()).thenReturn(List.of(mock(ClanMember.class), mock(ClanMember.class)));
		raidPartyOf(ME, "Raidbuddy", OUTSIDER);

		chat("Theatre of Blood total completion time: <col=ff0000>25:00</col>");
		chat("Your completed Theatre of Blood count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of(), postedTasks());
		assertEquals(List.of("Not posted RAID:Theatre of Blood: [" + OUTSIDER
				+ "] not found in the clan list of 2 members, party was [" + ME + ", Raidbuddy, " + OUTSIDER + "]"),
			logLinesContaining("Not posted RAID:"));
	}

	private List<String> logLinesContaining(String text)
	{
		return pluginLog.list.stream()
			.map(ILoggingEvent::getFormattedMessage)
			.filter(message -> message.contains(text))
			.collect(Collectors.toList());
	}

	@Test
	public void postsNoBossPersonalBestWithAStrangerInTheInstance()
	{
		tasks();
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
	}

	@Test
	public void postsNoBossPersonalBestOutsideAnInstance()
	{
		tasks();
		when(worldView.isInstance()).thenReturn(false);

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertTrue(postedTasksDropsAndBests().isEmpty());
	}

	@Test
	public void postsASoloKillOnAnOpenWorldWhenTheGameCountsTheTeamItself()
	{
		tasks();
		when(worldView.isInstance()).thenReturn(false);
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Team size: <col=ff0000>Solo</col> Fight duration: <col=ff0000>16:00</col> (new personal best)");
		chat("Your Nightmare kill count is: <col=ff0000>10</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		assertEquals("1", payload.getValue().getFields().get("Team size"));
	}

	@Test
	public void postsASoloKillAmongBystandersInTheArenaWhenTheGameCountsTheTeamItself()
	{
		tasks();
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Team size: <col=ff0000>Solo</col> Fight duration: <col=ff0000>16:00</col> (new personal best)");
		chat("Your Nightmare kill count is: <col=ff0000>10</col>.");
		ticks(3);

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		assertEquals("1", payload.getValue().getFields().get("Team size"));
	}

	@Test
	public void sendsNoStoredPersonalBestsBeforeRuneLiteKnowsTheGameProfile()
	{
		tasks();
		when(configManager.getRSProfileKey()).thenReturn(null);

		login();
		ticks(6);

		assertEquals(0, postedCount("pb-snapshot"));
	}

	@Test
	public void resendsAKeptPostToTheBotAddressCurrentlyInTheSettings()
	{
		tasks();
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Kept clog"));
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(pending));
		when(config.botUrl()).thenReturn("https://moved.example/api/v1/posts");

		login();
		ticks(16);

		verify(botClient).send(eq(new BotTarget("https://moved.example/api/v1/posts", TOKEN)), resendOf(pending.getPayload()), (byte[]) any());
	}

	@Test
	public void resendsKeptPostsToTheNewAddressAsSoonAsTheBotUrlIsChanged()
	{
		tasks();
		login();
		ticks(16);
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Kept clog"));
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(pending));
		when(config.botUrl()).thenReturn("https://moved.example/api/v1/posts");

		ConfigChanged change = new ConfigChanged();
		change.setGroup(SlayClanConfig.GROUP);
		change.setKey(SlayClanConfig.BOT_URL_KEY);
		plugin.onConfigChanged(change);
		ArgumentCaptor<Runnable> followUp = ArgumentCaptor.forClass(Runnable.class);
		verify(executor).schedule(followUp.capture(), anyLong(), any());
		followUp.getValue().run();

		verify(botClient).send(eq(new BotTarget("https://moved.example/api/v1/posts", TOKEN)), resendOf(pending.getPayload()), (byte[]) any());
	}

	@Test
	public void postsToTheBotUrlWithoutTheSpacesAroundIt()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(config.botUrl()).thenReturn("  " + API + " ");

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of("Any Raid"), postedTasks());
	}

	@Test
	public void postsNothingToAPlainHttpBotUrlOnAnotherComputer()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(config.botUrl()).thenReturn("http://bot.example/api/v1/posts");

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(botClient, never()).send(any(), any(), (byte[]) any());
	}

	@Test
	public void postsNothingAndSaysSoInChatOnADeadmanWorld()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.DEADMAN));

		login();
		ticks(16);
		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(botClient, never()).send(any(), any(), (byte[]) any());
		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: posts are paused on this world type and sent when you are back on a normal world."), isNull());
	}

	@Test
	public void stopsPostingAfterHoppingToADeadmanWorldAndResumesBackOnMainGame()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		login();
		ticks(16);

		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.DEADMAN));
		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);
		ticks(16);
		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);
		assertEquals(List.of(), postedTasks());
		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: posts are paused on this world type and sent when you are back on a normal world."), isNull());

		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);
		ticks(16);
		chat("Your completed Theatre of Blood count is: <col=ff0000>6</col>.");
		ticks(3);
		assertEquals(List.of("Any Raid"), postedTasks());
	}

	@Test
	public void aTaskPostWhoseScreenshotFailedTellsStaffAndWarnsThePlayer()
	{
		doAnswer(invocation ->
		{
			Consumer<byte[]> onCaptured = invocation.getArgument(0);
			onCaptured.accept(null);
			return null;
		}).when(screenshotService).capture(any());
		tasks(task("any-raid", "RAID:*", null, 0, false));
		login();
		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		PostPayload task = posted("task").get(0);
		assertEquals("screenshot_failed", task.getFields().get("Problems"));
		assertEquals(PluginVersion.VERSION, task.getFields().get("Plugin version"));
		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("the screenshot failed, the post goes to the clan without one"), isNull());
	}

	@Test
	public void aTaskPostWithAScreenshotCarriesNoProblems()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		login();
		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertFalse(posted("task").get(0).getFields().containsKey("Problems"));
	}

	@Test
	public void taskAndPersonalBestPostsCarryTheGamesAccountIdSoARenameCanBeRecognised()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		login();
		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);
		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals("1", posted("task").get(0).getAccountHash());
		assertEquals("1", posted("pb").get(0).getAccountHash());
	}

	@Test
	public void postsNothingAndAsksForTheBotUrlInChatWhenTheSettingIsEmpty()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(config.botUrl()).thenReturn("");

		login();
		ticks(16);
		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(botClient, never()).send(any(), any(), (byte[]) any());
		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("clan bot URL"), isNull());
	}

	@Test
	public void aRejectedTokenIsSaidOncePerLoginHoweverManyPostsItStops()
	{
		tasks();
		when(botClient.send(any(), any(), (byte[]) any()))
			.thenReturn(CompletableFuture.completedFuture(BotReply.blocked(BotReply.Blocker.TOKEN_REJECTED, "Token not accepted.")));

		login();
		ticks(6);
		chat("New item added to your collection log: <col=ff0000>Vorki</col>");
		ticks(ClogUnlockPairing.WINDOW_TICKS + 1);

		verify(client, times(1)).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Token not accepted."), isNull());
		verify(pendingPostStore).add(any(), any(), anyBoolean());
	}

	@Test
	public void saysARecordedPostInTheNormalChatColour()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(botClient.send(any(), any(), (byte[]) any()))
			.thenReturn(CompletableFuture.completedFuture(BotReply.recorded("Clan task Any Raid (Easy) sent to staff for review.")));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			eq("Slay Clan: Clan task Any Raid (Easy) sent to staff for review."), isNull());
	}

	@Test
	public void saysARecordedPostWithANoteInRed()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(botClient.send(any(), any(), (byte[]) any()))
			.thenReturn(CompletableFuture.completedFuture(BotReply.recorded("Clan task Any Raid (Easy) not sent for review: it is already approved.")));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			eq("<col=ff0000>Slay Clan: Clan task Any Raid (Easy) not sent for review: it is already approved.</col>"), isNull());
	}

	@Test
	public void saysInChatWhatTheBotAnsweredAboutAPost()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(botClient.send(any(), any(), (byte[]) any()))
			.thenReturn(CompletableFuture.completedFuture(BotReply.refused("Not recorded: already completed.", "already completed.")));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			eq("<col=ff0000>Slay Clan: Not recorded: already completed.</col>"), isNull());
		verify(pendingPostStore, never()).add(any(), any(), anyBoolean());
	}

	@Test
	public void aPbTooSlowForTheBoardStaysOutOfTheChatByDefault()
	{
		tasks();
		botFindsEveryPbTooSlowForTheBoard("Personal best 0:55.00 at Zulrah not sent to the board: under the board minimum.");

		login();
		killWithNewPersonalBest();

		assertEquals(1, posted("pb").size());
		verify(client, never()).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("under the board minimum."), isNull());
	}

	@Test
	public void aPbTooSlowForTheBoardShowsWhenAllPbAnswersAreChosen()
	{
		choosingPbAnswers(PbAnswersInChat.ALL);
		botFindsEveryPbTooSlowForTheBoard("Personal best 0:55.00 at Zulrah not sent to the board: under the board minimum.");

		loginAndKillWithNewPersonalBest();

		assertChatShows("Slay Clan: Personal best 0:55.00 at Zulrah not sent to the board: under the board minimum.");
	}

	@Test
	public void aPbRefusedForAMissingScreenshotShowsByDefault()
	{
		tasks();
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(
			BotReply.refused("Personal best not recorded: the screenshot is missing.", "the screenshot is missing.").withAnswerToPbPost(true)));

		login();
		killWithNewPersonalBest();

		verify(client, atLeastOnce()).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: Personal best not recorded: the screenshot is missing."), isNull());
	}

	@Test
	public void aPbSentForReviewIsConfirmedInTheChatByDefault()
	{
		tasks();
		botAnswersEveryPbSaying(BotReply.recorded("Personal best 0:55.00 at Zulrah sent for review."));

		login();
		killWithNewPersonalBest();

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: Personal best 0:55.00 at Zulrah sent for review."), isNull());
	}

	@Test
	public void noPbAnswerShowsInTheChatWhenNoneIsChosenNotEvenTheReceiptForAPbSentForReview()
	{
		tasks();
		when(config.pbAnswersInChat()).thenReturn(PbAnswersInChat.NONE);
		botAnswersEveryPbSaying(BotReply.recorded("Personal best 0:55.00 at Zulrah sent for review."));

		login();
		killWithNewPersonalBest();

		assertEquals(1, posted("pb").size());
		verify(client, never()).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Personal best 0:55.00 at Zulrah sent for review."), isNull());
	}

	@Test
	public void aPbTooSlowForTheBoardStaysOutOfTheChatWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botFindsEveryPbTooSlowForTheBoard("Personal best 0:55.00 at Zulrah not sent to the board: under the board minimum.");

		loginAndKillWithNewPersonalBest();

		assertChatNeverShows("under the board minimum.");
	}

	@Test
	public void aPbAtABossWithoutABoardStaysOutOfTheChatWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botAnswersEveryPbSaying(BotReply.recorded("Personal best 0:55.00 at Zulrah not sent to the board: Zulrah is not on the PB board."));

		loginAndKillWithNewPersonalBest();

		assertChatNeverShows("Zulrah is not on the PB board.");
	}

	@Test
	public void aPbRefusedForAMissingScreenshotStillShowsWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botAnswersEveryPbSaying(BotReply.refused("Personal best not recorded: the screenshot is missing.", "the screenshot is missing."));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Slay Clan: Personal best not recorded: the screenshot is missing.");
	}

	@Test
	public void aPbRefusedBecauseTheNameIsNotInTheClanSheetStillShowsWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botAnswersEveryPbSaying(BotReply.refused("Personal best not recorded: Clanmate is not in the clan sheet.", "Clanmate is not in the clan sheet."));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Slay Clan: Personal best not recorded: Clanmate is not in the clan sheet.");
	}

	@Test
	public void aPbWaitingForTheMembersAnswerInDiscordStillShowsWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botAnswersEveryPbSaying(BotReply.awaitingMember("Personal best 0:55.00 at Zulrah: answer the bot's question in Discord to finish."));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Slay Clan: Personal best 0:55.00 at Zulrah: answer the bot's question in Discord to finish.");
	}

	@Test
	public void aClanTaskAnswerStillShowsInTheChatWhenNoneIsChosen()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(config.pbAnswersInChat()).thenReturn(PbAnswersInChat.NONE);
		botRecordsEveryPostSaying("Clan task Any raid (Easy) sent for review.");

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: Clan task Any raid (Easy) sent for review."), isNull());
	}

	@Test
	public void aRejectedTokenOnAPbIsStillSaidOnceInTheChatWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botAnswersEveryPost(payload -> PostKind.PB.getName().equals(payload.getKind())
			? BotReply.blocked(BotReply.Blocker.TOKEN_REJECTED, "Token not accepted.") : BotReply.recorded(null));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Slay Clan: Token not accepted.");
	}

	@Test
	public void aPbWithATooLargeScreenshotStillTellsToSubmitItByHandWhenNoneIsChosen()
	{
		choosingPbAnswers(PbAnswersInChat.NONE);
		botAnswersEveryPost(payload -> PostKind.PB.getName().equals(payload.getKind())
			? BotReply.refused("Not sent: the screenshot was too large for the clan bot. Submit it by hand in Discord.", null) : BotReply.recorded(null));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Submit it by hand in Discord.");
	}

	@Test
	public void aPbRefusedForAMissingScreenshotShowsWhenAllPbAnswersAreChosen()
	{
		choosingPbAnswers(PbAnswersInChat.ALL);
		botAnswersEveryPbSaying(BotReply.refused("Personal best not recorded: the screenshot is missing.", "the screenshot is missing."));

		loginAndKillWithNewPersonalBest();

		assertChatShows("the screenshot is missing.");
	}

	@Test
	public void aPbSentForReviewIsConfirmedInTheChatWhenAllPbAnswersAreChosen()
	{
		choosingPbAnswers(PbAnswersInChat.ALL);
		botAnswersEveryPbSaying(BotReply.recorded("Personal best 0:55.00 at Zulrah sent for review."));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Personal best 0:55.00 at Zulrah sent for review.");
	}

	@Test
	public void aPbAtABossWithoutABoardShowsWhyWhenAllPbAnswersAreChosen()
	{
		choosingPbAnswers(PbAnswersInChat.ALL);
		botAnswersEveryPbSaying(BotReply.recorded("Personal best 0:55.00 at Zulrah not sent to the board: Zulrah is not on the PB board."));

		loginAndKillWithNewPersonalBest();

		assertChatShows("Zulrah is not on the PB board.");
	}

	private void choosingPbAnswers(PbAnswersInChat choice)
	{
		tasks();
		when(config.pbAnswersInChat()).thenReturn(choice);
	}

	private void loginAndKillWithNewPersonalBest()
	{
		login();
		killWithNewPersonalBest();
	}

	private void assertChatShows(String text)
	{
		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""), contains(text), isNull());
	}

	private void assertChatNeverShows(String text)
	{
		verify(client, never()).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""), contains(text), isNull());
	}

	@Test
	public void aPbAtABossWithoutABoardShowsWhyInTheChat()
	{
		tasks();
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(
			BotReply.recorded("Personal best 0:55.00 at Zulrah not sent to the board: Zulrah is not on the PB board.").withAnswerToPbPost(true)));

		login();
		killWithNewPersonalBest();

		verify(client, atLeastOnce()).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: Personal best 0:55.00 at Zulrah not sent to the board: Zulrah is not on the PB board."), isNull());
	}

	@Test
	public void aKeptPbAnsweredTooSlowForTheBoardOnRetryStaysOutOfTheChat()
	{
		tasks();
		PendingPost pending = new PendingPost(Instant.now().toString(), payload("Kept PB").withKind("pb"));
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(pending));
		botFindsEveryPbTooSlowForTheBoard("Personal best 0:55.00 at Zulrah not sent to the board: under the board minimum.");

		login();
		ticks(16);

		verify(botClient).send(any(), resendOf(pending.getPayload()), (byte[]) any());
		verify(client, never()).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("under the board minimum."), isNull());
	}

	@Test
	public void aClanTaskTheBotDidNotSendForReviewStillShowsInTheChat()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		botRecordsEveryPostSaying("Clan task Any raid (Easy) not sent for review: you cannot get points for this task right now.");

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			contains("Slay Clan: Clan task Any raid (Easy) not sent for review: you cannot get points for this task right now."), isNull());
	}

	private void botFindsEveryPbTooSlowForTheBoard(String message)
	{
		botAnswersEveryPost(payload -> PostKind.PB.getName().equals(payload.getKind()) ? BotReply.pbTooSlowForTheBoard(message) : BotReply.recorded(null));
	}

	private void botAnswersEveryPbSaying(BotReply pbAnswer)
	{
		botAnswersEveryPost(payload -> PostKind.PB.getName().equals(payload.getKind()) ? pbAnswer.withAnswerToPbPost(true) : BotReply.recorded(null));
	}

	private void botRecordsEveryPostSaying(String message)
	{
		botAnswersEveryPost(payload -> isFeed(payload) ? BotReply.recorded(null) : BotReply.recorded(message));
	}

	private static boolean isFeed(PostPayload payload)
	{
		return PostKind.find(payload.getKind()).map(PostKind::isFeed).orElse(false);
	}

	private void botAnswersEveryPost(java.util.function.Function<PostPayload, BotReply> answer)
	{
		when(botClient.send(any(), any(), (byte[]) any())).thenAnswer(invocation ->
			CompletableFuture.completedFuture(answer.apply(invocation.getArgument(1))));
	}

	private void killWithNewPersonalBest()
	{
		ticks(16);
		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);
	}

	@Test
	public void oneTimeTaskRefusedForTheMembersSetupPostsAgainAfterTheNextLogin()
	{
		TaskDefinition task = task("cave-runner", "KILL:TzTok-Jad", null, 0, false);
		task.setOnce(true);
		tasks(task);
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(BotReply.refused(
			"Clan task not recorded: Me is not listed as your account in SC Members.", "Me is not listed as your account in SC Members.")));

		chat("Your TzTok-Jad kill count is: <col=ff0000>1</col>.");
		ticks(3);
		chat("Your TzTok-Jad kill count is: <col=ff0000>2</col>.");
		ticks(3);

		assertEquals(List.of("Cave Runner"), postedTasks());
		assertFalse(completed.contains("cave-runner"));

		login();
		chat("Your TzTok-Jad kill count is: <col=ff0000>3</col>.");
		ticks(3);

		assertEquals(List.of("Cave Runner", "Cave Runner"), postedTasks());
	}

	@Test
	public void oneTimeTaskTheMemberAlreadyHoldsStaysDone()
	{
		TaskDefinition task = task("cave-runner", "KILL:TzTok-Jad", null, 0, false);
		task.setOnce(true);
		tasks(task);
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(
			BotReply.refused("Clan task not recorded: you already have it approved.", "you already have it approved.")));

		chat("Your TzTok-Jad kill count is: <col=ff0000>1</col>.");
		ticks(3);
		login();
		chat("Your TzTok-Jad kill count is: <col=ff0000>2</col>.");
		ticks(3);

		assertEquals(List.of("Cave Runner"), postedTasks());
		assertTrue(completed.contains("cave-runner"));
	}

	@Test
	public void combatAchievementDoneBeforeThePluginPostsItsTaskAfterLogin()
	{
		TaskDefinition task = task("no-fluke", "CA:It Wasn't a Fluke", null, 0, false);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(398, "It Wasn't a Fluke");

		login();
		ticks(6);

		assertEquals(List.of("No Fluke"), postedTasks());
	}

	@Test
	public void storedPersonalBestUnderTheLimitPostsTheSpeedTaskAfterLogin()
	{
		TaskDefinition task = task("serpent-sprint", "KILL:Zulrah", "1:00", 0, false);
		task.setOnce(true);
		tasks(task);
		storedPersonalBest("zulrah", 43.8);

		login();
		ticks(6);

		assertEquals(List.of("Serpent Sprint"), postedTasks());
	}

	@Test
	public void aTaskJudgedAtLoginIsPostedOnlyAfterTheWelcomeScreenIsClosed()
	{
		Widget welcomeScreen = mock(Widget.class);
		when(client.getWidget(InterfaceID.WelcomeScreen.UNIVERSE)).thenReturn(welcomeScreen);
		TaskDefinition task = task("no-fluke", "CA:It Wasn't a Fluke", null, 0, false);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(398, "It Wasn't a Fluke");

		login();
		ticks(30);
		assertEquals(List.of(), postedTasks());

		when(client.getWidget(InterfaceID.WelcomeScreen.UNIVERSE)).thenReturn(null);
		ticks(3);

		assertEquals(List.of("No Fluke"), postedTasks());
	}

	@Test
	public void aTaskJudgedFromTheCombatAchievementListIsPostedWithAScreenshot()
	{
		TaskDefinition task = task("no-fluke", "CA:It Wasn't a Fluke", null, 0, false);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(398, "It Wasn't a Fluke");

		login();
		ticks(6);

		assertArrayEquals(PLAIN_SCREENSHOT, screenshotBytesOfTheTaskPost());
	}

	@Test
	public void aTaskJudgedFromAStoredPersonalBestIsPostedWithAScreenshot()
	{
		TaskDefinition task = task("serpent-sprint", "KILL:Zulrah", "1:00", 0, false);
		task.setOnce(true);
		tasks(task);
		storedPersonalBest("zulrah", 43.8);

		login();
		ticks(6);

		assertArrayEquals(PLAIN_SCREENSHOT, screenshotBytesOfTheTaskPost());
	}

	@Test
	public void aCollectionLogTaskJudgedOnTheOpenedLogIsPostedWithAScreenshot()
	{
		TaskDefinition petHoarder = withItems(task("pet-hoarder", "CLOG", null, 0, false), "Vorki", "Olmlet", "Pet snakeling");
		petHoarder.setRequired(2);
		petHoarder.setOnce(true);
		tasks(petHoarder);
		login();

		openCollectionLogWith("Olmlet", "Bandos chestplate", "Pet snakeling");
		ticks(3);

		assertArrayEquals(PLAIN_SCREENSHOT, screenshotBytesOfTheTaskPost());
	}

	@Test
	public void anEquipmentTaskIsPostedWithAScreenshot()
	{
		tasks(withItems(task("quest-completed", "EQUIP", null, 0, false), "Quest point cape"));
		wearing("Quest point cape");
		login();

		ticks(6);

		assertArrayEquals(PLAIN_SCREENSHOT, screenshotBytesOfTheTaskPost());
	}

	@Test
	public void severalTasksJudgedAtOnceAreAllPostedWithOneScreenshot()
	{
		TaskDefinition cape = withItems(task("quest-completed", "EQUIP", null, 0, false), "Quest point cape");
		TaskDefinition boots = withItems(task("dragon-feet", "EQUIP", null, 0, false), "Dragon boots");
		tasks(cape, boots);
		wearing("Quest point cape", "Dragon boots");
		login();

		ticks(6);

		assertEquals(List.of("Quest Completed", "Dragon Feet"), postedTasks());
		verify(screenshotService, times(1)).capture(any());
	}

	@Test
	public void anUndeliveredTaskPostIsKeptTogetherWithItsScreenshot()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(botClient.send(any(), any(), (byte[]) any())).thenReturn(CompletableFuture.completedFuture(BotReply.undelivered(null)));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		verify(pendingPostStore).add(any(), any(), eq(true));
	}

	@Test
	public void achievementTaskAlreadyMarkedDoneIsPostedAgainAtTheFirstLoginOnly()
	{
		TaskDefinition task = task("no-fluke", "CA:It Wasn't a Fluke", null, 0, false);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(398, "It Wasn't a Fluke");
		completed.add("no-fluke");

		login();
		ticks(6);
		login();
		ticks(6);

		assertEquals(List.of("No Fluke"), postedTasks());
	}

	@Test
	public void clanOnlyAchievementTaskIsNotPostedAtLoginForAnAchievementDoneEarlier()
	{
		TaskDefinition task = task("perfect-trio", "CA:Perfect Olm (Trio)", null, 0, true);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(400, "Perfect Olm (Trio)");

		login();
		ticks(6);

		assertTrue(postedTasks().isEmpty());
	}

	@Test
	public void achievementTaskWaitsForTheClanToBeKnownBeforeItIsPostedAtLogin()
	{
		TaskDefinition task = task("no-fluke", "CA:It Wasn't a Fluke", null, 0, false);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(398, "It Wasn't a Fluke");
		when(client.getClanSettings()).thenReturn(null);

		login();
		ticks(6);
		assertTrue(postedTasks().isEmpty());

		when(client.getClanSettings()).thenReturn(clan);
		ticks(1);

		assertEquals(List.of("No Fluke"), postedTasks());
	}

	@Test
	public void achievementCompletedRightAfterLoginIsNotPostedASecondTimeFromTheGamesList()
	{
		TaskDefinition task = task("no-fluke", "CA:It Wasn't a Fluke", null, 0, false);
		task.setOnce(true);
		tasks(task);
		completedCombatAchievement(398, "It Wasn't a Fluke");

		login();
		chat("CA_ID:398|Congratulations, you've completed a master combat task: @ach_comp@It Wasn't a Fluke</col> (6 points).");
		ticks(6);

		assertEquals(List.of("No Fluke"), postedTasks());
	}

	// Ids 384 to 415 sit in the thirteenth completion varp, so one varp stub covers every test here
	private void completedCombatAchievement(int id, String name)
	{
		StructComposition struct = mock(StructComposition.class);
		when(struct.getIntValue(CombatAchievementReader.PARAM_ID)).thenReturn(id);
		when(struct.getStringValue(CombatAchievementReader.PARAM_NAME)).thenReturn(name);
		EnumComposition easy = mock(EnumComposition.class);
		when(easy.getIntVals()).thenReturn(new int[]{7});
		when(client.getEnum(CombatAchievementReader.TIER_ENUMS[0])).thenReturn(easy);
		when(client.getStructComposition(7)).thenReturn(struct);
		when(client.getVarpValue(VarPlayerID.CA_TASK_COMPLETED_12)).thenReturn(1 << (id % 32));
	}

	private void storedPersonalBest(String boss, double seconds)
	{
		storedPersonalBests(Map.of(boss, seconds));
	}

	private void finishExpertToaWithATotalRecordOf2957()
	{
		chat("Tombs of Amascut: Expert Mode challenge completion time: <col=ff0000>28:38</col>. Personal best: 26:43");
		chat("Tombs of Amascut total completion time: <col=ff0000>31:30.00</col>. Personal best: 29:57.60");
		chat("Your completed Tombs of Amascut: Expert Mode count is: <col=ff0000>10</col>.");
		ticks(3);
	}

	private String latestStoredBests()
	{
		List<PostPayload> snapshots = posted("pb-snapshot");
		return gson.toJson(snapshots.get(snapshots.size() - 1).getEntries());
	}

	private void storedPersonalBests(Map<String, Double> secondsByBoss)
	{
		when(configManager.getRSProfileKey()).thenReturn("rsprofile.abc");
		when(configManager.getRSProfileConfigurationKeys("personalbest", "rsprofile.abc", "")).thenReturn(new ArrayList<>(secondsByBoss.keySet()));
		secondsByBoss.forEach((boss, seconds) ->
			when(configManager.getRSProfileConfiguration("personalbest", boss, double.class)).thenReturn(seconds));
	}

	private static VarbitChanged varbitChanged(int varbitId, int varpId)
	{
		VarbitChanged event = new VarbitChanged();
		event.setVarbitId(varbitId);
		event.setVarpId(varpId);
		return event;
	}

	private void login()
	{
		gameState(GameState.LOGGING_IN);
		gameState(GameState.LOGGED_IN);
	}

	private void gameState(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		plugin.onGameStateChanged(event);
	}

	private void chat(String message)
	{
		plugin.onChatMessage(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", message, null, 0));
	}

	private void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			tick++;
			plugin.onGameTick(new GameTick());
		}
	}

	private void openCollectionLogWith(String... itemNames)
	{
		plugin.onScriptPostFired(new ScriptPostFired(CollectionLogCapture.COLLECTION_LOG_SETUP));
		for (int i = 0; i < itemNames.length; i++)
		{
			int id = 2000 + i;
			ItemComposition composition = mock(ItemComposition.class);
			when(composition.getName()).thenReturn(itemNames[i]);
			when(composition.getMembersName()).thenReturn(itemNames[i]);
			when(itemManager.getItemComposition(id)).thenReturn(composition);
			ScriptEvent event = mock(ScriptEvent.class);
			when(event.getArguments()).thenReturn(new Object[]{0, id, 1});
			ScriptPreFired fired = new ScriptPreFired(CollectionLogCapture.COLLECTION_TRANSMIT);
			fired.setScriptEvent(event);
			plugin.onScriptPreFired(fired);
		}
	}

	private void collectionLogHolds(int... itemIds)
	{
		new CollectionLogCacheMock(client, itemManager).logPages(itemIds);
	}

	private void item(int id, String name)
	{
		ItemComposition composition = mock(ItemComposition.class);
		when(composition.getName()).thenReturn(name);
		when(itemManager.getItemComposition(id)).thenReturn(composition);
		when(itemManager.canonicalize(id)).thenReturn(id);
	}


	private void inventoryHolding(String... itemNames)
	{
		ItemContainer inventory = containerHolding(2000, itemNames);
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.INV, inventory));
	}

	private static void waitUntilTheClockPasses(Instant moment)
	{
		while (!Instant.now().isAfter(moment))
		{
			Thread.onSpinWait();
		}
	}

	private Map<String, String> postedClogUnlock()
	{
		List<PostPayload> unlocks = posted("clog");
		assertEquals(1, unlocks.size());
		return unlocks.get(0).getFields();
	}

	private void inventoryStack(String itemName, int quantity)
	{
		ItemContainer inventory = containerHolding(2000, itemName);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(2000, quantity)});
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.INV, inventory));
	}

	private void wearing(String... itemNames)
	{
		ItemContainer worn = containerHolding(1000, itemNames);
		when(client.getItemContainer(InventoryID.WORN)).thenReturn(worn);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(null);
	}

	// Each container gets its own id range, so items worn and carried at once keep their own names
	private ItemContainer containerHolding(int firstItemId, String... itemNames)
	{
		ItemContainer container = mock(ItemContainer.class);
		Item[] items = new Item[itemNames.length];
		for (int i = 0; i < itemNames.length; i++)
		{
			int id = firstItemId + i;
			items[i] = new Item(id, 1);
			ItemComposition composition = mock(ItemComposition.class);
			when(composition.getName()).thenReturn(itemNames[i]);
			when(itemManager.getItemComposition(id)).thenReturn(composition);
		}
		when(container.getItems()).thenReturn(items);
		return container;
	}

	private void tasks(TaskDefinition... tasks)
	{
		remoteConfig.setTasks(List.of(tasks));
	}

	private String postedField(String name)
	{
		List<PostPayload> tasks = posted("task");
		assertEquals(1, tasks.size());
		return tasks.get(0).getFields().get(name);
	}

	// The activity feed goes out on its own at login, so tests about what the member did look past it
	private List<PostPayload> postedTasksDropsAndBests()
	{
		return posted().stream().filter(payload -> !isFeed(payload)).collect(Collectors.toList());
	}

	private List<String> postedTasks()
	{
		return posted("task").stream()
			.map(payload -> payload.getFields().get("Task"))
			.collect(Collectors.toList());
	}

	private List<String> postedKinds()
	{
		return posted().stream().map(PostPayload::getKind).collect(Collectors.toList());
	}

	private long postedCount(String kind)
	{
		return posted(kind).size();
	}

	private List<PostPayload> posted(String kind)
	{
		return posted().stream().filter(payload -> payload.getKind().equals(kind)).collect(Collectors.toList());
	}

	private byte[] screenshotBytesOfTheTaskPost()
	{
		ArgumentCaptor<PostPayload> payloads = ArgumentCaptor.forClass(PostPayload.class);
		ArgumentCaptor<byte[]> screenshots = ArgumentCaptor.forClass(byte[].class);
		verify(botClient, atLeast(1)).send(eq(TARGET), payloads.capture(), screenshots.capture());
		for (int i = 0; i < payloads.getAllValues().size(); i++)
		{
			if (payloads.getAllValues().get(i).getKind().equals("task"))
			{
				return screenshots.getAllValues().get(i);
			}
		}
		throw new AssertionError("no task was posted");
	}

	private List<PostPayload> posted()
	{
		ArgumentCaptor<PostPayload> payloads = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient, atLeast(0)).send(eq(TARGET), payloads.capture(), (byte[]) any());
		return payloads.getAllValues();
	}

	private static PostPayload payload(String task)
	{
		return new PostPayload("task", "0123456789abcdef", ME, null, "2026-10-10T18:00:00Z", Map.of("Task", task), null, null);
	}

	private static String judgementKey(String source, long accountHash)
	{
		return source + "." + accountHash;
	}

	@Test
	public void dropPostShowsTheGrandExchangeGuidePriceLikeTheGameBroadcastNotTheWikiPrice()
	{
		TaskDefinition drops = task("drops", "DROP", null, 0, false);
		drops.setMinValue(500_000);
		drops.setValuePerPoint(1_000_000);
		tasks(drops);
		ItemComposition horn = mock(ItemComposition.class);
		when(horn.getName()).thenReturn("Horn of Bran");
		when(itemManager.getItemComposition(HORN_OF_BRAN)).thenReturn(horn);
		when(itemManager.canonicalize(HORN_OF_BRAN)).thenReturn(HORN_OF_BRAN);
		when(itemManager.getItemPrice(HORN_OF_BRAN)).thenReturn(193_000_000L);
		when(itemManager.getItemPriceWithSource(HORN_OF_BRAN, false)).thenReturn(199_000_000L);

		plugin.onLootReceived(new LootReceived("Bran", 0, LootRecordType.NPC, List.of(new ItemStack(HORN_OF_BRAN, 1)), 1, null));

		ArgumentCaptor<PostPayload> payload = ArgumentCaptor.forClass(PostPayload.class);
		verify(botClient).send(eq(TARGET), payload.capture(), (byte[]) any());
		assertEquals("199", payload.getValue().getFields().get("Value in M"));
		assertEquals("199", payload.getValue().getFields().get("Points"));
	}

	@Test
	public void raidPurpleWithClanMatesIsPostedNamingTheClanParty()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Twisted bow"));
		raidPartyOf(ME, "Raidbuddy");

		loot("Chambers of Xeric", "Twisted bow", 1_000_000_000L);

		assertEquals(List.of("Clan Purple"), postedTasks());
		assertEquals("Clanmate, Raidbuddy", postedField("Party"));
	}

	@Test
	public void raidPurpleWithClanMatesIsNotPostedWhenAnOutsiderWasInTheRaid()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Scythe of vitur*"));
		raidPartyOf(ME, "Raidbuddy", OUTSIDER);

		loot("Theatre of Blood", "Scythe of vitur (uncharged)", 1_000_000_000L);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void raidPurpleWithClanMatesIsNotPostedWhenPartOfTheRaidPartyCannotBeRead()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Tome of fire"));
		raidPartyOf(ME, "Raidbuddy");
		when(participantReader.gamesTeamSize("RAID:Fractured Archive")).thenReturn(3);

		loot("Fractured Archive", "Tome of fire", 1_000_000L);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void clanOnlyLootTaskIsNotPostedFromAnOpenWorldBossSinceBystandersCannotBeToldFromTheTeam()
	{
		tasks(withItems(task("clan-loot", "LOOT", null, 0, true), "Dragon pickaxe"));
		when(worldView.isInstance()).thenReturn(false);

		loot("Callisto", "Dragon pickaxe", 5_000_000L);

		assertEquals(List.of(), postedTasks());
	}

	@Test
	public void clanOnlyLootTaskAtAnInstancedBossAloneIsPosted()
	{
		tasks(withItems(task("clan-loot", "LOOT", null, 0, true), "Tanzanite fang"));

		loot("Zulrah", "Tanzanite fang", 2_000_000L);

		assertEquals(List.of("Clan Loot"), postedTasks());
	}

	@Test
	public void lootTaskOpenToAnyTeamIsPostedWithoutAPartyAlsoWithAnOutsiderInTheRaid()
	{
		tasks(withItems(task("any-purple", "LOOT", null, 0, false), "Twisted bow"));
		raidPartyOf(ME, "Raidbuddy", OUTSIDER);

		loot("Chambers of Xeric", "Twisted bow", 1_000_000_000L);

		assertEquals(List.of("Any Purple"), postedTasks());
		assertNull(postedField("Party"));
	}

	@Test
	public void dropFromARaidOfClanMembersOnlyIsMarkedAsAClanTeamWithEveryoneInTheParty()
	{
		tasks(dropsFrom500k());
		raidPartyOf(ME, "Raidbuddy");

		loot("Tombs of Amascut", "Tumeken's shadow (uncharged)", 1_000_000_000L);

		Map<String, String> drop = postedDrop();
		assertEquals("Clanmate, Raidbuddy", drop.get("Party"));
		assertEquals("yes", drop.get("Clan team"));
	}

	@Test
	public void dropFromARaidWithAnOutsiderIsNotAClanTeamAndNamesOnlyTheClanMembers()
	{
		tasks(dropsFrom500k());
		raidPartyOf(ME, "Raidbuddy", OUTSIDER);

		loot("Theatre of Blood", "Scythe of vitur (uncharged)", 1_000_000_000L);

		Map<String, String> drop = postedDrop();
		assertEquals("Clanmate, Raidbuddy", drop.get("Party"));
		assertEquals("no", drop.get("Clan team"));
	}

	@Test
	public void dropFromAnOpenWorldBossLeavesOutTheTeamSinceBystandersCannotBeToldFromIt()
	{
		tasks(dropsFrom500k());
		when(worldView.isInstance()).thenReturn(false);
		raidPartyOf(ME, "Raidbuddy");

		loot("Callisto", "Dragon pickaxe", 5_000_000L);

		Map<String, String> drop = postedDrop();
		assertNull(drop.get("Party"));
		assertNull(drop.get("Clan team"));
	}

	@Test
	public void coxChestOpenedLongAfterTheRaidWithFewerNamesThanItsTeamSizeNeitherPostsTheClanPurpleNorJudgesTheTeam()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Twisted bow"), dropsFrom500k());
		raidPartyOf(ME, "Raidbuddy");
		chat("Team size: <col=ff0000>3 players</col> Duration:</col> <col=ff0000>30:00.00</col> Personal best: 14:00");
		chat("Your completed Chambers of Xeric count is: <col=ff0000>5</col>.");
		ticks(20);

		loot("Chambers of Xeric", "Twisted bow", 1_000_000_000L);

		assertEquals(List.of(), postedTasks());
		assertNull(postedDrop().get("Clan team"));
	}

	@Test
	public void toaChestWithFewerNamesThanFilledPartySlotsNeitherPostsTheClanPurpleNorJudgesTheTeam()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Tumeken's shadow*"), dropsFrom500k());
		raidPartyOf(ME, "Raidbuddy");
		when(participantReader.gamesTeamSize("RAID:Tombs of Amascut")).thenReturn(3);

		loot("Tombs of Amascut", "Tumeken's shadow (uncharged)", 1_000_000_000L);

		assertEquals(List.of(), postedTasks());
		assertNull(postedDrop().get("Clan team"));
	}

	@Test
	public void dropWhereNoPlayerCanBeFoundLeavesOutTheTeam()
	{
		tasks(dropsFrom500k());
		when(participantReader.read(anyString())).thenReturn(List.of());

		loot("Zulrah", "Tanzanite fang", 2_000_000L);

		Map<String, String> drop = postedDrop();
		assertNull(drop.get("Party"));
		assertNull(drop.get("Clan team"));
	}

	@Test
	public void dropInAnInstanceWhereNoClanMemberWasSeenSaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		enterInstance();

		loot("Vorkath", "Dragonbone necklace", 30_000_000L);

		assertEquals("yes", postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropInAnInstanceWithOnlyRandomsAroundSaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		enterInstance();
		outsiderAround();

		loot("The Leviathan", "Virtus mask", 30_000_000L);

		assertEquals("yes", postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropInAnInstanceWhereAClanMemberWasSeenBeforeTheyLeftSaysAClanMemberWasThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		clanMateCameAndWent();

		loot("Nex", "Torva full helm (damaged)", 30_000_000L);

		assertEquals("no", postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropInAnInstanceWhereAClanMemberAppearedWhileItLoadedSaysAClanMemberWasThere()
	{
		tasks(dropsFrom500k());
		enterInstanceAfter(() ->
		{
			gameState(GameState.LOADING);
			clanMateAround("Raidbuddy");
		});

		assertEquals("no", withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceWhereAClanMemberWasAlreadyStandingOnEntrySaysAClanMemberWasThere()
	{
		tasks(dropsFrom500k());
		enterInstanceAfter(() -> playersInView.add(clanMate("Raidbuddy")));

		assertEquals("no", withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceEnteredPastAClanMemberStandingAtItsEntranceSaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		when(worldView.isInstance()).thenReturn(false);
		gameState(GameState.LOGGED_IN);
		playersInView.add(clanMate("Raidbuddy"));
		when(worldView.isInstance()).thenReturn(true);
		gameState(GameState.LOGGED_IN);
		clanMateLeaves("Raidbuddy");
		ticks(1);

		loot("Vorkath", "Dragonbone necklace", 30_000_000L);

		assertEquals("yes", postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropAfterDyingAndComingBackToAnInstanceWhereAClanMemberWasSeenLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		clanMateCameAndWent();
		leaveInstance();
		enterInstanceAgain();

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceWhereAPlayerAppearedDuringLoginLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		gameState(GameState.LOGIN_SCREEN);
		gameState(GameState.LOGGING_IN);
		when(worldView.isInstance()).thenReturn(false);
		outsiderAround();
		when(worldView.isInstance()).thenReturn(true);
		gameState(GameState.LOGGED_IN);

		loot("Vorkath", "Dragonbone necklace", 30_000_000L);

		assertNull(postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void raidDropWithAClanMemberInThePartySaysAClanMemberWasThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		raidPartyOf(ME, "Raidbuddy");

		loot("Tombs of Amascut", "Tumeken's shadow (uncharged)", 1_000_000_000L);

		assertEquals("no", postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void openWorldDropRightAfterLoggingInLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(0);

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropWithNobodyNearbySaysItWasWithoutClanMembersAndNamesNoTeam()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);

		assertEquals("yes", withoutClanMembersOnABarrowsDrop());
		assertNull(postedDrop().get("Party"));
		assertNull(postedDrop().get("Clan team"));
	}

	@Test
	public void openWorldDropWithAClanMemberNearbyLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		clanMateAround("Raidbuddy");

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropFourMinutesAfterAClanMemberWalkedAwayLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		clanMateWalksPast("Raidbuddy");
		minutesPass(4);

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropFiveMinutesAfterAClanMemberWalkedAwaySaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		clanMateWalksPast("Raidbuddy");
		minutesPass(5);

		assertEquals("yes", withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropRightAfterHoppingAwayFromAClanMemberLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		clanMateAround("Raidbuddy");
		ticks(1);
		playersInView.clear();
		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropRightAfterReconnectingLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		reconnect();

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropRightAfterLoggingOutAndInAgainLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		gameState(GameState.LOGIN_SCREEN);
		minutesPass(10);
		gameState(GameState.LOGGED_IN);

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropNextToAClanMemberWhoWasThereWhenThePluginWasTurnedOnDuringLoadingLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playersInView.add(clanMate("Raidbuddy"));
		when(client.getGameState()).thenReturn(GameState.LOADING);
		plugin.startUp();
		playOnTheOpenWorldFor(0);
		ticks(1);
		minutesPass(5);

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropNextToAClanMemberWhoWasThereWhenThePluginWasTurnedOnLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playersInView.add(clanMate("Raidbuddy"));
		turnThePluginOnWhileLoggedIn(false);
		ticks(1);
		minutesPass(5);

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropFromAMonsterAStrangerAlsoHurtLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		outsiderAround();
		strangerHurtsTheMembersMonster();

		assertNull(withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropFromAMonsterThatCameBackAfterAStrangerFoughtItSaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);
		NPC monster = mock(NPC.class);
		hurts(monster, HitsplatID.DAMAGE_OTHER);
		plugin.onNpcDespawned(new NpcDespawned(monster));
		hurts(monster, HitsplatID.DAMAGE_ME);

		assertEquals("yes", withoutClanMembersOnABarrowsDrop());
	}

	@Test
	public void openWorldDropKnownOnlyFromTheCollectionLogLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		playOnTheOpenWorldFor(5);

		loot(UntrackedDrops.COLLECTION_LOG_SOURCE, "Ring of endurance", 30_000_000L);

		assertNull(postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropInAnInstanceWhereAStrangerAlsoHurtTheBossLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		outsiderAround();
		strangerHurtsTheMembersMonster();

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void raidDropWithOnlyStrangersInThePartySaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		enterInstance();
		raidPartyOf(ME, OUTSIDER);
		strangerHurtsTheMembersMonster();

		loot("Tombs of Amascut", "Tumeken's shadow (uncharged)", 1_000_000_000L);

		assertEquals("yes", postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropInAnInstanceLoggedBackIntoLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		gameState(GameState.LOGIN_SCREEN);
		login();

		loot("Vorkath", "Dragonbone necklace", 30_000_000L);

		assertNull(postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropInAnInstanceAfterAWorldHopLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);

		loot("Vorkath", "Dragonbone necklace", 30_000_000L);

		assertNull(postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	@Test
	public void dropAfterReconnectingIntoAnInstanceWhereAClanMemberWasSeenLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		clanMateCameAndWent();
		reconnect();

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInTheFirstInstanceEnteredAfterTurningThePluginOnOutsideSaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		turnThePluginOnWhileLoggedIn(false);
		enterInstanceAgain();

		assertEquals("yes", withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceThePluginWasTurnedOnInsideLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		turnThePluginOnWhileLoggedIn(true);
		enterInstanceAgain();

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropAfterReconnectingIntoAnInstanceWhereNobodyWasSeenLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		reconnect();

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceEnteredRightAfterReconnectingInASoloInstanceSaysItWasWithoutClanMembers()
	{
		tasks(dropsFrom500k());
		enterInstance();
		reconnect();
		leaveInstance();
		enterInstanceAgain();

		assertEquals("yes", withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceWhereAPlayerWithoutANameAppearedLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		appears(mock(Player.class));

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceWhereAPlayerAppearedBeforeTheClanConfigLoadedLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		when(remoteConfigService.current()).thenReturn(null);
		outsiderAround();
		when(remoteConfigService.current()).thenReturn(remoteConfig);

		assertNull(withoutClanMembersOnANexDrop());
	}

	@Test
	public void dropInAnInstanceWhereThePlayersClanCouldNotBeReadLeavesOutWhetherClanMembersWereThere()
	{
		tasks(dropsFrom500k());
		enterInstance();
		when(client.getClanSettings()).thenReturn(null);
		outsiderAround();
		when(client.getClanSettings()).thenReturn(clan);

		loot("Vorkath", "Dragonbone necklace", 30_000_000L);

		assertNull(postedDrop().get(WITHOUT_CLAN_MEMBERS));
	}

	private void playOnTheOpenWorldFor(int minutes)
	{
		when(worldView.isInstance()).thenReturn(false);
		gameState(GameState.LOGGED_IN);
		minutesPass(minutes);
	}

	private void minutesPass(int minutes)
	{
		now = now.plus(Duration.ofMinutes(minutes));
	}

	private String withoutClanMembersOnABarrowsDrop()
	{
		loot("Barrows", "Dharok's helm", 2_000_000L);
		return postedDrop().get(WITHOUT_CLAN_MEMBERS);
	}

	private void clanMateWalksPast(String name)
	{
		Player mate = clanMate(name);
		appears(mate);
		playersInView.remove(mate);
		plugin.onPlayerDespawned(new PlayerDespawned(mate));
	}

	private void strangerHurtsTheMembersMonster()
	{
		NPC monster = mock(NPC.class);
		hurts(monster, HitsplatID.DAMAGE_ME);
		hurts(monster, HitsplatID.DAMAGE_OTHER);
	}

	private void hurts(NPC monster, int hitsplatType)
	{
		Hitsplat hitsplat = mock(Hitsplat.class, CALLS_REAL_METHODS);
		doReturn(hitsplatType).when(hitsplat).getHitsplatType();
		doReturn(10).when(hitsplat).getAmount();
		HitsplatApplied event = new HitsplatApplied();
		event.setActor(monster);
		event.setHitsplat(hitsplat);
		plugin.onHitsplatApplied(event);
	}

	private void enterInstance()
	{
		enterInstanceAfter(() -> {});
	}

	private void enterInstanceAfter(Runnable whileOutside)
	{
		when(worldView.isInstance()).thenReturn(false);
		gameState(GameState.LOGGED_IN);
		whileOutside.run();
		when(worldView.isInstance()).thenReturn(true);
		gameState(GameState.LOGGED_IN);
		ticks(1);
	}

	private void enterInstanceAgain()
	{
		when(worldView.isInstance()).thenReturn(true);
		gameState(GameState.LOGGED_IN);
		ticks(1);
	}

	private void turnThePluginOnWhileLoggedIn(boolean inInstance)
	{
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(worldView.isInstance()).thenReturn(inInstance);
		plugin.startUp();
	}

	private void reconnect()
	{
		gameState(GameState.CONNECTION_LOST);
		gameState(GameState.LOGGED_IN);
	}

	private void clanMateCameAndWent()
	{
		clanMateAround("Raidbuddy");
		clanMateLeaves("Raidbuddy");
	}

	private void leaveInstance()
	{
		when(worldView.isInstance()).thenReturn(false);
		gameState(GameState.LOGGED_IN);
	}

	private String withoutClanMembersOnANexDrop()
	{
		loot("Nex", "Torva full helm (damaged)", 30_000_000L);
		return postedDrop().get(WITHOUT_CLAN_MEMBERS);
	}

	private void clanMateAround(String name)
	{
		appears(clanMate(name));
	}

	private void outsiderAround()
	{
		Player outsider = mock(Player.class);
		when(outsider.getName()).thenReturn(OUTSIDER);
		appears(outsider);
	}

	private Player clanMate(String name)
	{
		Player player = mock(Player.class);
		when(player.getName()).thenReturn(name);
		when(clan.findMember(name)).thenReturn(mock(ClanMember.class));
		return player;
	}

	private void appears(Player player)
	{
		playersInView.add(player);
		plugin.onPlayerSpawned(new PlayerSpawned(player));
	}

	private void clanMateLeaves(String name)
	{
		playersInView.removeIf(player -> name.equals(player.getName()));
	}

	@Test
	public void soloDropAtAnInstancedBossNamesTheMemberAndCountsAsAClanTeam()
	{
		tasks(dropsFrom500k());

		loot("Zulrah", "Tanzanite fang", 2_000_000L);

		Map<String, String> drop = postedDrop();
		assertEquals(ME, drop.get("Party"));
		assertEquals("yes", drop.get("Clan team"));
	}

	@Test
	public void fracturedArchiveDropWithPartOfThePartyUnreadLeavesOutTheTeam()
	{
		tasks(dropsFrom500k());
		raidPartyOf(ME, "Raidbuddy");
		when(participantReader.gamesTeamSize("RAID:Fractured Archive")).thenReturn(3);

		loot("Fractured Archive", "Tome of fire", 1_000_000L);

		Map<String, String> drop = postedDrop();
		assertNull(drop.get("Party"));
		assertNull(drop.get("Clan team"));
	}

	@Test
	public void raidChestIsJudgedByTheRaidPartyEvenWhenTheGameDoesNotReportAnInstance()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Twisted bow"), dropsFrom500k());
		when(worldView.isInstance()).thenReturn(false);
		raidPartyOf(ME, "Raidbuddy");

		loot("Chambers of Xeric", "Twisted bow", 1_000_000_000L);

		assertEquals(List.of("Clan Purple"), postedTasks());
		assertEquals("yes", postedDrop().get("Clan team"));
		verify(participantReader, atLeast(1)).read("RAID:Chambers of Xeric");
	}

	private void raidPartyOf(String... names)
	{
		for (String name : names)
		{
			if (!name.equals(OUTSIDER))
			{
				when(clan.findMember(name)).thenReturn(mock(ClanMember.class));
			}
		}
		when(participantReader.read(anyString())).thenReturn(List.of(names));
	}

	@Test
	public void valuableStackableDropIsNotPostedAndTheLogSaysStackablesDoNotCount()
	{
		tasks(dropsFrom500k());

		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of("Valuable drop Venator shard (14,882,505 gp) not posted: stackable items do not count"), valuableDropLogLines());
	}

	@Test
	public void valuableDropIsPostedWithoutALogLineAboutIt()
	{
		tasks(dropsFrom500k());

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(1, posted("drop").size());
		assertEquals(List.of(), valuableDropLogLines());
	}

	@Test
	public void dropBelowTheMinimumValueIsNotPostedAndLeavesNoLogLine()
	{
		tasks(dropsFrom500k());

		loot("Vorkath", "Rune platebody", 38_000L);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of(), valuableDropLogLines());
	}

	@Test
	public void valuableDropWithoutAClanTokenIsNotPostedAndTheLogNamesTheMissingToken()
	{
		tasks(dropsFrom500k());
		when(config.clanToken()).thenReturn("");

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of("Valuable drop Dragonbone necklace (5,000,000 gp) not posted: posting blocked (clan token not set)"),
			valuableDropLogLines());
	}

	@Test
	public void secondValuableDropWithoutAClanTokenInTheSameLoginLeavesNoFurtherLogLine()
	{
		tasks(dropsFrom500k());
		when(config.clanToken()).thenReturn("");

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);
		loot("Vorkath", "Draconic visage", 3_000_000L);

		assertEquals(1, valuableDropLogLines().size());
	}

	@Test
	public void valuableDropWithThePluginTurnedOffLeavesNoLogLine()
	{
		tasks(dropsFrom500k());
		when(remoteConfigService.current()).thenReturn(null);

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of(), valuableDropLogLines());
	}

	@Test
	public void stackableDropPostedByAnotherDropTaskIsNotLoggedAsLeftOut()
	{
		TaskDefinition stackablesToo = dropsFrom500k();
		stackablesToo.setId("drops-with-stackables");
		stackablesToo.setIncludeStackable(true);
		tasks(dropsFrom500k(), stackablesToo);

		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		assertEquals(1, posted("drop").size());
		assertEquals(List.of(), valuableDropLogLines());
	}

	@Test
	public void valuableStackableDropShowsAsNotSentBecauseStackablesNeverCount()
	{
		tasks(dropsFrom500k());

		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		assertEquals(List.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE)), notSent.newestFirst());
	}

	@Test
	public void singleVenatorShardIsPostedAsADropWhenTheClanCountsSingleStackables()
	{
		tasks(countingSingleStackables(dropsFrom500k()));

		lootVenatorShards(1, 1);

		assertEquals("Venator shard", postedDrop().get("Item"));
	}

	@Test
	public void pileOfVenatorShardsIsNotPostedAndShowsAsMoreThanOneWhenTheClanCountsSingleStackables()
	{
		tasks(countingSingleStackables(dropsFrom500k()));

		lootVenatorShards(2, 1);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE_PILE)), notSent.newestFirst());
	}

	@Test
	public void twoSingleVenatorShardsFromOneKillAreNotPostedAndShowAsMoreThanOneWhenTheClanCountsSingleStackables()
	{
		tasks(countingSingleStackables(dropsFrom500k()));

		lootVenatorShards(1, 2);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE_PILE)), notSent.newestFirst());
	}

	@Test
	public void aSingleVenatorShardFromEachOfTwoKillsIsPostedTwiceWhenTheClanCountsSingleStackables()
	{
		tasks(countingSingleStackables(dropsFrom500k()));

		lootVenatorShards(1, 1);
		lootVenatorShards(1, 1);

		assertEquals(2, posted("drop").size());
	}

	@Test
	public void venatorShardReportedWithoutAQuantityIsPostedAsASingleWhenTheClanCountsSingleStackables()
	{
		tasks(countingSingleStackables(dropsFrom500k()));

		lootVenatorShards(0, 1);

		assertEquals("Venator shard", postedDrop().get("Item"));
	}

	@Test
	public void pileOfVenatorShardsShowsAsStackableNeverCountingWhileSingleStackablesDoNotCount()
	{
		tasks(dropsFrom500k());

		lootVenatorShards(2, 1);

		assertEquals(List.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE)), notSent.newestFirst());
	}

	@Test
	public void singleStackableBelowTheMinimumIsNotPostedAndDoesNotShowAsNotSent()
	{
		tasks(countingSingleStackables(dropsFrom500k()));

		lootStackable("Vorkath", "Zulrah's scales", 150L);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void notSentListStaysEmptyWhenThePluginIsSwitchedOffWhileADropIsStillBeingHandled()
	{
		tasks(dropsFrom500k());
		List<Runnable> gameThread = new ArrayList<>();
		doAnswer(invocation ->
		{
			lootStackable("Vorkath", "Venator shard", 14_882_505L);
			return gameThread.add(invocation.getArgument(0));
		}).when(clientThread).invoke(any(Runnable.class));

		plugin.shutDown();
		gameThread.forEach(Runnable::run);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void aDropThatShowsAsNotSentRedrawsTheSidePanel()
	{
		tasks(dropsFrom500k());

		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		verify(sidePanel).notSentChanged();
	}

	@Test
	public void valuableDropWhileStaffHaveSetNoDropPointsShowsAsNotSent()
	{
		TaskDefinition drops = dropsFrom500k();
		drops.setValuePerPoint(0);
		tasks(drops);

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(List.of(new NotSentPost("Dragonbone necklace", NotSentReason.NO_DROP_POINTS)), notSent.newestFirst());
	}

	@Test
	public void dropBelowTheMinimumValueDoesNotShowAsNotSent()
	{
		tasks(dropsFrom500k());

		loot("Vorkath", "Rune platebody", 38_000L);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void valuableDropOnADeadmanWorldShowsAsNotSentForTheWrongWorldType()
	{
		tasks(dropsFrom500k());
		onADeadmanWorld();

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(List.of(new NotSentPost("Dragonbone necklace", NotSentReason.WRONG_WORLD)), notSent.newestFirst());
	}

	private void onADeadmanWorld()
	{
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.DEADMAN));
		login();
	}

	@Test
	public void valuableDropWithoutAClanTokenDoesNotShowAsNotSentSinceTheChatAlreadyAsksForTheToken()
	{
		tasks(dropsFrom500k());
		when(config.clanToken()).thenReturn("");

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void raidPurpleWithAnOutsiderShowsTheClanTaskAsNotSent()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Scythe of vitur*"));
		raidPartyOf(ME, "Raidbuddy", OUTSIDER);

		loot("Theatre of Blood", "Scythe of vitur (uncharged)", 1_000_000_000L);

		assertEquals(List.of(new NotSentPost("Clan Purple", NotSentReason.NOT_ALL_CLAN)), notSent.newestFirst());
	}

	@Test
	public void raidPurpleWithPartOfThePartyUnreadShowsTheClanTaskAsNotSentBecauseTheTeamCouldNotBeChecked()
	{
		tasks(withItems(task("clan-purple", "LOOT", null, 0, true), "Tome of fire"));
		raidPartyOf(ME, "Raidbuddy");
		when(participantReader.gamesTeamSize("RAID:Fractured Archive")).thenReturn(3);

		loot("Fractured Archive", "Tome of fire", 1_000_000L);

		assertEquals(List.of(new NotSentPost("Clan Purple", NotSentReason.TEAM_UNKNOWN)), notSent.newestFirst());
	}

	@Test
	public void valuableStackableDropWithoutAClanTokenDoesNotShowAsNotSent()
	{
		tasks(dropsFrom500k());
		when(config.clanToken()).thenReturn("");

		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void valuableStackableDropOnADeadmanWorldShowsAsNotSentBecauseStackablesNeverCount()
	{
		tasks(dropsFrom500k());
		onADeadmanWorld();

		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		assertEquals(List.of(new NotSentPost("Venator shard", NotSentReason.STACKABLE)), notSent.newestFirst());
	}

	@Test
	public void raidPurpleThatIsAlsoAValuableDropShowsOnceOnADeadmanWorld()
	{
		tasks(dropsFrom500k(), withItems(task("raid-purple", "LOOT", null, 0, false), "Twisted bow"));
		onADeadmanWorld();

		loot("Chambers of Xeric", "Twisted bow", 1_000_000_000L);

		assertEquals(List.of(new NotSentPost("Twisted bow", NotSentReason.WRONG_WORLD)), notSent.newestFirst());
	}

	@Test
	public void lootTaskOnADeadmanWorldShowsTheTaskAsNotSent()
	{
		tasks(withItems(task("raid-purple", "LOOT", null, 0, false), "Twisted bow"));
		onADeadmanWorld();

		loot("Chambers of Xeric", "Twisted bow", 1_000_000_000L);

		assertEquals(List.of(new NotSentPost("Raid Purple", NotSentReason.WRONG_WORLD)), notSent.newestFirst());
	}

	@Test
	public void raidCompletionOnADeadmanWorldShowsTheTaskItMetAsNotSent()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		onADeadmanWorld();

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of(new NotSentPost("Any Raid", NotSentReason.WRONG_WORLD)), notSent.newestFirst());
	}

	@Test
	public void raidCompletionOnADeadmanWorldWithoutAClanTokenDoesNotShowAsNotSent()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		onADeadmanWorld();
		when(config.clanToken()).thenReturn("");

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void newBossPersonalBestOnADeadmanWorldShowsAsNotSent()
	{
		tasks();
		onADeadmanWorld();

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of(new NotSentPost("Zulrah 0:55", NotSentReason.WRONG_WORLD)), notSent.newestFirst());
	}

	@Test
	public void pieceOfAnItemWithoutAGrandExchangePriceShowsAsNotSent()
	{
		TaskDefinition halberdPieces = withItems(task("halberd-pieces", "LOOT", null, 0, false), "Noxious point");
		halberdPieces.setPoints(0);
		halberdPieces.setValueOf("Noxious halberd");
		halberdPieces.setPieces(3);
		halberdPieces.setMinValue(1_000_000);
		halberdPieces.setValuePerPoint(1_000_000);
		tasks();
		remoteConfig.setPieceDrops(List.of(halberdPieces));

		loot("Araxxor", "Noxious point", 0L);

		assertEquals(List.of(new NotSentPost("Noxious point", NotSentReason.NO_GE_PRICE)), notSent.newestFirst());
	}

	@Test
	public void turningThePluginOffEmptiesTheNotSentList()
	{
		tasks(dropsFrom500k());
		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		plugin.shutDown();

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void newBossPersonalBestWithAStrangerInTheInstanceShowsAsNotSent()
	{
		tasks();
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of(new NotSentPost("Zulrah 0:55", NotSentReason.NOT_ALL_CLAN)), notSent.newestFirst());
	}

	@Test
	public void newBossPersonalBestOutsideAnInstanceShowsAsNotSentBecauseTheTeamCouldNotBeChecked()
	{
		tasks();
		when(worldView.isInstance()).thenReturn(false);

		chat("Fight duration: <col=ff0000>0:55</col> (new personal best)");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of(new NotSentPost("Zulrah 0:55", NotSentReason.TEAM_UNKNOWN)), notSent.newestFirst());
	}

	@Test
	public void anOrdinaryKillWithAStrangerInTheInstanceDoesNotShowAsNotSent()
	{
		tasks();
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Fight duration: <col=ff0000>1:10</col>. Personal best: 0:55");
		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void clanOnlyRaidTaskWithAnOutsiderShowsAsNotSentWhileTheSoloTaskIsPosted()
	{
		tasks(task("clan-raid", "RAID:*", null, 0, true), task("any-raid", "RAID:*", null, 0, false));
		when(participantReader.read(anyString())).thenReturn(List.of(ME, OUTSIDER));

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of(new NotSentPost("Clan Raid", NotSentReason.NOT_ALL_CLAN)), notSent.newestFirst());
	}

	@Test
	public void raidTaskWithPartOfThePartyUnreadShowsAsNotSentBecauseTheTeamCouldNotBeChecked()
	{
		tasks(task("any-raid", "RAID:*", null, 0, false));
		when(participantReader.read(anyString())).thenReturn(List.of(ME));
		when(participantReader.gamesTeamSize("RAID:Theatre of Blood")).thenReturn(3);

		chat("Your completed Theatre of Blood count is: <col=ff0000>5</col>.");
		ticks(3);

		assertEquals(List.of(new NotSentPost("Any Raid", NotSentReason.TEAM_UNKNOWN)), notSent.newestFirst());
	}

	@Test
	public void aKillThatMeetsNoTaskDoesNotShowAsNotSent()
	{
		tasks(task("cave-runner", "KILL:TzTok-Jad", null, 0, false));

		chat("Your Zulrah kill count is: <col=ff0000>10</col>.");
		ticks(3);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void loggingOutEmptiesTheNotSentList()
	{
		tasks(dropsFrom500k());
		lootStackable("Vorkath", "Venator shard", 14_882_505L);

		gameState(GameState.LOGIN_SCREEN);

		assertEquals(List.of(), notSent.newestFirst());
	}

	@Test
	public void lootWithoutADropTaskInTheClanConfigSaysSoOnceInTheLog()
	{
		tasks();

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);
		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(1, pluginLog.list.stream()
			.filter(event -> event.getFormattedMessage().equals("No DROP task in the clan config, so valuable drops are not posted"))
			.count());
	}

	@Test
	public void lootWithOnlyPieceDropsInTheClanConfigSaysInTheLogThatOnlyPieceDropsArePosted()
	{
		tasks();
		remoteConfig.setPieceDrops(List.of(noxiousHalberdPieces()));

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(1, pluginLog.list.stream()
			.filter(event -> event.getFormattedMessage().equals("No DROP task in the clan config, so only piece drops are posted"))
			.count());
	}

	@Test
	public void anUntradeablePieceIsPostedAsADropWorthItsShareOfTheFinishedItemsGePrice()
	{
		tasks();
		remoteConfig.setPieceDrops(List.of(noxiousHalberdPieces()));
		ItemPrice halberd = new ItemPrice();
		halberd.setId(NOXIOUS_HALBERD);
		halberd.setName("Noxious halberd");
		when(itemManager.search("")).thenReturn(List.of(halberd));
		when(itemManager.getItemPriceWithSource(NOXIOUS_HALBERD, false)).thenReturn(30_000_000L);

		loot("Araxxor", "Noxious point", 0L);

		assertEquals("10", postedDrop().get("Value in M"));
	}

	private static TaskDefinition noxiousHalberdPieces()
	{
		TaskDefinition pieces = withItems(new TaskDefinition(), "Noxious point", "Noxious blade", "Noxious pommel");
		pieces.setId("halberd");
		pieces.setValueOf("Noxious halberd");
		pieces.setPieces(3);
		pieces.setMinValue(1_000_000);
		pieces.setValuePerPoint(1_000_000);
		return pieces;
	}

	@Test
	public void valuableDropOutsideTheConfiguredClanIsNotPostedAndTheLogSaysSo()
	{
		tasks(dropsFrom500k());
		when(clan.getName()).thenReturn("Other Clan");

		loot("Vorkath", "Dragonbone necklace", 5_000_000L);

		assertEquals(List.of(), posted("drop"));
		assertEquals(List.of("Valuable drop Dragonbone necklace (5,000,000 gp) not posted: not in the configured clan Slay Clan"),
			valuableDropLogLines());
	}

	@Test
	public void valuableNewCollectionLogItemTheLootTrackerNeverReportsIsPostedOnceAsADropFromTheCollectionLog()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		Map<String, String> drop = postedDrop();
		assertEquals(RING_NAME, drop.get("Item"));
		assertEquals(UntrackedDrops.COLLECTION_LOG_SOURCE, drop.get("Source"));
	}

	@Test
	public void newCollectionLogItemTheLootTrackerReportsShortlyAfterIsPostedOnceFromTheBoss()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS - 1);
		loot("Vorkath", RING_NAME, 4_000_000L);
		ticks(20);

		assertEquals("Vorkath", postedDrop().get("Source"));
	}

	@Test
	public void newCollectionLogItemTheLootTrackerReportedJustBeforeIsPostedOnceFromTheBoss()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);

		loot("Vorkath", RING_NAME, 4_000_000L);
		ticks(1);
		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals("Vorkath", postedDrop().get("Source"));
	}

	@Test
	public void newCollectionLogItemWorthLessThanTheMinimumIsNotPosted()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 100_000L, false);

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals(List.of(), posted("drop"));
	}

	@Test
	public void stackableNewCollectionLogItemIsNotPostedAsADrop()
	{
		tasks(dropsFrom500k());
		knownItem(DRAGON_DART_TIP, "Dragon dart tip", 2_000_000L, true);

		newCollectionLogItem("Dragon dart tip");
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals(List.of(), posted("drop"));
	}

	@Test
	public void newCollectionLogItemInsideChambersOfXericWaitsForTheChestInsteadOfPostingFromTheCollectionLog()
	{
		tasks(dropsFrom500k());
		knownItem(TWISTED_BOW, "Twisted bow", 1_000_000_000L, false);
		when(client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON)).thenReturn(1);

		newCollectionLogItem("Twisted bow");
		ticks(200);

		assertEquals(List.of(), posted("drop"));
	}

	@Test
	public void newCollectionLogItemStaffListedAsSkippedIsNotPostedAsADropFromTheCollectionLog()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		remoteConfig.setCollectionLogFallback(new CollectionLogFallback(List.of(), List.of(RING_NAME)));

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals(List.of(), posted("drop"));
	}

	@Test
	public void newCollectionLogItemBoughtFromAShopOnALogPageStaffListedIsNotPostedAsADrop()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		logPage("Magic Training Arena", RING_OF_ENDURANCE);
		remoteConfig.setCollectionLogFallback(new CollectionLogFallback(List.of("Magic Training Arena"), List.of()));

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals(List.of(), posted("drop"));
	}

	@Test
	public void newCollectionLogItemOnAnotherLogPageThanTheOnesStaffListedIsStillPostedFromTheCollectionLog()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		logPage("Hallowed Sepulchre", RING_OF_ENDURANCE);
		remoteConfig.setCollectionLogFallback(new CollectionLogFallback(List.of("Magic Training Arena"), List.of()));

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals(UntrackedDrops.COLLECTION_LOG_SOURCE, postedDrop().get("Source"));
	}

	@Test
	public void itemOnALogPageStaffListedIsStillPostedWhenTheLootTrackerReportsIt()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		logPage("Fractured Archive", RING_OF_ENDURANCE);
		remoteConfig.setCollectionLogFallback(new CollectionLogFallback(List.of("Fractured Archive"), List.of()));

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);
		loot("Fractured Archive", RING_NAME, 4_000_000L);
		ticks(20);

		assertEquals("Fractured Archive", postedDrop().get("Source"));
	}

	@Test
	public void aCollectionLogThatCannotBeReadFromTheCacheIsWrittenToTheClientLogOnceHoweverManyNewItemsFollow()
	{
		tasks(dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		when(client.getEnum(2102)).thenThrow(new IllegalStateException("broken cache"));
		remoteConfig.setCollectionLogFallback(new CollectionLogFallback(List.of("Magic Training Arena"), List.of()));

		newCollectionLogItem(RING_NAME);
		newCollectionLogItem(RING_NAME);

		assertEquals(1, pluginLog.list.stream().filter(event -> event.getFormattedMessage().startsWith("Collection log pages could not be read")).count());
	}

	private void logPage(String name, int... itemIds)
	{
		CollectionLogCacheMock cache = new CollectionLogCacheMock(client, itemManager);
		cache.logPages(itemIds);
		cache.pageNames(name);
	}

	@Test
	public void itemThatAppearsAfterOpeningAListedRewardContainerIsPostedWithTheContainerAsSource()
	{
		tasks(dropsFrom500k());
		remoteConfig.setRewardContainers(List.of(GRAND_COFFIN));
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		knownItem(SHARK, "Shark", 1_000L, false);
		inventory(new Item(SHARK, 1), new Item(-1, 0));

		clickObject(GRAND_COFFIN, MenuAction.GAME_OBJECT_FIRST_OPTION);
		ticks(3);
		inventory(new Item(SHARK, 1), new Item(RING_OF_ENDURANCE, 1));
		ticks(3);

		Map<String, String> drop = postedDrop();
		assertEquals(RING_NAME, drop.get("Item"));
		assertEquals(GRAND_COFFIN, drop.get("Source"));
	}

	@Test
	public void valuableItemEnteringTheInventoryWithoutOpeningARewardContainerIsNeverPosted()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers(GRAND_COFFIN);

		clickObject("Bank booth", MenuAction.GAME_OBJECT_SECOND_OPTION);
		ringEntersTheInventory();

		assertNoDropPosted();
	}

	@Test
	public void openingAContainerTheClanConfigDoesNotListNeverPostsWhatAppearsInTheInventory()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers("Reward Chest");

		openGrandCoffin();
		ringEntersTheInventory();

		assertNoDropPosted();
	}

	@Test
	public void clanConfigWithoutRewardContainersNeverPostsWhatAppearsAfterOpeningACoffin()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers();

		openGrandCoffin();
		ringEntersTheInventory();

		assertNoDropPosted();
	}

	@Test
	public void rewardContainerItemThatIsAlsoANewCollectionLogItemIsPostedOnceWithTheContainerAsSource()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers(GRAND_COFFIN);

		openGrandCoffin();
		ticks(2);
		inventory(new Item(RING_OF_ENDURANCE, 1));
		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		assertEquals(GRAND_COFFIN, postedDrop().get("Source"));
	}

	@Test
	public void walkingAndSwitchingAPrayerOnTheWayToTheCoffinStillPostsItsReward()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers(GRAND_COFFIN);

		openGrandCoffin();
		click(MenuAction.WALK, -1, "Walk here");
		click(MenuAction.CC_OP, InterfaceID.PRAYERBOOK << 16, "Activate");
		click(MenuAction.CC_OP, InterfaceID.ORBS << 16, "Toggle Run");
		ringEntersTheInventory();

		assertEquals(GRAND_COFFIN, postedDrop().get("Source"));
	}

	@Test
	public void takingAGroundItemAfterOpeningTheCoffinPostsNothing()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers(GRAND_COFFIN);

		openGrandCoffin();
		click(MenuAction.GROUND_ITEM_THIRD_OPTION, -1, "Take");
		ringEntersTheInventory();

		assertNoDropPosted();
	}

	@Test
	public void coffinOpenedBeforeAWorldHopPostsNothingThatAppearsAfterIt()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers(GRAND_COFFIN);

		openGrandCoffin();
		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);
		ringEntersTheInventory();

		assertNoDropPosted();
	}

	@Test
	public void wieldingSomethingElseWhileOpeningTheCoffinDoesNotPostTheRingTakenOffAsItsReward()
	{
		valuableRingKnownAndInventoryEmptyWithRewardContainers(GRAND_COFFIN);
		worn(new Item(RING_OF_ENDURANCE, 1));

		openGrandCoffin();
		worn(new Item(-1, 0));
		ringEntersTheInventory();

		assertNoDropPosted();
	}

	private void valuableRingKnownAndInventoryEmptyWithRewardContainers(String... containers)
	{
		tasks(dropsFrom500k());
		remoteConfig.setRewardContainers(List.of(containers));
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);
		inventory(new Item(-1, 0));
	}

	private void openGrandCoffin()
	{
		clickObject(GRAND_COFFIN, MenuAction.GAME_OBJECT_FIRST_OPTION);
	}

	// Past the container wait, so a reward that counts has been posted by the end
	private void ringEntersTheInventory()
	{
		inventory(new Item(RING_OF_ENDURANCE, 1));
		ticks(UntrackedDrops.CONTAINER_WAIT_TICKS + 3);
	}

	private void assertNoDropPosted()
	{
		assertEquals(List.of(), posted("drop"));
	}

	@Test
	public void dropFromTheCollectionLogNamesNoTeamAndCompletesNoClanOnlyLootTask()
	{
		tasks(withItems(task("clan-ring", "LOOT", null, 0, true), RING_NAME), dropsFrom500k());
		knownItem(RING_OF_ENDURANCE, RING_NAME, 4_000_000L, false);

		newCollectionLogItem(RING_NAME);
		ticks(UntrackedDrops.COLLECTION_LOG_WAIT_TICKS + 20);

		Map<String, String> drop = postedDrop();
		assertNull(drop.get("Party"));
		assertNull(drop.get("Clan team"));
		assertEquals(List.of(), postedTasks());
	}

	private void click(MenuAction action, int widgetId, String option)
	{
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getType()).thenReturn(action);
		when(entry.getTarget()).thenReturn("");
		when(entry.getOption()).thenReturn(option);
		when(entry.getParam1()).thenReturn(widgetId);
		plugin.onMenuOptionClicked(new MenuOptionClicked(entry));
	}

	private void knownItem(int id, String name, long price, boolean stackable)
	{
		ItemComposition item = mock(ItemComposition.class);
		when(item.getName()).thenReturn(name);
		when(item.isStackable()).thenReturn(stackable);
		when(itemManager.getItemComposition(id)).thenReturn(item);
		when(itemManager.canonicalize(id)).thenReturn(id);
		when(itemManager.getItemPriceWithSource(id, false)).thenReturn(price);
		ItemPrice searchHit = new ItemPrice();
		searchHit.setId(id);
		searchHit.setName(name);
		when(itemManager.search(name)).thenReturn(List.of(searchHit));
	}

	private void newCollectionLogItem(String name)
	{
		chat("New item added to your collection log: <col=ef1020>" + name + "</col>");
	}

	private void clickObject(String name, MenuAction action)
	{
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getType()).thenReturn(action);
		when(entry.getTarget()).thenReturn("<col=ffff>" + name);
		when(entry.getOption()).thenReturn("Open");
		plugin.onMenuOptionClicked(new MenuOptionClicked(entry));
	}

	private void worn(Item... items)
	{
		ItemContainer worn = mock(ItemContainer.class);
		when(worn.getItems()).thenReturn(items);
		when(client.getItemContainer(InventoryID.WORN)).thenReturn(worn);
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.WORN, worn));
	}

	private void inventory(Item... items)
	{
		ItemContainer inventory = mock(ItemContainer.class);
		when(inventory.getItems()).thenReturn(items);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		plugin.onItemContainerChanged(new ItemContainerChanged(InventoryID.INV, inventory));
	}

	private List<String> valuableDropLogLines()
	{
		return pluginLog.list.stream()
			.filter(event -> event.getLevel() == Level.INFO)
			.map(ILoggingEvent::getFormattedMessage)
			.filter(line -> line.startsWith("Valuable drop"))
			.collect(Collectors.toList());
	}

	private static Logger pluginLogger()
	{
		return (Logger) LoggerFactory.getLogger(SlayClanPlugin.class);
	}

	private void lootStackable(String source, String itemName, long price)
	{
		loot(source, new PricedItem(itemName, 1, price, true));
	}

	private void loot(String source, String itemName, long price)
	{
		loot(source, new PricedItem(itemName, 1, price, false));
	}

	private void loot(String source, PricedItem dropped)
	{
		lootInStacks(source, HORN_OF_BRAN, dropped, 1);
	}

	private void lootVenatorShards(int quantityEach, int stacks)
	{
		lootInStacks("Vorkath", ItemID.VENATOR_SHARD, venatorShards(quantityEach), stacks);
	}

	private void lootInStacks(String source, int itemId, PricedItem eachStack, int stacks)
	{
		ItemComposition item = mock(ItemComposition.class);
		when(item.getName()).thenReturn(eachStack.getName());
		when(item.isStackable()).thenReturn(eachStack.isStackable());
		when(itemManager.getItemComposition(itemId)).thenReturn(item);
		when(itemManager.canonicalize(itemId)).thenReturn(itemId);
		when(itemManager.getItemPriceWithSource(itemId, false)).thenReturn(eachStack.getUnitPrice());
		List<ItemStack> event = Collections.nCopies(stacks, new ItemStack(itemId, eachStack.getQuantity()));
		plugin.onLootReceived(new LootReceived(source, 0, LootRecordType.EVENT, event, 1, null));
	}

	private static PricedItem venatorShards(int quantity)
	{
		return new PricedItem("Venator shard", quantity, 14_882_505L, true);
	}

	private static TaskDefinition dropsFrom500k()
	{
		TaskDefinition drops = task("drops", "DROP", null, 0, false);
		drops.setMinValue(500_000);
		drops.setValuePerPoint(1_000_000);
		return drops;
	}

	private Map<String, String> postedDrop()
	{
		List<PostPayload> drops = posted("drop");
		assertEquals(1, drops.size());
		return drops.get(0).getFields();
	}

	private static TaskDefinition task(String id, String trigger, String maxTime, int teamSize, boolean clanOnly)
	{
		TaskDefinition task = new TaskDefinition();
		task.setId(id);
		task.setName(name(id));
		task.setTrigger(trigger);
		task.setTier("Test");
		task.setPoints(10);
		task.setMaxTime(maxTime);
		task.setTeamSize(teamSize);
		task.setClanOnly(clanOnly);
		return task;
	}

	private static TaskDefinition withItems(TaskDefinition task, String... items)
	{
		task.setItems(List.of(items));
		return task;
	}

	private static String name(String id)
	{
		StringBuilder name = new StringBuilder();
		for (String word : id.split("-"))
		{
			name.append(name.length() == 0 ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return name.toString();
	}

	// A resent post carries its try number, so it is matched on the post it repeats
	private static PostPayload resendOf(PostPayload payload)
	{
		return argThat(sent -> sent != null && payload.getNonce().equals(sent.getNonce()));
	}

	@Test
	public void aCaptainAcceptingEnoughGpFromAClanMemberIsAskedWhetherItWasABuyIn()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeFrom("Muse", 100_000_000);

		assertEquals(new CompletedTrade("Muse", 100_000_000), askedAbout().getTrade());
	}

	@Test
	public void aCaptainGivingEnoughGpToAClanMemberIsAskedWhetherItWasAPayout()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeWithChange("Muse", 0, 100_000_000);

		assertEquals(CompletedTrade.givenTo("Muse", 100_000_000), askedAbout().getTrade());
	}

	@Test
	public void gpGivenAwayBelowTheBuyInMinimumIsStillAskedAboutAsAPayout()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeWithChange("Muse", 0, 999_999);

		assertEquals(CompletedTrade.givenTo("Muse", 999_999), askedAbout().getTrade());
	}

	@Test
	public void gpGivenToAPlayerOutsideTheClanAsksNothing()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeWithChange("Stranger", 0, 100_000_000);

		verify(buyIns, never()).tradeCompleted(any());
	}

	@Test
	public void aMemberBelowTheBuyInRanksGivingGpAwayAsksNothing()
	{
		captainsLogBuyInsFrom(1_000_000);
		titled(ME, 10, "Recruit");

		acceptTradeWithChange("Muse", 0, 100_000_000);

		verify(buyIns, never()).tradeCompleted(any());
	}

	@Test
	public void aTradeBelowTheBuyInMinimumAsksNothing()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeFrom("Muse", 999_999);

		verify(buyIns, never()).tradeCompleted(any());
	}

	@Test
	public void changeTheCaptainGaveBackIsTakenOffTheGpTheyAreAskedAbout()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeWithChange("Muse", 100_000_000, 10_000_000);

		assertEquals(90_000_000L, askedAbout().getTrade().getGp());
	}

	@Test
	public void aTradeWithAPlayerOutsideTheClanAsksNothing()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeFrom("Stranger", 100_000_000);

		verify(buyIns, never()).tradeCompleted(any());
	}

	@Test
	public void gpFromAnotherCaptainIsAskedAboutAsBuyInsTheyMayHaveBeenHolding()
	{
		captainsLogBuyInsFrom(1_000_000);
		titled("Muse", 100, "Captain");

		acceptTradeFrom("Muse", 100_000_000);

		assertTrue(askedAbout().isPartnerHoldsBuyIns());
	}

	@Test
	public void aTradeAcceptedWhileEnablePostingIsOffAsksNothing()
	{
		captainsLogBuyInsFrom(1_000_000);
		when(config.enabled()).thenReturn(false);

		acceptTradeFrom("Muse", 100_000_000);

		verify(buyIns, never()).tradeCompleted(any());
	}

	@Test
	public void whileTheClanHasBuyInsOffTheTradeScreenIsNeverRead()
	{
		remoteConfig.setBuyIns(BuyInSettings.OFF);

		ticks(1);

		verify(client, never()).getWidget(InterfaceID.Tradeconfirm.TRADEOPPONENT);
	}

	@Test
	public void aBuyInAnsweredWithPostingAllowedGoesToTheBotTheMemberHasSet()
	{
		assertEquals(Optional.of(TARGET), buyInPosting().target());
	}

	@Test
	public void aBuyInAnsweredWhileEnablePostingIsOffHasNoBotToGoTo()
	{
		when(config.enabled()).thenReturn(false);

		assertEquals(Optional.empty(), buyInPosting().target());
	}

	@Test
	public void aBuyInNotSentWhileEnablePostingIsOffNamesThatSettingAsTheReason()
	{
		when(config.enabled()).thenReturn(false);

		assertEquals("plugin turned off", buyInPosting().whyNothingIsPosted());
	}

	@Test
	public void aBuyInTheBotCouldNotTakeIsNotKeptAmongThePostsToRetry()
	{
		PostPayload buyIn = MessageFormatter.payload(PostKind.BUY_IN, ME, Map.of(), Instant.EPOCH);
		when(botClient.send(any(), eq(buyIn), isNull())).thenReturn(CompletableFuture.completedFuture(BotReply.undelivered(null)));

		buyInPosting().send(TARGET, buyIn);

		verify(pendingPostStore, never()).add(eq(buyIn), any(), anyBoolean());
	}

	@Test
	public void aTradeLeftWaitingWhileTheSidePanelIsHiddenIsMentionedInChat()
	{
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		tradesWaiting(1);

		remindOfWaitingTrades().run();

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""), contains("1 trade(s) wait for a buy-in or payout answer"), isNull());
	}

	@Test
	public void aTradeLeftWaitingWhileTheSidePanelShowsIsNotMentionedInChat()
	{
		when(config.showSidePanel()).thenReturn(true);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		tradesWaiting(1);

		remindOfWaitingTrades().run();

		verify(client, never()).addChatMessage(any(), any(), contains("payout answer"), any());
	}

	@Test
	public void loggingInShowsTheWaitingTradesOfTheAccountThatLoggedIn()
	{
		login();

		verify(buyIns).loggedIn(1L);
	}

	@Test
	public void loggingInBeforeTheGameHasSentTheAccountShowsItsWaitingTradesOnceItArrives()
	{
		tasks();
		when(client.getAccountHash()).thenReturn(-1L);
		login();
		ticks(3);

		verify(buyIns, never()).loggedIn(anyLong());

		when(client.getAccountHash()).thenReturn(1L);
		ticks(2);

		verify(buyIns, times(1)).loggedIn(1L);
	}

	@Test
	public void turningThePluginOnWhileLoggedInShowsTheWaitingTradesOfThatAccount()
	{
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);

		plugin.startUp();

		verify(buyIns).loggedIn(1L);
	}

	@Test
	public void loggingOutTakesTheWaitingTradesOutOfThePanel()
	{
		login();

		gameState(GameState.LOGIN_SCREEN);

		verify(buyIns).loggedOut();
	}

	@Test
	public void hoppingWorldsOrReconnectingDoesNotTakeTheWaitingTradesOutOfThePanel()
	{
		login();

		gameState(GameState.HOPPING);
		gameState(GameState.LOGGED_IN);
		gameState(GameState.CONNECTION_LOST);
		gameState(GameState.LOGGED_IN);

		verify(buyIns, never()).loggedOut();
	}

	private void tradesWaiting(int count)
	{
		List<UnansweredTrade> trades = new ArrayList<>();
		for (int i = 0; i < count; i++)
		{
			trades.add(new UnansweredTrade(new BuyInTrade(new CompletedTrade("Muse", 100_000_000 + i), false, new Account(ME, 1L)), Instant.EPOCH));
		}
		ArgumentCaptor<Consumer<WaitingTrades>> changed = ArgumentCaptor.forClass(Consumer.class);
		verify(buyIns).start(any(), changed.capture(), any());
		changed.getValue().accept(new WaitingTrades(trades, null));
	}

	private Runnable remindOfWaitingTrades()
	{
		ArgumentCaptor<Runnable> remind = ArgumentCaptor.forClass(Runnable.class);
		verify(buyIns).start(any(), any(), remind.capture());
		return remind.getValue();
	}


	@Test
	public void tradesMadeWhileTheBotIsAwayAreMeasuredAgainstTheClansBuyInMinimum()
	{
		captainsLogBuyInsFrom(1_000_000);

		assertEquals(1_000_000L, buyInPosting().buyInMinimum());
	}

	@Test
	public void gpGivenToAClanMemberByAMemberBelowTheBuyInRanksGoesToTheClanCashQuestion()
	{
		captainsLogBuyInsFrom(1_000_000);
		titled(ME, 10, "Recruit");

		acceptTradeWithChange("Muse", 0, 100_000_000);

		assertEquals(CompletedTrade.givenTo("Muse", 100_000_000), tradedOutsideAnyEvent().getTrade());
		assertEquals(new Account(ME, 1L), tradedOutsideAnyEvent().getAccount());
	}

	@Test
	public void gpGivenToAPlayerOutsideTheClanNeverGoesToTheClanCashQuestion()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeWithChange("Stranger", 0, 100_000_000);

		verify(clanCashQuestions, never()).tradedOutsideAnyEvent(any());
	}

	@Test
	public void aTradeThatMayBeABuyInOrPayoutIsLeftToThatQuestionFirst()
	{
		captainsLogBuyInsFrom(1_000_000);

		acceptTradeWithChange("Muse", 0, 100_000_000);

		verify(buyIns).tradeCompleted(any());
		verify(clanCashQuestions, never()).tradedOutsideAnyEvent(any());
	}

	@Test
	public void aTradeNoEventFitsGoesOnFromTheBuyInQuestionToTheClanCashQuestion()
	{
		BuyInTrade trade = new BuyInTrade(CompletedTrade.givenTo("Muse", 100_000_000), false, new Account(ME, 1L));
		ArgumentCaptor<Consumer<BuyInTrade>> noEventFits = ArgumentCaptor.forClass(Consumer.class);
		verify(buyIns).whenNoEventFits(noEventFits.capture());

		noEventFits.getValue().accept(trade);

		verify(clanCashQuestions).tradedOutsideAnyEvent(trade);
	}

	@Test
	public void theClanCashQuestionGoesByTheClanCashTheSidePanelsLastAnswerSaysTheMemberHolds()
	{
		ArgumentCaptor<LongSupplier> held = ArgumentCaptor.forClass(LongSupplier.class);
		verify(clanCashQuestions).start(any(), held.capture(), any(), any());
		when(sidePanel.clanCashHeld()).thenReturn(240_000_000L);

		assertEquals(240_000_000L, held.getValue().getAsLong());
	}

	@Test
	public void thePayoutQuestionOffersClanCashByTheClanCashTheSidePanelsLastAnswerSaysTheMemberHolds()
	{
		ArgumentCaptor<LongSupplier> held = ArgumentCaptor.forClass(LongSupplier.class);
		verify(buyIns).knowsClanCashHeld(held.capture());
		when(sidePanel.clanCashHeld()).thenReturn(240_000_000L);

		assertEquals(240_000_000L, held.getValue().getAsLong());
	}

	@Test
	public void aClanCashAnswerThatNeverReachedTheBotIsWarnedAboutInTheGameChat()
	{
		ArgumentCaptor<Consumer<String>> warn = ArgumentCaptor.forClass(Consumer.class);
		verify(clanCashQuestions).start(any(), any(), any(), warn.capture());

		warn.getValue().accept("Slay Clan: The clan cash answer did not reach the clan bot.");

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""), contains("The clan cash answer did not reach the clan bot."), isNull());
	}

	@Test
	public void turningThePluginOffStopsTheClanCashQuestion()
	{
		plugin.shutDown();

		verify(clanCashQuestions).stop();
	}

	private BuyInTrade tradedOutsideAnyEvent()
	{
		ArgumentCaptor<BuyInTrade> traded = ArgumentCaptor.forClass(BuyInTrade.class);
		verify(clanCashQuestions).tradedOutsideAnyEvent(traded.capture());
		return traded.getValue();
	}

	private void captainsLogBuyInsFrom(long minimum)
	{
		remoteConfig.setBuyIns(new BuyInSettings(List.of("Captain"), minimum));
		titled(ME, 100, "Captain");
		titled("Muse", 10, "Recruit");
	}

	private void titled(String name, int rankNumber, String title)
	{
		ClanRank rank = new ClanRank(rankNumber);
		ClanMember member = mock(ClanMember.class);
		when(member.getRank()).thenReturn(rank);
		when(clan.findMember(name)).thenReturn(member);
		when(clan.titleForRank(rank)).thenReturn(new ClanTitle(rankNumber, title));
	}

	private void acceptTradeFrom(String partner, int coins)
	{
		acceptTradeWithChange(partner, coins, 0);
	}

	private void acceptTradeWithChange(String partner, int coins, int changeGivenBack)
	{
		Widget opponent = mock(Widget.class);
		when(opponent.getText()).thenReturn("Trading with:<br>" + partner);
		when(client.getWidget(InterfaceID.Tradeconfirm.TRADEOPPONENT)).thenReturn(opponent);
		offers(InventoryID.TRADEOFFER | SlayClanPlugin.OTHER_PLAYERS_SIDE, coins);
		offers(InventoryID.TRADEOFFER, changeGivenBack);
		ticks(1);
		when(client.getWidget(InterfaceID.Tradeconfirm.TRADEOPPONENT)).thenReturn(null);
		plugin.onChatMessage(new ChatMessage(null, ChatMessageType.TRADE, "", "Accepted trade.", null, 0));
	}

	private void offers(int tradeOfferId, int coins)
	{
		ItemContainer offer = mock(ItemContainer.class);
		when(offer.getItems()).thenReturn(new Item[]{new Item(COINS, coins)});
		when(client.getItemContainer(tradeOfferId)).thenReturn(offer);
	}

	private BuyInTrade askedAbout()
	{
		ArgumentCaptor<BuyInTrade> asked = ArgumentCaptor.forClass(BuyInTrade.class);
		verify(buyIns).tradeCompleted(asked.capture());
		return asked.getValue();
	}

	private BuyInPosting buyInPosting()
	{
		ArgumentCaptor<BuyInPosting> posting = ArgumentCaptor.forClass(BuyInPosting.class);
		verify(buyIns).start(posting.capture(), any(), any());
		return posting.getValue();
	}
}
