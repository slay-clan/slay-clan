package com.slayclan;

import com.slayclan.activity.Account;
import com.slayclan.activity.ActivityFormatter;
import com.slayclan.activity.ActivityReporter;
import com.slayclan.activity.BotAnswers;
import com.slayclan.activity.CollectionLogCapture;
import com.slayclan.activity.CollectionLogPages;
import com.slayclan.activity.CollectionLogReader;
import com.slayclan.activity.CombatAchievementReader;
import com.slayclan.activity.DeliveredSnapshots;
import com.slayclan.activity.ClogLineArrival;
import com.slayclan.activity.ClogUnlock;
import com.slayclan.activity.ClogUnlockPairing;
import com.slayclan.activity.InventoryGains;
import com.slayclan.activity.ItemNameIndex;
import com.slayclan.activity.CapturedLog;
import com.slayclan.activity.OwnedItem;
import com.slayclan.activity.PersonalBestClaim;
import com.slayclan.activity.PersonalBestReader;
import com.slayclan.activity.ScaleBestStore;
import com.slayclan.activity.ToaTotalBestStore;
import com.slayclan.buyin.BuyInCheck;
import com.slayclan.buyin.BuyInPosting;
import com.slayclan.buyin.BuyInSettings;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.BuyIns;
import com.slayclan.buyin.ClanCashQuestions;
import com.slayclan.buyin.ClanTitles;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.TradeRanks;
import com.slayclan.buyin.TradeWatcher;
import com.slayclan.buyin.WaitingTrades;
import com.slayclan.clan.ClanInInstance;
import com.slayclan.clan.ClanMembershipChecker;
import com.slayclan.clan.ClanTeam;
import com.slayclan.clan.MainGameWorld;
import com.slayclan.clan.Sighting;
import com.slayclan.clan.SoloKillWatch;
import com.slayclan.config.CollectionLogFallback;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigService;
import com.slayclan.config.SecretSafeUrl;
import com.slayclan.config.TaskDefinition;
import com.slayclan.discord.BotClient;
import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.DropOrigin;
import com.slayclan.discord.GameViewWatch;
import com.slayclan.discord.KeptScreenshots;
import com.slayclan.discord.MessageFormatter;
import com.slayclan.discord.PendingPostStore;
import com.slayclan.discord.PostProblems;
import com.slayclan.discord.PostPayload;
import com.slayclan.discord.ScreenshotService;
import com.slayclan.drop.FinishedItemLookup;
import com.slayclan.drop.InventoryChangingClicks;
import com.slayclan.drop.LootMatch;
import com.slayclan.drop.LootRouter;
import com.slayclan.drop.LootRouting;
import com.slayclan.drop.LootTrackerSettledContent;
import com.slayclan.drop.NamedItem;
import com.slayclan.drop.PricedItem;
import com.slayclan.drop.RewardContainerWatch;
import com.slayclan.drop.UntrackedDrops;
import com.slayclan.drop.UntrackedLoot;
import com.slayclan.drop.ValuableDrop;
import com.slayclan.notsent.NotSentReason;
import com.slayclan.notsent.NotSentRecorder;
import com.slayclan.notsent.PostingBlock;
import com.slayclan.panel.RetryRounds;
import com.slayclan.panel.SidePanel;
import com.slayclan.progress.TaskProgressStore;
import com.slayclan.raid.RaidParticipantReader;
import com.slayclan.task.ClogTaskEvaluator;
import com.slayclan.task.GameDataTaskEvaluator;
import com.slayclan.task.Names;
import com.slayclan.task.ThresholdTaskEvaluator;
import com.slayclan.task.TimedTaskFilter;
import com.slayclan.trigger.CollectionLogDetector;
import com.slayclan.trigger.CombatAchievement;
import com.slayclan.trigger.CombatAchievementDetector;
import com.slayclan.trigger.DuplicatePetDetector;
import com.slayclan.task.TaskMatcher;
import com.slayclan.task.TaskRefusal;
import com.slayclan.trigger.KillCountDetector;
import com.slayclan.trigger.PersonalBest;
import com.slayclan.trigger.PersonalBestDetector;
import com.slayclan.trigger.TimeFormat;
import com.slayclan.trigger.ContractFulfilledDetector;
import com.slayclan.trigger.ContractTracker;
import com.slayclan.trigger.DelveDetector;
import com.slayclan.trigger.DurationDetector;
import com.slayclan.trigger.RaidCompletionDetector;
import com.slayclan.trigger.TimedLine;
import com.slayclan.trigger.RaidTeamSizeDetector;
import com.slayclan.trigger.Triggers;
import com.google.gson.Gson;
import com.google.inject.Provides;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.PlayerDespawned;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.plugins.loottracker.LootTrackerPlugin;
import net.runelite.http.api.item.ItemPrice;
import net.runelite.http.api.loottracker.LootRecordType;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Slay Clan",
	description = "Posts completed Slay Clan tasks to the clan Discord",
	internalName = "slay-clan",
	tags = {"clan", "discord", "raids", "cox"}
)
public class SlayClanPlugin extends Plugin implements BotAnswers
{
	private static final long CONFIG_REFRESH_MINUTES = 10;
	// Lets the player finish typing a URL before it is fetched
	private static final long CONFIG_CHANGE_DELAY_SECONDS = 2;
	// Gives the config fetch time to finish before judging whether it failed
	private static final int SETUP_WARNING_DELAY_TICKS = 15;
	// The game keeps the trade partner's offer in the trade inventory id with this bit set, like RuneLite's TRADEOTHER
	static final int OTHER_PLAYERS_SIDE = 0x8000;
	// Loot Tracker reports opened PvP loot keys under this name
	private static final String PVP_LOOT_CHEST = "Loot Chest";
	// Loot Tracker names a raid's reward chest after the raid, the same in every mode
	private static final Set<String> RAID_CHEST_SOURCES = Set.of("Chambers of Xeric", "Theatre of Blood", "Tombs of Amascut", "Fractured Archive");
	// The team size line is printed a moment before the completion count
	private static final int TEAM_SIZE_MAX_AGE_TICKS = 5;
	// Kill count, time and team size lines can arrive in any order across neighbouring ticks
	private static final int COMPLETION_DELAY_TICKS = 2;
	private static final int RECENT_TIME_MAX_AGE_TICKS = 10;
	// Stats, equipment and the collection log count load during the first ticks after login
	private static final int BASELINE_DELAY_TICKS = 5;
	// Backup for ActorDeath when clearing a used Yama contract
	private static final String DEATH_MESSAGE = "Oh dear, you are dead!";
	// Game messages containing these are logged when no detector recognises them, to diagnose changed texts
	private static final List<String> TASK_RELATED_PHRASES = List.of(
		"count is", "collection log", "combat task", "duration", "completion time", "delve level", "funny feeling", "backpack");
	// The varbit combines two game settings: 1 = "New addition notification" (chat), 2 = "New addition popup"
	private static final int COLLECTION_LOG_CHAT_BIT = 1;
	// Only the clan config URL and the posting switch change which clan config applies
	private static final Set<String> CLAN_CONFIG_KEYS = Set.of(SlayClanConfig.CONFIG_URL_KEY, SlayClanConfig.ENABLED_KEY);
	private static final Set<String> POSTING_KEYS = Set.of(
		SlayClanConfig.CONFIG_URL_KEY, SlayClanConfig.ENABLED_KEY, SlayClanConfig.CLAN_TOKEN_KEY, SlayClanConfig.BOT_URL_KEY);
	private static final String RETIRED_DISCORD_NAME_KEY = "discordName";
	private static final String KEPT_SCREENSHOT_FOLDER = "pending-screenshots";
	private static final Set<MenuAction> GAME_OBJECT_OPTIONS = EnumSet.of(MenuAction.GAME_OBJECT_FIRST_OPTION,
		MenuAction.GAME_OBJECT_SECOND_OPTION, MenuAction.GAME_OBJECT_THIRD_OPTION, MenuAction.GAME_OBJECT_FOURTH_OPTION,
		MenuAction.GAME_OBJECT_FIFTH_OPTION);

	@Inject
	private Client client;

	@Inject
	private SlayClanConfig config;

	@Inject
	private ScheduledExecutorService executor;

	@Inject
	private RemoteConfigService remoteConfigService;

	@Inject
	private RaidParticipantReader participantReader;

	@Inject
	private ScreenshotService screenshotService;

	@Inject
	private BotClient botClient;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private TaskProgressStore progressStore;

	@Inject
	private PendingPostStore pendingPostStore;

	@Inject
	private KeptScreenshots keptScreenshots;

	@Inject
	private Gson gson;

	@Inject
	private ConfigManager configManager;

	@Inject
	private PluginManager pluginManager;

	@Inject
	private SidePanel sidePanel;

	@Inject
	private NotSentRecorder notSent;

	@Inject
	private BuyIns buyIns;

	@Inject
	private ClanCashQuestions clanCashQuestions;
	// Written on the Swing thread, read on the client thread
	private volatile int waitingTradeCount;
	// The game can still report no account hash (-1) when LOGGED_IN arrives
	private boolean buyInAccountPending;

	private final RaidCompletionDetector raidCompletionDetector = new RaidCompletionDetector();
	private final RaidTeamSizeDetector raidTeamSizeDetector = new RaidTeamSizeDetector();
	private final DurationDetector durationDetector = new DurationDetector();
	private final DelveDetector delveDetector = new DelveDetector();
	private final TimedTaskFilter timedTaskFilter = new TimedTaskFilter();
	private final TradeWatcher tradeWatcher = new TradeWatcher();
	private final ThresholdTaskEvaluator thresholdTaskEvaluator = new ThresholdTaskEvaluator();
	private static final String GAME_DATA_COMBAT_ACHIEVEMENTS = "ca";
	private static final String GAME_DATA_PERSONAL_BESTS = "pb";
	private final ContractTracker contractTracker = new ContractTracker();
	private final List<PendingCompletion> pendingCompletions = new ArrayList<>();
	private final List<TickedTime> recentTimes = new ArrayList<>();
	private int lastRaidTeamSize;
	private int lastRaidTeamSizeTick = Integer.MIN_VALUE / 2;
	private int coxTeamSizeUntilLeft;
	private final KillCountDetector killCountDetector = new KillCountDetector();
	private final ContractFulfilledDetector contractFulfilledDetector = new ContractFulfilledDetector();
	private final TaskMatcher taskMatcher = new TaskMatcher();
	private final GameDataTaskEvaluator gameDataTaskEvaluator = new GameDataTaskEvaluator(taskMatcher, timedTaskFilter);
	private final ClanMembershipChecker membershipChecker = new ClanMembershipChecker();
	private final ClanInInstance clanInInstance = new ClanInInstance(() -> remoteConfigService.current());
	Supplier<Instant> clock = Instant::now;
	private final SoloKillWatch soloKillWatch = new SoloKillWatch(() -> remoteConfigService.current(), this::sightingOf, () -> clock.get());
	private final MessageFormatter messageFormatter = new MessageFormatter();
	private final LootRouter lootRouter = new LootRouter(this::gePriceOfItemNamed);
	private final CollectionLogDetector collectionLogDetector = new CollectionLogDetector();
	private final ClogTaskEvaluator clogTaskEvaluator = new ClogTaskEvaluator();
	private final CombatAchievementDetector combatAchievementDetector = new CombatAchievementDetector();
	private final DuplicatePetDetector duplicatePetDetector = new DuplicatePetDetector();
	private final UntrackedDrops untrackedDrops = new UntrackedDrops();
	private final RewardContainerWatch rewardContainerWatch = new RewardContainerWatch();
	private CollectionLogPages collectionLogPages = CollectionLogPages.unknown();
	private boolean logPagesFailureLogged;

	private volatile ScheduledFuture<?> refreshTask;
	private ScheduledFuture<?> configChangeRefresh;
	private final AtomicBoolean retryInProgress = new AtomicBoolean();
	private final AtomicLong retryRoundsFinished = new AtomicLong();
	private boolean loginPending;
	private final PersonalBestDetector personalBestDetector = new PersonalBestDetector();
	private final List<TickedPersonalBest> recentPersonalBests = new ArrayList<>();
	private CombatAchievementReader combatAchievementReader;
	private CollectionLogReader collectionLogReader;
	private CollectionLogCapture collectionLogCapture;
	private GameViewWatch gameViewWatch;
	private ActivityFormatter activityFormatter;
	private ActivityReporter activityReporter;
	private DeliveredSnapshots deliveredSnapshots;
	private ScaleBestStore scaleBestStore;
	private ToaTotalBestStore toaTotalBestStore;
	private ItemNameIndex itemNameIndex;
	private InventoryGains inventoryGains;
	private ClogUnlockPairing<ClogLineArrival> clogUnlockPairing;
	private boolean statusCheckPending;
	private boolean caSnapshotPending;
	private boolean pbSnapshotPending;
	private PersonalBestReader personalBestReader;
	// Logged once per login, as every event would otherwise repeat it
	private boolean postingBlockedLogged;
	private boolean noDropTaskLogged;
	private boolean blockedDropLogged;
	// Read once per login on the client thread, since canPost also runs on the executor
	private volatile boolean mainGameWorld = true;
	// Each said once per login and once per settings change, as every post would otherwise repeat it
	private final Set<BotReply.Blocker> blockersSaid = ConcurrentHashMap.newKeySet();
	private final Set<String> refusedThisLogin = ConcurrentHashMap.newKeySet();
	private final Set<String> postedThisLogin = new HashSet<>();
	private boolean caJudgementPending;
	private boolean pbJudgementPending;
	private final AtomicBoolean clanConfigChanged = new AtomicBoolean();
	// RuneLite's search only knows tradeable items, which a finished item made from pieces always is
	private final FinishedItemLookup finishedItems = new FinishedItemLookup(term -> itemManager.search(term));
	private boolean clogSettingCheckPending;
	private boolean setupWarningPending;
	private boolean thresholdCheckPending;
	private int loginTick;

	@Override
	protected void startUp()
	{
		combatAchievementReader = new CombatAchievementReader(client);
		collectionLogReader = new CollectionLogReader(client);
		collectionLogCapture = new CollectionLogCapture(client, itemManager, this::canPostForClan);
		gameViewWatch = new GameViewWatch(this::welcomeScreenOpen);
		clanInInstance.forget(Instant.now());
		personalBestReader = new PersonalBestReader(configManager);
		activityFormatter = new ActivityFormatter(gson);
		deliveredSnapshots = new DeliveredSnapshots(configManager);
		scaleBestStore = new ScaleBestStore(configManager);
		toaTotalBestStore = new ToaTotalBestStore(configManager);
		itemNameIndex = new ItemNameIndex(client);
		inventoryGains = new InventoryGains();
		clogUnlockPairing = new ClogUnlockPairing<>(id -> itemManager.getItemComposition(id).getName(),
			id -> collectionLogCapture.logIdOf(itemManager.canonicalize(id)), this::itemId, this::reportCollectionLogItem);
		activityReporter = new ActivityReporter(activityFormatter, botClient, pendingPostStore, keptScreenshots, deliveredSnapshots, this, executor);
		executor.execute(() -> keptScreenshots.prune(Instant.now()));
		forgetTheRetiredDiscordNameSetting();
		notSent.whenChanged(sidePanel::notSentChanged);
		sidePanel.startUp(pendingPostRetryRounds(), notSent::newestFirst);
		buyIns.start(buyInPosting(), this::unansweredTradesChanged, this::remindOfWaitingTrades);
		buyIns.whenNoEventFits(clanCashQuestions::tradedOutsideAnyEvent);
		buyIns.knowsClanCashHeld(sidePanel::clanCashHeld);
		buyIns.knowsOwnAccounts(sidePanel::isOwnAccount);
		clanCashQuestions.start(buyInPosting(), sidePanel::clanCashHeld, sidePanel::isOwnAccount, message -> clientThread.invoke(() -> warnInChat(message)));
		refreshTask = executor.scheduleAtFixedRate(
			() -> refreshRemoteConfig().thenRun(this::retryPendingPosts), 0, CONFIG_REFRESH_MINUTES, TimeUnit.MINUTES);
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			clientThread.invoke(this::noteWhetherInInstance);
			clientThread.invoke(soloKillWatch::onWorldEntered);
			scheduleLoginChecks();
			clientThread.invoke(this::showBuyInsOfAccountOnceKnown);
		}
		else if (client.getGameState() == GameState.LOADING)
		{
			loginPending = true;
		}
	}

	private RetryRounds pendingPostRetryRounds()
	{
		return new RetryRounds()
		{
			@Override
			public long secondsUntilNext()
			{
				ScheduledFuture<?> nextRound = refreshTask;
				return nextRound == null ? -1 : nextRound.getDelay(TimeUnit.SECONDS);
			}

			@Override
			public long finished()
			{
				return retryRoundsFinished.get();
			}
		};
	}

	@Override
	protected void shutDown()
	{
		if (refreshTask != null)
		{
			refreshTask.cancel(false);
			refreshTask = null;
		}
		if (configChangeRefresh != null)
		{
			configChangeRefresh.cancel(false);
			configChangeRefresh = null;
		}
		clientThread.invoke(soloKillWatch::forget);
		sidePanel.shutDown();
		buyIns.stop();
		clanCashQuestions.stop();
		// Cancelled here, not on the client thread, so a quick restart cannot have its own retries cancelled
		botClient.cancelRetries();
		// The pairing belongs to the client thread. The clan config is cleared below before that thread runs, so its
		// last posts go with the config from now. The Not sent list is cleared there too, so a drop the client thread
		// was still handling cannot leave a row behind.
		ClogUnlockPairing<ClogLineArrival> stoppedPairing = clogUnlockPairing;
		RemoteConfig configAtStop = remoteConfigService.current();
		clientThread.invoke(() ->
		{
			BotTarget lastTarget = targetFor(configAtStop);
			stoppedPairing.flush((unlock, arrival) -> reportCollectionLogItem(lastTarget, unlock, arrival));
			notSent.forget();
		});
		screenshotService.shutDown();
		remoteConfigService.refresh(null);
		pendingCompletions.clear();
		recentTimes.clear();
		recentPersonalBests.clear();
		refusedThisLogin.clear();
		postedThisLogin.clear();
		untrackedDrops.clear();
		rewardContainerWatch.clear();
		caJudgementPending = false;
		pbJudgementPending = false;
		lastRaidTeamSizeTick = Integer.MIN_VALUE / 2;
		coxTeamSizeUntilLeft = 0;
		statusCheckPending = false;
		caSnapshotPending = false;
		pbSnapshotPending = false;
		clogSettingCheckPending = false;
		thresholdCheckPending = false;
		setupWarningPending = false;
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!changesWherePostsGo(event))
		{
			return;
		}
		if (configChangeRefresh != null)
		{
			configChangeRefresh.cancel(false);
		}
		// Rate limit retries waiting for the old address or token are kept and resent with the new settings
		botClient.cancelRetries();
		blockersSaid.clear();
		postingBlockedLogged = false;
		noDropTaskLogged = false;
		blockedDropLogged = false;
		if (CLAN_CONFIG_KEYS.contains(event.getKey()))
		{
			clanConfigChanged.set(true);
		}
		configChangeRefresh = executor.schedule(this::followSettingsChange, CONFIG_CHANGE_DELAY_SECONDS, TimeUnit.SECONDS);
	}

	private static boolean changesWherePostsGo(ConfigChanged event)
	{
		return SlayClanConfig.GROUP.equals(event.getGroup()) && POSTING_KEYS.contains(event.getKey());
	}

	private void followSettingsChange()
	{
		clientThread.invoke(this::warnAboutTheBotUrlWhileLoggedIn);
		if (clanConfigChanged.getAndSet(false))
		{
			refreshRemoteConfig().thenRun(this::retryPendingPosts);
		}
		else
		{
			retryPendingPosts();
		}
	}

	private void warnAboutTheBotUrlWhileLoggedIn()
	{
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			warnIfBotUrlUnusable();
		}
	}

	private void warnIfBotUrlUnusable()
	{
		if (postingWantedButBotUrlUnusable())
		{
			warnInChat("Slay Clan: paste the clan bot URL from the clan Discord into the plugin settings, otherwise nothing is posted. It must start with https://.");
		}
	}

	private boolean postingWantedButBotUrlUnusable()
	{
		return config.enabled() && !hasSecretSafeBotUrl();
	}

	/**
	 * LOGGED_IN also follows every LOADING, so only a LOGGED_IN that comes after logging in, hopping or
	 * reconnecting counts as a login.
	 */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOGGING_IN:
				loginPending = true;
				break;
			case HOPPING:
				clanInInstance.forget(Instant.now());
				soloKillWatch.onHop();
				endSessionUntilLoggedInAgain();
				break;
			case CONNECTION_LOST:
				clanInInstance.onConnectionLost();
				soloKillWatch.onLoggedOutOrDisconnected();
				endSessionUntilLoggedInAgain();
				break;
			case LOGIN_SCREEN:
				buyInAccountPending = false;
				buyIns.loggedOut();
				clanInInstance.forget(Instant.now());
				soloKillWatch.onLoggedOutOrDisconnected();
				onSessionEnd();
				notSent.forget();
				break;
			case LOGGED_IN:
				noteWhetherInInstance();
				soloKillWatch.onWorldEntered();
				if (loginPending)
				{
					loginPending = false;
					onLogin();
				}
				break;
			default:
				break;
		}
	}

	private void noteWhetherInInstance()
	{
		clanInInstance.onInstanceState(client.getTopLevelWorldView().isInstance(), Instant.now());
	}

	private void endSessionUntilLoggedInAgain()
	{
		loginPending = true;
		onSessionEnd();
	}

	private void onSessionEnd()
	{
		clogUnlockPairing.flush();
		inventoryGains = new InventoryGains();
	}

	private void onLogin()
	{
		refreshRemoteConfig();
		scheduleLoginChecks();
		showBuyInsOfAccountOnceKnown();
	}

	private void showBuyInsOfAccountOnceKnown()
	{
		long accountHash = client.getAccountHash();
		buyInAccountPending = accountHash == -1;
		if (!buyInAccountPending)
		{
			buyIns.loggedIn(accountHash);
		}
	}

	private void scheduleLoginChecks()
	{
		postingBlockedLogged = false;
		noDropTaskLogged = false;
		blockedDropLogged = false;
		blockersSaid.clear();
		statusCheckPending = true;
		caSnapshotPending = true;
		pbSnapshotPending = true;
		refusedThisLogin.clear();
		postedThisLogin.clear();
		untrackedDrops.clear();
		rewardContainerWatch.clear();
		caJudgementPending = false;
		pbJudgementPending = false;
		collectionLogCapture.onLogin();
		clogUnlockPairing.flush();
		clogSettingCheckPending = true;
		thresholdCheckPending = true;
		setupWarningPending = true;
		loginTick = client.getTickCount();
		gameViewWatch.onLogin();
		mainGameWorld = MainGameWorld.sharesMainGameProgress(client.getWorldType());
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.WORN)
		{
			thresholdCheckPending = true;
			List<Integer> takenOff = rewardContainerWatch.takenOff(event.getItemContainer().getItems());
			if (!takenOff.isEmpty())
			{
				untrackedDrops.takenOff(takenOff.stream().map(this::itemName).collect(Collectors.toList()), client.getTickCount());
			}
		}
		if (event.getContainerId() == InventoryID.INV)
		{
			thresholdCheckPending = true;
			int tick = client.getTickCount();
			contractTracker.onInventory(itemCounts(event.getItemContainer()), tick);
			Optional.ofNullable(event.getItemContainer())
				.map(inventory -> inventoryGains.gained(inventory.getItems()))
				.ifPresent(gained -> gained.forEach(id -> clogUnlockPairing.onReceived(id, tick)));
			rewardContainerWatch.inventoryChanged(event.getItemContainer().getItems(), tick)
				.ifPresent(reward -> untrackedDrops.containerGave(new UntrackedLoot(reward.getContainer(), named(reward.getGained())), tick));
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		Optional<String> container = rewardContainerOpened(event);
		if (container.isPresent())
		{
			rewardContainerWatch.clicked(container.get(), inventoryItems(), client.getTickCount());
		}
		else if (InventoryChangingClicks.canBringItemsIn(event.getMenuAction(), event.getParam1(), event.getMenuOption()))
		{
			rewardContainerWatch.clickedSomethingElse();
		}
	}

	private Optional<String> rewardContainerOpened(MenuOptionClicked event)
	{
		if (!GAME_OBJECT_OPTIONS.contains(event.getMenuAction()))
		{
			return Optional.empty();
		}
		String objectName = Text.removeTags(event.getMenuTarget()).trim();
		return Optional.ofNullable(remoteConfigService.current())
			.filter(remoteConfig -> remoteConfig.isRewardContainer(objectName))
			.map(remoteConfig -> objectName);
	}

	private Item[] inventoryItems()
	{
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		return inventory == null ? new Item[0] : inventory.getItems();
	}

	private List<NamedItem> named(List<Item> items)
	{
		return items.stream()
			.map(item -> new NamedItem(itemName(item.getId()), item.getId(), item.getQuantity()))
			.collect(Collectors.toList());
	}

	private String itemName(int itemId)
	{
		return itemManager.getItemComposition(itemManager.canonicalize(itemId)).getName();
	}

	@Subscribe
	public void onPlayerSpawned(PlayerSpawned event)
	{
		soloKillWatch.onPlayerAppeared(event.getPlayer());
		if (clanInInstance.isInside())
		{
			seeInInstance(event.getPlayer());
		}
	}

	@Subscribe
	public void onPlayerDespawned(PlayerDespawned event)
	{
		soloKillWatch.onPlayerGone(event.getPlayer());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		soloKillWatch.onNpcGone(event.getNpc());
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		soloKillWatch.onHit(event.getActor(), event.getHitsplat());
	}

	// A player already standing in the instance when it loaded may never spawn again
	private void seePlayersAlreadyInInstance()
	{
		for (Player player : client.getTopLevelWorldView().players())
		{
			seeInInstance(player);
		}
	}

	private void seeInInstance(Player player)
	{
		if (!isOtherPlayer(player))
		{
			return;
		}
		Sighting sighting = sightingOf(player);
		if (sighting == Sighting.UNCHECKED)
		{
			clanInInstance.onUncheckedPlayer();
			return;
		}
		clanInInstance.onOtherPlayer(sighting == Sighting.CLAN_MEMBER);
	}

	private Sighting sightingOf(Player player)
	{
		if (!isOtherPlayer(player))
		{
			return Sighting.NOT_A_CLAN_MEMBER;
		}
		RemoteConfig remoteConfig = remoteConfigService.current();
		ClanSettings clan = client.getClanSettings();
		if (cannotCheckClanOf(player, clan, remoteConfig))
		{
			return Sighting.UNCHECKED;
		}
		return membershipChecker.membersAmong(clan, remoteConfig.getClanName(), List.of(player.getName())).isEmpty()
			? Sighting.NOT_A_CLAN_MEMBER
			: Sighting.CLAN_MEMBER;
	}

	private boolean isOtherPlayer(Player player)
	{
		return player != null && player != client.getLocalPlayer();
	}

	private boolean cannotCheckClanOf(Player player, ClanSettings clan, RemoteConfig remoteConfig)
	{
		return remoteConfig == null || player.getName() == null || !membershipChecker.isClan(clan, remoteConfig.getClanName());
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (event.getActor() == client.getLocalPlayer())
		{
			contractTracker.onDeath();
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		thresholdCheckPending = true;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (changesProgressStatus(event))
		{
			statusCheckPending = true;
		}
		if (event.getVarpId() == VarPlayerID.COLLECTION_COUNT)
		{
			thresholdCheckPending = true;
		}
		if (leftChambersOfXeric(event))
		{
			coxTeamSizeUntilLeft = 0;
		}
	}

	private static boolean leftChambersOfXeric(VarbitChanged event)
	{
		return event.getVarbitId() == VarbitID.RAIDS_CLIENT_INDUNGEON && event.getValue() == 0;
	}

	private static boolean changesProgressStatus(VarbitChanged event)
	{
		return CombatAchievementReader.readsVarbit(event.getVarbitId()) || CollectionLogReader.readsVarp(event.getVarpId());
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		collectionLogCapture.onScriptPostFired(event);
	}

	@Subscribe
	public void onScriptPreFired(ScriptPreFired event)
	{
		collectionLogCapture.onScriptPreFired(event);
	}

	@Subscribe
	public void onScriptCallbackEvent(ScriptCallbackEvent event)
	{
		screenshotService.onScriptCallbackEvent(event);
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (isTradeAcceptedLine(event))
		{
			tradeWatcher.tradeAccepted(client.getTickCount()).ifPresent(this::askAboutBuyIn);
			return;
		}
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		processMessage(event.getMessage());
	}

	private BuyInPosting buyInPosting()
	{
		return new BuyInPosting()
		{
			@Override
			public Optional<BotTarget> target()
			{
				return Optional.ofNullable(SlayClanPlugin.this.target());
			}

			@Override
			public String whyNothingIsPosted()
			{
				return remoteConfigService.current() == null ? "clan config not loaded" : String.join(", ", postingBlockers());
			}

			@Override
			public long buyInMinimum()
			{
				RemoteConfig remoteConfig = remoteConfigService.current();
				return remoteConfig == null ? 0 : remoteConfig.getBuyIns().getMinimum();
			}

			@Override
			public CompletableFuture<BotReply> send(BotTarget target, PostPayload payload)
			{
				return botClient.send(target, payload, null).whenComplete((reply, error) -> tellIfAnswered(reply));
			}
		};
	}

	private void tellIfAnswered(BotReply reply)
	{
		if (reply != null)
		{
			tell(reply);
		}
	}

	private void readTradeConfirmScreen()
	{
		if (!clanLogsBuyIns())
		{
			return;
		}
		Widget opponent = client.getWidget(InterfaceID.Tradeconfirm.TRADEOPPONENT);
		if (!isConfirmScreenShown(opponent))
		{
			return;
		}
		long netGp = TradeWatcher.netGp(tradeOffer(InventoryID.TRADEOFFER | OTHER_PLAYERS_SIDE), tradeOffer(InventoryID.TRADEOFFER));
		tradeWatcher.confirmScreenShown(opponent.getText(), netGp, client.getTickCount());
	}

	private boolean clanLogsBuyIns()
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		return remoteConfig != null && remoteConfig.getBuyIns().isOn();
	}

	private List<Item> tradeOffer(int tradeOfferId)
	{
		ItemContainer offer = client.getItemContainer(tradeOfferId);
		return offer == null ? List.of() : Arrays.asList(offer.getItems());
	}

	private void askAboutBuyIn(CompletedTrade trade)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		BotTarget target = target();
		if (!canAskAboutBuyIns(target, remoteConfig))
		{
			return;
		}
		BuyInSettings settings = remoteConfig.getBuyIns();
		TradeRanks ranks = ClanTitles.of(client.getClanSettings(), account(), trade.getPartner());
		if (!BuyInCheck.isTradeWithClanMember(ranks))
		{
			return;
		}
		BuyInTrade made = new BuyInTrade(trade, BuyInCheck.partnerHoldsBuyIns(settings, ranks), playingAccount());
		if (BuyInCheck.asks(settings, ranks, trade))
		{
			buyIns.tradeCompleted(made);
		}
		else
		{
			clanCashQuestions.tradedOutsideAnyEvent(made);
		}
	}

	// A player can type the same words in chat, so only the game's own trade and game lines count
	private static boolean isTradeAcceptedLine(ChatMessage event)
	{
		boolean fromTheGame = event.getType() == ChatMessageType.TRADE || event.getType() == ChatMessageType.GAMEMESSAGE;
		return fromTheGame && TradeWatcher.isAcceptedLine(event.getMessage());
	}

	private static boolean isConfirmScreenShown(Widget opponent)
	{
		return opponent != null && !opponent.isHidden();
	}

	private boolean canAskAboutBuyIns(BotTarget target, RemoteConfig remoteConfig)
	{
		return target != null && membershipChecker.isClan(client.getClanSettings(), remoteConfig.getClanName());
	}

	private void processMessage(String message)
	{
		int tick = client.getTickCount();
		boolean recognized = false;
		Optional<Integer> teamSize = raidTeamSizeDetector.detect(message);
		if (teamSize.isPresent())
		{
			lastRaidTeamSize = teamSize.get();
			lastRaidTeamSizeTick = tick;
			recognized = true;
		}
		Optional<TimedLine> time = durationDetector.detect(message);
		if (time.isPresent())
		{
			recentTimes.add(new TickedTime(time.get(), tick));
			recognized = true;
		}
		OptionalInt delveLevel = delveDetector.detect(message);
		if (delveLevel.isPresent())
		{
			handleDelve(delveLevel.getAsInt());
			recognized = true;
		}
		boolean contractFulfilled = handleContractLines(message);
		int killCount = killCountDetector.count(message).orElse(0);
		Optional<String> killTrigger = killCountDetector.detect(message).filter(this::notSwitchedOff);
		killTrigger.ifPresent(trigger ->
		{
			queueCompletion(trigger, killCount);
			contractTracker.onKill(trigger, tick).filter(this::notSwitchedOff).ifPresent(this::handlePersonalTrigger);
		});
		Optional<String> raidTrigger = raidCompletionDetector.detect(message).filter(this::notSwitchedOff);
		raidTrigger.ifPresent(trigger -> queueCompletion(trigger, killCount));
		raidTrigger.filter(this::knowsCoxTeamSize).ifPresent(trigger -> coxTeamSizeUntilLeft = lastRaidTeamSize);
		Optional<String> clogItem = collectionLogDetector.detect(message);
		clogItem.ifPresent(this::handleCollectionLog);
		clogItem.ifPresent(item -> clogUnlockPairing.onUnlock(item, tick, clogLineArrival()));
		clogItem.ifPresent(item -> awaitLootTrackerFor(item, tick));
		personalBestDetector.detect(message).ifPresent(best -> recentPersonalBests.add(new TickedPersonalBest(best, tick)));
		Optional<CombatAchievement> achievement = combatAchievementDetector.detect(message);
		achievement.ifPresent(found ->
		{
			log.info("Combat achievement '{}' has id {}", found.getName(), found.getId());
			reportCombatAchievement(found);
			handlePersonalTrigger(found.triggers());
		});
		Optional<String> personalTrigger = achievement.isPresent() ? Optional.empty() : duplicatePetDetector.detect(message);
		personalTrigger.ifPresent(this::handlePersonalTrigger);

		recognized = recognized || contractFulfilled || killTrigger.isPresent() || raidTrigger.isPresent()
			|| clogItem.isPresent() || achievement.isPresent() || personalTrigger.isPresent();
		if (!recognized && looksTaskRelated(message))
		{
			log.debug("Unrecognized game message that may belong to a clan task: {}", Text.removeTags(message));
		}
	}

	private boolean handleContractLines(String message)
	{
		if (Text.removeTags(message).startsWith(DEATH_MESSAGE))
		{
			contractTracker.onDeath();
		}
		Optional<String> fulfilledContract = contractFulfilledDetector.detect(message);
		fulfilledContract
			.flatMap(contractTracker::onFulfilled)
			.filter(this::notSwitchedOff)
			.ifPresent(this::handlePersonalTrigger);
		return fulfilledContract.isPresent();
	}

	private boolean notSwitchedOff(String trigger)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (remoteConfig == null || !remoteConfig.ignores(bossName(trigger)))
		{
			return true;
		}
		log.debug("{} is switched off in the clan config, nothing posted", bossName(trigger));
		return false;
	}

	private static boolean looksTaskRelated(String message)
	{
		String text = Text.removeTags(message).toLowerCase();
		return !text.contains("wave") && !text.startsWith("challenge complete:")
			&& TASK_RELATED_PHRASES.stream().anyMatch(text::contains);
	}

	private void queueCompletion(String trigger)
	{
		queueCompletion(trigger, 0);
	}

	private void queueCompletion(String trigger, int killCount)
	{
		pendingCompletions.add(new PendingCompletion(trigger, client.getTickCount(), killCount));
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		soloKillWatch.onTick(() -> client.getTopLevelWorldView().players());
		if (clanInInstance.onTick())
		{
			seePlayersAlreadyInInstance();
		}
		readTradeConfirmScreen();
		if (buyInAccountPending)
		{
			showBuyInsOfAccountOnceKnown();
		}
		if (clogSettingCheckPending)
		{
			warnIfCollectionLogChatDisabled();
		}
		if (setupWarningPending && client.getTickCount() - loginTick >= SETUP_WARNING_DELAY_TICKS)
		{
			warnAboutSetup();
			retryPendingPosts();
		}

		Player localPlayer = client.getLocalPlayer();
		if (localPlayer != null)
		{
			contractTracker.onInstanceState(client.getTopLevelWorldView().isInstance(), client.getTickCount());
		}

		int tick = client.getTickCount();
		gameViewWatch.onTick(tick);
		clogUnlockPairing.onTick(tick);
		if (thresholdCheckDue(tick))
		{
			thresholdCheckPending = false;
			checkThresholdTasks();
		}
		List<PendingCompletion> due = pendingCompletions.stream()
			.filter(pending -> tick - pending.getTick() >= COMPLETION_DELAY_TICKS)
			.collect(Collectors.toList());
		pendingCompletions.removeAll(due);
		for (PendingCompletion pending : due)
		{
			List<TimedLine> times = recentTimes.stream()
				.filter(time -> Math.abs(time.getTick() - pending.getTick()) <= COMPLETION_DELAY_TICKS)
				.map(TickedTime::getLine)
				.collect(Collectors.toList());
			handleCompletion(pending.getTrigger(), times, pending.getKillCount());
			List<PersonalBest> bests = recentPersonalBests.stream()
				.filter(best -> Math.abs(best.getTick() - pending.getTick()) <= COMPLETION_DELAY_TICKS)
				.map(TickedPersonalBest::getBest)
				.collect(Collectors.toList());
			rememberToaTotalBest(pending.getTrigger(), bests);
			reportPersonalBests(pending.getTrigger(), bests);
		}
		recentTimes.removeIf(time -> tick - time.getTick() > RECENT_TIME_MAX_AGE_TICKS);
		recentPersonalBests.removeIf(best -> tick - best.getTick() > RECENT_TIME_MAX_AGE_TICKS);
		reportActivity(tick);
		untrackedDrops.due(tick).forEach(loot -> handleLoot(loot.getSource(), itemStacks(loot.getItems())));
	}

	private void awaitLootTrackerFor(String item, int tick)
	{
		if (LootTrackerSettledContent.insideContentTheLootTrackerSettlesItself(client))
		{
			return;
		}
		int itemId = itemId(item);
		if (itemId < 0)
		{
			log.debug("New collection log item {} has no known item id, so it cannot be judged as a drop", item);
			return;
		}
		if (fallbackSwitchedOffFor(item, itemId))
		{
			log.debug("New collection log item {} is left to the Loot Tracker: the clan config skips it or its log page", item);
			return;
		}
		untrackedDrops.collectionLogItem(new NamedItem(item, itemId, 1), tick);
	}

	private boolean fallbackSwitchedOffFor(String item, int itemId)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (remoteConfig == null)
		{
			return false;
		}
		CollectionLogFallback rules = remoteConfig.getCollectionLogFallback();
		return rules.skips(item, rules.needsLogPages() ? logPages().namesFor(itemId) : Set.of());
	}

	// The pages only change with the game cache; read again while the cache had no log yet
	private CollectionLogPages logPages()
	{
		if (!collectionLogPages.isKnown())
		{
			collectionLogPages = readLogPages();
		}
		return collectionLogPages;
	}

	private CollectionLogPages readLogPages()
	{
		try
		{
			return CollectionLogPages.read(client);
		}
		catch (RuntimeException e)
		{
			if (!logPagesFailureLogged)
			{
				logPagesFailureLogged = true;
				log.info("Collection log pages could not be read from the cache, so no log page is skipped", e);
			}
			return CollectionLogPages.unknown();
		}
	}

	private static List<ItemStack> itemStacks(List<NamedItem> items)
	{
		return items.stream().map(item -> new ItemStack(item.getId(), item.getQuantity())).collect(Collectors.toList());
	}

	private boolean thresholdCheckDue(int tick)
	{
		return thresholdCheckPending && tick - loginTick >= BASELINE_DELAY_TICKS && gameViewWatch.shown(tick)
			&& remoteConfigService.current() != null;
	}

	private boolean welcomeScreenOpen()
	{
		Widget welcomeScreen = client.getWidget(InterfaceID.WelcomeScreen.UNIVERSE);
		return welcomeScreen != null && !welcomeScreen.isHidden();
	}

	@Value
	private static class PendingCompletion
	{
		String trigger;
		int tick;
		int killCount;
	}

	@Value
	private static class TickedTime
	{
		TimedLine line;
		int tick;
	}

	@Value
	private static class TickedPersonalBest
	{
		PersonalBest best;
		int tick;
	}

	private void reportActivity(int tick)
	{
		itemNameIndex.onTick();
		collectionLogCapture.onTick(tick).ifPresent(this::onCollectionLogCaptured);
		if (!accountSettledAfterLogin(tick))
		{
			return;
		}
		reportStoredPersonalBests();
		BotTarget target = target();
		if (target == null)
		{
			return;
		}
		if (caSnapshotPending)
		{
			combatAchievementReader.readCompleted().ifPresent(completed ->
			{
				caSnapshotPending = false;
				activityReporter.reportCaSnapshot(target, account(), client.getAccountHash(), completed);
				caJudgementPending = true;
			});
		}
		if (gameViewWatch.shown(tick))
		{
			judgeFromGameDataOnceAllowed();
		}
		if (statusCheckPending)
		{
			statusCheckPending = false;
			activityReporter.reportStatusIfChanged(target, account(), client.getAccountHash(),
				combatAchievementReader.readStatus(), collectionLogReader.read());
		}
	}

	/**
	 * Snapshots name the account, so they wait until the game has delivered the account hash and the player's name,
	 * which arrive during the first ticks after login. The pending flags stay set until then.
	 */
	private boolean accountSettledAfterLogin(int tick)
	{
		return tick - loginTick >= BASELINE_DELAY_TICKS && client.getAccountHash() != -1 && !account().isEmpty();
	}

	private void onCollectionLogCaptured(CapturedLog captured)
	{
		if (!canPostForClan())
		{
			collectionLogCapture.allowAgain();
			return;
		}
		BotTarget target = target();
		if (target != null)
		{
			activityReporter.reportClogSnapshot(target, account(), client.getAccountHash(), captured);
		}
		checkClogTasksOnWholeLog(captured.getItems());
	}

	/**
	 * Every one-time collection log task is judged on the whole log whenever the log is opened, so items owned before
	 * the plugin was installed count. Repeatable tasks are only judged per new item, since the whole log would complete
	 * them again at every opening.
	 */
	private void checkClogTasksOnWholeLog(List<OwnedItem> ownedItems)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		List<String> owned = ownedItems.stream().map(OwnedItem::getName).collect(Collectors.toList());
		List<TaskDefinition> completed = new ArrayList<>();
		Map<String, String> singleItems = new HashMap<>();
		for (TaskDefinition task : taskMatcher.byTrigger(remoteConfig, Triggers.CLOG))
		{
			if (!awaitsWholeLogJudgement(task))
			{
				continue;
			}
			Set<String> progress = new HashSet<>(progressStore.loggedItems(task.getId()));
			progress.addAll(clogTaskEvaluator.ownedOf(task, owned));
			if (clogTaskEvaluator.isComplete(task, progress))
			{
				completed.add(task);
				if (progress.size() == 1)
				{
					singleItems.put(task.getId(), progress.iterator().next());
				}
			}
			progressStore.saveLoggedItems(task.getId(), progress);
		}
		if (!completed.isEmpty())
		{
			postClogTasks(completed, singleItems);
		}
	}

	private boolean awaitsWholeLogJudgement(TaskDefinition task)
	{
		return task.isOnce() && notYetPosted(task);
	}

	/**
	 * A task completed by a single item names that item, like a task completed by a new item in chat does.
	 */
	private void postClogTasks(List<TaskDefinition> tasks, Map<String, String> singleItems)
	{
		Instant completedAt = Instant.now();
		String account = account();
		List<PostPayload> posts = new ArrayList<>();
		for (TaskDefinition task : tasks)
		{
			markCompleted(task);
			String item = singleItems.get(task.getId());
			if (item == null)
			{
				posts.add(messageFormatter.build(account, task, List.of(), completedAt));
			}
			else
			{
				posts.add(messageFormatter.buildItemTask(account, task, item, null, completedAt));
			}
		}
		postWithScreenshot(botTarget(), posts);
	}

	private void reportStoredPersonalBests()
	{
		BotTarget target = target();
		if (!pbSnapshotDue(target))
		{
			return;
		}
		pbSnapshotPending = false;
		long accountHash = client.getAccountHash();
		activityReporter.reportPbSnapshot(target, account(), accountHash,
			toaTotalBestStore.withTotalsInsteadOfChallengeTimes(accountHash, personalBestReader.read()));
		pbJudgementPending = true;
	}

	// The clan can be unknown for a while after login, and a judgement skipped then would wait for the next login
	private void judgeFromGameDataOnceAllowed()
	{
		if (!gameDataJudgementPending() || !canPostForClan())
		{
			return;
		}
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (caJudgementPending)
		{
			caJudgementPending = false;
			combatAchievementReader.readCompleted().ifPresent(completed ->
				judgeFromGameData(GAME_DATA_COMBAT_ACHIEVEMENTS, gameDataTaskEvaluator.fromCombatAchievements(remoteConfig, completed)));
		}
		if (pbJudgementPending)
		{
			pbJudgementPending = false;
			judgeFromGameData(GAME_DATA_PERSONAL_BESTS, gameDataTaskEvaluator.fromStoredBests(remoteConfig, personalBestReader.read()));
		}
	}

	private boolean gameDataJudgementPending()
	{
		return caJudgementPending || pbJudgementPending;
	}

	/**
	 * Posts the tasks the game's own records satisfy. The first time an account is judged this way, a task
	 * marked done earlier counts again, since that mark may come from a post the bot refused; a task the member
	 * already holds is refused once more and that leaves it done.
	 */
	private void judgeFromGameData(String source, List<TaskDefinition> satisfied)
	{
		long accountHash = client.getAccountHash();
		boolean firstJudgement = !progressStore.isJudgedFromGameData(source, accountHash);
		List<TaskDefinition> toPost = satisfied.stream()
			.filter(task -> worthPostingFromGameData(task.getId(), firstJudgement))
			.collect(Collectors.toList());
		progressStore.markJudgedFromGameData(source, accountHash);
		if (!toPost.isEmpty())
		{
			log.info("Posting {} tasks the game's {} records already satisfy", toPost.size(), source);
			postTasks(toPost);
		}
	}

	private boolean worthPostingFromGameData(String taskId, boolean firstJudgement)
	{
		return firstJudgement ? !settledThisLogin(taskId) : stillOpen(taskId);
	}

	private boolean settledThisLogin(String taskId)
	{
		return refusedThisLogin.contains(taskId) || postedThisLogin.contains(taskId);
	}

	// RuneLite's stored personal bests live in the game profile, which is only known once RuneLite has resolved it
	private boolean pbSnapshotDue(BotTarget target)
	{
		return target != null && pbSnapshotPending && configManager.getRSProfileKey() != null;
	}

	/**
	 * Null when nothing may be posted: no clan config, or posting not allowed.
	 */
	private BotTarget target()
	{
		return targetFor(remoteConfigService.current());
	}

	private BotTarget targetFor(RemoteConfig remoteConfig)
	{
		if (remoteConfig == null || !canPost())
		{
			return null;
		}
		return botTarget();
	}

	// Hub rules: posts may only go to an address the player set, never one read from the clan config
	private BotTarget botTarget()
	{
		return new BotTarget(botUrl(), clanToken());
	}

	private ClogLineArrival clogLineArrival()
	{
		return new ClogLineArrival(playingAccount(), Instant.now(), client.getVarpValue(VarPlayerID.COLLECTION_COUNT));
	}

	private void reportCollectionLogItem(ClogUnlock unlock, ClogLineArrival arrival)
	{
		reportCollectionLogItem(target(), unlock, arrival);
	}

	private void reportCollectionLogItem(BotTarget target, ClogUnlock unlock, ClogLineArrival arrival)
	{
		if (target == null)
		{
			return;
		}
		activityReporter.reportClog(target, unlock, arrival);
	}

	private void reportCombatAchievement(CombatAchievement achievement)
	{
		BotTarget target = target();
		if (target == null)
		{
			return;
		}
		activityReporter.reportCa(target, playingAccount(), achievement.getName(), achievement.getId(), achievement.getTier());
	}

	private int itemId(String name)
	{
		OptionalInt indexed = itemNameIndex.idOf(name);
		if (indexed.isPresent())
		{
			return indexed.getAsInt();
		}
		return itemManager.search(name).stream()
			.filter(price -> Names.same(price.getName(), name))
			.mapToInt(ItemPrice::getId)
			.findFirst()
			.orElse(-1);
	}

	// The game's total record is the account's own, so it is remembered whoever was in the team and whether or not
	// anything may be posted. A seasonal world keeps records apart from the main game, so only main game raids count,
	// and a raid the clan config switched off never gets here. An unknown team size leaves the record unfiled.
	private void rememberToaTotalBest(String trigger, List<PersonalBest> bests)
	{
		if (!isMainGameToaRaid(trigger))
		{
			return;
		}
		long accountHash = client.getAccountHash();
		int teamSize = participantReader.toaTeamSize();
		bests.stream()
			.filter(best -> best.getKind() == TimedLine.Kind.TOTAL)
			.forEach(best -> toaTotalBestStore.rememberIfFaster(accountHash, bossName(trigger), teamSize, best.getBestSeconds()));
	}

	/**
	 * Raids: the game keeps a PB per scale, so only a new record is reported. Bosses: the game keeps one PB across
	 * scales, so the plugin also reports every kill faster than its own memory for that scale.
	 */
	private void reportPersonalBests(String trigger, List<PersonalBest> bests)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (personalBestsOff(remoteConfig, bests))
		{
			notSent.wrongWorldNewRecord(postingBlock(remoteConfig), bossName(trigger), bests);
			return;
		}
		String boss = bossName(trigger);
		Optional<List<String>> team = readTeam(trigger);
		if (team.isEmpty())
		{
			log.debug("Personal best at {} not posted: the team cannot be told", boss);
			notSent.newRecord(boss, bests, NotSentReason.TEAM_UNKNOWN);
			return;
		}
		List<String> party = team.get();
		if (!membershipChecker.allMembers(client.getClanSettings(), remoteConfig.getClanName(), party))
		{
			log.debug("Personal best at {} not posted: only clan teams count, {} not found in the clan list, party was {}",
				boss, membershipChecker.notFoundAmong(client.getClanSettings(), remoteConfig.getClanName(), party), party);
			notSent.newRecord(boss, bests, NotSentReason.NOT_ALL_CLAN);
			return;
		}
		int teamSize = teamSize(party);
		BotTarget target = botTarget();
		if (trigger.startsWith(Triggers.RAID_PREFIX))
		{
			reportRaidBests(target, boss, bests, teamSize, party);
		}
		else
		{
			reportBossBests(target, boss, bests, teamSize, party);
		}
	}

	private void reportRaidBests(BotTarget target, String boss, List<PersonalBest> bests, int teamSize, List<String> party)
	{
		for (PersonalBest best : bests)
		{
			if (best.isNewRecord())
			{
				postBest(target, boss, TimeFormat.of(best.getBestSeconds()), best.getKind(), teamSize, party, PersonalBestClaim.NEW_RECORD);
			}
		}
	}

	private void reportBossBests(BotTarget target, String boss, List<PersonalBest> bests, int teamSize, List<String> party)
	{
		long accountHash = client.getAccountHash();
		ScaleBestStore seasonBests = scaleBestStore.forSeason(pbSeasonStart());
		for (PersonalBest best : bests)
		{
			double run = best.getRunSeconds();
			if (worthPostingAtScale(seasonBests, accountHash, boss, best, teamSize))
			{
				seasonBests.saveBest(accountHash, boss, best.getKind(), teamSize, run);
				postBest(target, boss, TimeFormat.of(run), best.getKind(), teamSize, party,
					best.isNewRecord() ? PersonalBestClaim.NEW_RECORD : PersonalBestClaim.FASTEST_AT_SCALE);
			}
		}
	}

	private static boolean worthPostingAtScale(ScaleBestStore seasonBests, long accountHash, String boss, PersonalBest best, int teamSize)
	{
		return best.isNewRecord() || seasonBests.isFasterThanStored(accountHash, boss, best.getKind(), teamSize, best.getRunSeconds());
	}

	private void postBest(BotTarget target, String boss, String time, TimedLine.Kind kind, int teamSize, List<String> party,
		PersonalBestClaim claim)
	{
		Account account = playingAccount();
		PostPayload payload = account.stamp(
			activityFormatter.personalBest(account.getName(), boss, time, kind, teamSize, party, claim, Instant.now()));
		screenshotService.capture(png -> activityReporter.send(target, payload, png));
	}

	/** The whole team behind a kill or a loot, outsiders included, or empty when it cannot be told. */
	private Optional<List<String>> readTeam(String trigger)
	{
		if (teamCannotBeToldFromBystanders(trigger))
		{
			log.debug("Team at {} unknown: not in an instance, so bystanders cannot be told from the team", bossName(trigger));
			return Optional.empty();
		}
		List<String> party = soloByTheGamesCount() ? List.of(account()) : participantReader.read(trigger);
		if (teamNotFullyRead(trigger, party))
		{
			log.debug("Team at {} unknown: team size {} but only {} found, cannot verify the clan check", bossName(trigger), gamesTeamSize(trigger), party);
			return Optional.empty();
		}
		return Optional.of(party);
	}

	private boolean teamNotFullyRead(String trigger, List<String> party)
	{
		return party.isEmpty() || partyOnlyPartlyRead(trigger, party);
	}

	/**
	 * Raids read their party list. Other bosses only count inside an instance, where everyone present fought; on an
	 * open world nobody can tell the team from bystanders, so those kills are submitted by hand (decided with the
	 * PB board owner, 2026-10-18). The Nightmare prints its own team size, so a solo kill there is certain whoever
	 * else stands in the arena.
	 */
	private boolean teamCannotBeToldFromBystanders(String trigger)
	{
		return outsideInstance(trigger) && !soloByTheGamesCount();
	}

	private boolean outsideInstance(String trigger)
	{
		return !trigger.startsWith(Triggers.RAID_PREFIX) && !client.getTopLevelWorldView().isInstance();
	}

	private boolean soloByTheGamesCount()
	{
		return knowsTeamSizeFromChat() && lastRaidTeamSize == 1;
	}

	private boolean personalBestsOff(RemoteConfig remoteConfig, List<PersonalBest> bests)
	{
		return bests.isEmpty() || personalBestsOff(remoteConfig);
	}

	private boolean personalBestsOff(RemoteConfig remoteConfig)
	{
		return remoteConfig == null || !canPost();
	}

	// Chambers of Xeric and the Nightmare print their team size, which beats counting players in the scene
	private int teamSize(List<String> party)
	{
		return knowsTeamSizeFromChat() ? lastRaidTeamSize : party.size();
	}

	private boolean knowsTeamSizeFromChat()
	{
		return client.getTickCount() - lastRaidTeamSizeTick <= TEAM_SIZE_MAX_AGE_TICKS;
	}

	private boolean knowsCoxTeamSize(String trigger)
	{
		return isChambersOfXeric(trigger) && knowsTeamSizeFromChat();
	}

	/**
	 * The party list can hold fewer names than the game's team size, Chambers of Xeric's side panel and the
	 * Fractured Archive's name slots alike, and then the missing players cannot be checked against the clan.
	 */
	private boolean partyOnlyPartlyRead(String trigger, List<String> party)
	{
		return party.size() < gamesTeamSize(trigger);
	}

	/**
	 * The team size the game itself states, from the chat line or the party slots, or 0 when it states none. Chambers
	 * of Xeric states it only in its completion message, so it is kept for the reward chest until the raid is left.
	 */
	private int gamesTeamSize(String trigger)
	{
		if (isChambersOfXeric(trigger))
		{
			return knowsTeamSizeFromChat() ? lastRaidTeamSize : coxTeamSizeUntilLeft;
		}
		return participantReader.gamesTeamSize(trigger);
	}

	private static String bossName(String trigger)
	{
		int colon = trigger.indexOf(':');
		return colon < 0 ? trigger : trigger.substring(colon + 1);
	}

	@Subscribe
	public void onLootReceived(LootReceived event)
	{
		int tick = client.getTickCount();
		event.getItems().forEach(item -> clogUnlockPairing.onReceived(item.getId(), tick));
		untrackedDrops.lootTrackerReported(
			event.getItems().stream().map(item -> itemName(item.getId())).collect(Collectors.toList()), tick);
		if (event.getType() == LootRecordType.PLAYER || PVP_LOOT_CHEST.equals(event.getName()))
		{
			log.debug("Ignoring PvP loot from {}", event.getName());
			return;
		}
		handleLoot(event.getName(), event.getItems());
	}

	private CompletableFuture<Void> refreshRemoteConfig()
	{
		return remoteConfigService.refresh(config.enabled() ? config.configUrl() : null);
	}

	private static boolean isChambersOfXeric(String trigger)
	{
		return trigger.startsWith(Triggers.raid("Chambers of Xeric"));
	}

	private boolean isMainGameToaRaid(String trigger)
	{
		return trigger.startsWith(Triggers.raid("Tombs of Amascut")) && onMainGameWorld();
	}

	private void handleCompletion(String trigger, List<TimedLine> times, int killCount)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		Player localPlayer = client.getLocalPlayer();
		if (!canPost() || remoteConfig == null || localPlayer == null)
		{
			log.debug("Ignoring {}: clan config loaded={}, local player={}", trigger, remoteConfig != null, localPlayer != null);
			notSent.wrongWorldTasks(postingBlock(remoteConfig), () -> tasksMetByTheTeamInSight(remoteConfig, trigger, times, killCount));
			return;
		}

		List<String> participants = participantReader.read(trigger);
		if (partyOnlyPartlyRead(trigger, participants))
		{
			int gamesTeamSize = gamesTeamSize(trigger);
			log.info("Not posted {}: team size {} but only {} found, cannot verify the clan check", trigger, gamesTeamSize, participants);
			notSent.tasks(unpostedTasksMet(taskMatcher.match(remoteConfig, trigger, gamesTeamSize), times, gamesTeamSize, killCount),
				NotSentReason.TEAM_UNKNOWN);
			return;
		}
		int teamSize = taskTeamSize(trigger, participants);
		List<TaskDefinition> tasks = unpostedTasksMet(taskMatcher.match(remoteConfig, trigger, participants.size()), times, teamSize, killCount);
		if (tasks.isEmpty())
		{
			boolean anyCandidate = taskMatcher.byTrigger(remoteConfig, trigger).stream().anyMatch(this::notYetPosted);
			if (anyCandidate)
			{
				log.info("Not posted {}: {} players, team size {}, kill count {} and times {} did not meet any task", trigger, participants.size(), teamSize, killCount, times);
			}
			return;
		}

		postSoloAndClanOnly(remoteConfig, trigger, tasks, participants);
	}

	private List<TaskDefinition> tasksMetByTheTeamInSight(RemoteConfig remoteConfig, String trigger, List<TimedLine> times, int killCount)
	{
		List<String> participants = participantReader.read(trigger);
		return unpostedTasksMet(taskMatcher.match(remoteConfig, trigger, participants.size()), times, taskTeamSize(trigger, participants), killCount);
	}

	private int taskTeamSize(String trigger, List<String> participants)
	{
		return knowsCoxTeamSize(trigger) ? lastRaidTeamSize : participants.size();
	}

	private List<TaskDefinition> unpostedTasksMet(List<TaskDefinition> matched, List<TimedLine> times, int teamSize, int killCount)
	{
		return matched.stream()
			.filter(this::notYetPosted)
			.filter(task -> timedTaskFilter.accepts(task, times, teamSize, killCount))
			.collect(Collectors.toList());
	}

	private void postSoloAndClanOnly(RemoteConfig remoteConfig, String trigger, List<TaskDefinition> tasks, List<String> participants)
	{
		ClanSettings clan = client.getClanSettings();
		if (!membershipChecker.isClan(clan, remoteConfig.getClanName()))
		{
			log.info("Not posted {}: clan settings missing or not in the configured clan", trigger);
			return;
		}
		List<TaskDefinition> soloTasks = tasks.stream().filter(task -> !task.isClanOnly()).collect(Collectors.toList());
		List<TaskDefinition> clanOnlyTasks = tasks.stream().filter(TaskDefinition::isClanOnly).collect(Collectors.toList());
		List<String> party = clanPartyToName(trigger, clan, remoteConfig, participants);
		if (!soloTasks.isEmpty())
		{
			postTasks(soloTasks, party);
		}
		if (clanOnlyTasks.isEmpty())
		{
			return;
		}
		if (membershipChecker.allMembers(clan, remoteConfig.getClanName(), participants))
		{
			postTasks(clanOnlyTasks, party);
		}
		else
		{
			log.info("Not posted {}: {} not found in the clan list of {} members, party was {}", trigger,
				membershipChecker.notFoundAmong(clan, remoteConfig.getClanName(), participants), clan.getMembers().size(), participants);
			notSent.tasks(clanOnlyTasks, NotSentReason.NOT_ALL_CLAN);
		}
	}

	/**
	 * The clan members in the team, for the post. Outside an instance the players around are bystanders, not a
	 * team, so nobody is named there.
	 */
	private List<String> clanPartyToName(String trigger, ClanSettings clan, RemoteConfig remoteConfig, List<String> participants)
	{
		if (outsideInstance(trigger))
		{
			return List.of();
		}
		return membershipChecker.membersAmong(clan, remoteConfig.getClanName(), participants);
	}

	private void checkThresholdTasks()
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (!canPostForClan())
		{
			return;
		}

		Set<String> worn = itemNames(client.getItemContainer(InventoryID.WORN));
		Set<String> held = new HashSet<>(worn);
		held.addAll(itemNames(client.getItemContainer(InventoryID.INV)));
		int clogCount = client.getVarpValue(VarPlayerID.COLLECTION_COUNT);
		log.debug("Threshold check: {} collection log slots", clogCount);
		List<TaskDefinition> reached = new ArrayList<>();
		for (TaskDefinition task : remoteConfig.getTasks())
		{
			Optional<Boolean> satisfied = thresholdSatisfied(task, worn, held, clogCount);
			if (satisfied.isEmpty() || !stillOpen(task.getId()))
			{
				continue;
			}
			if (satisfied.get())
			{
				markCompleted(task);
				reached.add(task);
			}
		}
		if (!reached.isEmpty())
		{
			postTasks(reached);
		}
	}

	private Optional<Boolean> thresholdSatisfied(TaskDefinition task, Set<String> worn, Set<String> held, int clogCount)
	{
		String trigger = task.getTrigger();
		if (trigger == null)
		{
			return Optional.empty();
		}
		if (Names.same(trigger, Triggers.EQUIP))
		{
			return Optional.of(thresholdTaskEvaluator.isEquipped(task, worn));
		}
		if (Names.same(trigger, Triggers.CLOG_COUNT))
		{
			return clogCount > 0 ? Optional.of(thresholdTaskEvaluator.hasCount(task, clogCount)) : Optional.empty();
		}
		if (Names.same(trigger, Triggers.HOLD))
		{
			return Optional.of(thresholdTaskEvaluator.isEquipped(task, held));
		}
		if (trigger.toUpperCase().startsWith(Triggers.XP_PREFIX))
		{
			String skillName = trigger.substring(Triggers.XP_PREFIX.length());
			return Arrays.stream(Skill.values())
				.filter(skill -> Names.same(skill.getName(), skillName))
				.findFirst()
				.map(client::getSkillExperience)
				.filter(experience -> experience > 0)
				.map(experience -> thresholdTaskEvaluator.hasExperience(task, experience));
		}
		return Optional.empty();
	}

	private Set<String> itemNames(ItemContainer container)
	{
		return itemCounts(container).keySet();
	}

	private Map<String, Integer> itemCounts(ItemContainer container)
	{
		if (container == null)
		{
			return Map.of();
		}
		return Arrays.stream(container.getItems())
			.filter(item -> item.getId() > 0)
			.collect(Collectors.toMap(
				item -> itemManager.getItemComposition(item.getId()).getName(),
				item -> Math.max(1, item.getQuantity()),
				Integer::sum));
	}

	private void handleDelve(int level)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (!canPostForClan())
		{
			return;
		}
		List<TaskDefinition> tasks = taskMatcher.byTrigger(remoteConfig, Triggers.DELVE).stream()
			.filter(this::notYetPosted)
			.filter(task -> level >= task.getMinLevel())
			.collect(Collectors.toList());
		if (!tasks.isEmpty())
		{
			postTasks(tasks);
		}
	}

	private void handlePersonalTrigger(String trigger)
	{
		handlePersonalTrigger(List.of(trigger));
	}

	/**
	 * Several triggers describe the same event, such as a combat achievement's name and id, so a task listing
	 * both is still posted once.
	 */
	private void handlePersonalTrigger(List<String> triggers)
	{
		String trigger = triggers.get(0);
		RemoteConfig remoteConfig = remoteConfigService.current();
		Player localPlayer = client.getLocalPlayer();
		if (!canPost() || remoteConfig == null || localPlayer == null)
		{
			log.debug("Ignoring {}: clan config loaded={}, local player={}", trigger, remoteConfig != null, localPlayer != null);
			return;
		}

		List<String> participants = participantReader.read(trigger);
		List<TaskDefinition> tasks = taskMatcher.match(remoteConfig, triggers, participants.size()).stream()
			.filter(this::notYetPosted)
			.collect(Collectors.toList());
		if (!tasks.isEmpty())
		{
			postSoloAndClanOnly(remoteConfig, trigger, tasks, participants);
		}
	}

	private void handleCollectionLog(String item)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (!canPostForClan())
		{
			log.info("Ignoring collection log item {}: posting disabled, clan config missing or not in the configured clan", item);
			return;
		}

		boolean matchedAnyTask = false;
		List<TaskDefinition> completed = new ArrayList<>();
		for (TaskDefinition task : taskMatcher.byTrigger(remoteConfig, Triggers.CLOG))
		{
			if (!notYetPosted(task))
			{
				continue;
			}
			Optional<Set<String>> progressAfter = clogTaskEvaluator.progressAfter(task, progressStore.loggedItems(task.getId()), item);
			matchedAnyTask = matchedAnyTask || progressAfter.isPresent();
			progressAfter.ifPresent(progress ->
			{
				if (clogTaskEvaluator.isComplete(task, progress))
				{
					completed.add(task);
				}
				progressStore.saveLoggedItems(task.getId(), progressToKeep(task, progress));
			});
		}
		if (completed.isEmpty())
		{
			if (!matchedAnyTask)
			{
				log.info("Collection log item {} is not part of any clan task", item);
			}
			return;
		}
		Instant completedAt = Instant.now();
		String account = account();
		List<PostPayload> posts = new ArrayList<>();
		for (TaskDefinition task : completed)
		{
			if (task.isOnce())
			{
				markCompleted(task);
			}
			posts.add(messageFormatter.buildItemTask(account, task, item, null, completedAt));
		}
		postWithScreenshot(botTarget(), posts);
	}

	private void postTasks(List<TaskDefinition> tasks)
	{
		postTasks(tasks, List.of());
	}

	private void postTasks(List<TaskDefinition> tasks, List<String> party)
	{
		Instant completedAt = Instant.now();
		String account = account();
		List<PostPayload> posts = new ArrayList<>();
		for (TaskDefinition task : tasks)
		{
			if (task.isOnce())
			{
				markCompleted(task);
			}
			posts.add(messageFormatter.build(account, task, party, completedAt));
		}
		postWithScreenshot(botTarget(), posts);
	}

	private void markCompleted(TaskDefinition task)
	{
		progressStore.markCompleted(task.getId());
		postedThisLogin.add(task.getId());
	}

	private boolean notYetPosted(TaskDefinition task)
	{
		return !task.isOnce() || stillOpen(task.getId());
	}

	// A one-time task keeps its counted items, so one the bot refused for the member's setup completes again from
	// the next item; a repeatable task starts over
	private static Set<String> progressToKeep(TaskDefinition task, Set<String> progress)
	{
		return task.isOnce() ? progress : Set.of();
	}

	// A one-time task is open until the bot took it, and rests until the next login once the member's setup refused it
	private boolean stillOpen(String taskId)
	{
		return !progressStore.isCompleted(taskId) && !refusedThisLogin.contains(taskId);
	}

	/**
	 * A one-time task is marked done when it is posted, so it is not posted twice while the bot answers. A
	 * refusal about the member's setup, a name not in the clan sheet or a rank too low, reopens it, so it posts
	 * again once that is fixed; a refusal because the member already holds the task leaves it done.
	 */
	@Override
	public void taskAnswered(String taskId, BotReply reply)
	{
		if (reply.isRecorded() || TaskRefusal.closesTheTask(reply))
		{
			return;
		}
		refusedThisLogin.add(taskId);
		progressStore.clearCompleted(taskId);
	}

	@Override
	public void postRecorded()
	{
		sidePanel.postRecorded();
	}

	private void warnIfCollectionLogChatDisabled()
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (!config.enabled() || remoteConfig == null)
		{
			return;
		}
		clogSettingCheckPending = false;
		int setting = client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM);
		log.debug("Collection log notification setting is {}", setting);
		if ((setting & COLLECTION_LOG_CHAT_BIT) == 0 && !taskMatcher.byTrigger(remoteConfig, Triggers.CLOG).isEmpty())
		{
			warnInChat("Slay Clan: turn on the game setting 'Collection log - New addition notification', otherwise collection log tasks are not detected.");
		}
	}

	private void handleLoot(String source, Collection<ItemStack> items)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		Player localPlayer = client.getLocalPlayer();
		if (remoteConfig == null || localPlayer == null)
		{
			return;
		}

		if (!lootRouter.hasDropTask(remoteConfig))
		{
			logNoDropTaskOnce(remoteConfig);
		}
		if (!lootRouter.judgesLoot(remoteConfig))
		{
			log.debug("Ignoring loot from {}: no loot task", source);
			return;
		}

		List<PricedItem> pricedItems = items.stream().map(this::price).collect(Collectors.toList());
		LootRouting routing = lootRouter.route(remoteConfig, source, pricedItems, this::notYetPosted);
		List<ValuableDrop> drops = routing.getDrops();
		routing.getLeftOut().forEach(skipped -> logValuableDropNotPosted(skipped.getItemName(), skipped.getValue(), skipped.logReason()));
		List<LootMatch> lootMatches = routing.getLootMatches();
		PostingCheck posting = postingCheck(remoteConfig);
		notSent.skippedDrops(posting.getBlock(), routing.leftOutAsNotSent());
		if (posting.getClanBlocker().isPresent())
		{
			logBlockedDropOncePerLogin(drops, posting.getClanBlocker().get());
			log.debug("Ignoring loot from {}: {}", source, posting.getClanBlocker().get());
			notSent.wrongWorldLoot(posting.getBlock(), routing.dropItems(), routing.lootTasksAsNotSent());
			return;
		}

		Optional<ClanTeam> team = teamToRead(drops, lootMatches, source) ? clanTeamAt(source, remoteConfig) : Optional.empty();
		Instant completedAt = Instant.now();
		String account = account();
		List<PostPayload> posts = new ArrayList<>();
		DropOrigin origin = new DropOrigin(source, team, withoutClanMembers(source, account, team));
		for (ValuableDrop drop : drops)
		{
			posts.add(messageFormatter.buildDrop(account, drop, origin, completedAt));
		}
		for (LootMatch match : lootMatches)
		{
			TaskDefinition task = match.getTask();
			if (lacksTheClanTeamItNeeds(task, team))
			{
				log.debug("Not posted {} from {}: only an all-clan team counts, and this team was not one or could not be read", task.getName(), source);
				notSent.lootTaskWithoutClanTeam(task.getName(), team.isPresent());
				continue;
			}
			posts.add(messageFormatter.buildItemTask(account, task, match.getItemName(), source, clanPartyFor(task, team), completedAt));
			if (task.isOnce())
			{
				markCompleted(task);
			}
		}
		if (!posts.isEmpty())
		{
			postWithScreenshot(botTarget(), posts);
		}
	}

	// The blocker is the same for every drop until the settings change, so one example per login is enough
	private void logBlockedDropOncePerLogin(List<ValuableDrop> drops, String blocker)
	{
		drops.stream().findFirst().filter(drop -> !blockedDropLogged).ifPresent(drop ->
		{
			blockedDropLogged = true;
			logValuableDropNotPosted(drop.getItemName(), drop.getValue(), blocker);
		});
	}

	// At INFO so the reason reaches the member's client.log; only items at or above minValue get here
	private void logValuableDropNotPosted(String itemName, long value, String reason)
	{
		log.info("Valuable drop {} ({} gp) not posted: {}", itemName, String.format(Locale.ROOT, "%,d", value), reason);
	}

	private void logNoDropTaskOnce(RemoteConfig remoteConfig)
	{
		if (!noDropTaskLogged)
		{
			noDropTaskLogged = true;
			log.info("No DROP task in the clan config, so {}",
				remoteConfig.getPieceDrops().isEmpty() ? "valuable drops are not posted" : "only piece drops are posted");
		}
	}

	private Optional<Boolean> withoutClanMembers(String source, String account, Optional<ClanTeam> team)
	{
		if (outsideInstance(lootTrigger(source)))
		{
			return wasAloneOutsideInstance(source) ? Optional.of(true) : Optional.empty();
		}
		return team
			.flatMap(clanTeam -> clanInInstance.withoutClanMembers(account, clanTeam.getClanMembers()))
			.filter(without -> !isDoubtfulYes(without, source));
	}

	private boolean isDoubtfulYes(boolean withoutClanMembers, String source)
	{
		return withoutClanMembers && mayHaveBeenHelpedByAnAlt(source);
	}

	// An item known only from the collection log does not say what it came from, so it may be from a team's chest
	private boolean wasAloneOutsideInstance(String source)
	{
		return !UntrackedDrops.COLLECTION_LOG_SOURCE.equals(source) && soloKillWatch.noClanMemberNearby() && !soloKillWatch.foughtWithOthers();
	}

	// A clan mate on an alt outside the clan looks like a stranger. Teammates always hurt the same monsters in a raid, so
	// there it would say nothing and the party list alone decides
	private boolean mayHaveBeenHelpedByAnAlt(String source)
	{
		return !RAID_CHEST_SOURCES.contains(source) && soloKillWatch.foughtWithOthers();
	}

	// The collection log line says nothing about where the item came from, so whoever stands nearby is no team
	private static boolean teamToRead(List<ValuableDrop> drops, List<LootMatch> lootMatches, String source)
	{
		return !UntrackedDrops.COLLECTION_LOG_SOURCE.equals(source) && teamMatters(drops, lootMatches);
	}

	private static boolean teamMatters(List<ValuableDrop> drops, List<LootMatch> lootMatches)
	{
		return !drops.isEmpty() || lootMatches.stream().anyMatch(match -> match.getTask().isClanOnly());
	}

	private Optional<ClanTeam> clanTeamAt(String source, RemoteConfig remoteConfig)
	{
		return readTeam(lootTrigger(source))
			.map(team -> membershipChecker.team(client.getClanSettings(), remoteConfig.getClanName(), team));
	}

	/**
	 * A raid chest is judged by the raid's party, any other source like a boss kill: the players in the instance,
	 * or nobody on an open world, where bystanders cannot be told from the team.
	 */
	private static String lootTrigger(String source)
	{
		return RAID_CHEST_SOURCES.contains(source) ? Triggers.raid(source) : Triggers.kill(source);
	}

	private static boolean lacksTheClanTeamItNeeds(TaskDefinition task, Optional<ClanTeam> team)
	{
		return task.isClanOnly() && !team.map(ClanTeam::isWholeTeamInClan).orElse(false);
	}

	private static List<String> clanPartyFor(TaskDefinition task, Optional<ClanTeam> team)
	{
		return team.filter(clanTeam -> task.isClanOnly()).map(ClanTeam::getClanMembers).orElse(List.of());
	}

	private PricedItem price(ItemStack item)
	{
		ItemComposition dropped = itemManager.getItemComposition(item.getId());
		int itemId = itemManager.canonicalize(item.getId());
		return new PricedItem(
			itemManager.getItemComposition(itemId).getName(),
			Math.max(1, item.getQuantity()),
			geGuidePrice(itemId),
			dropped.isStackable());
	}

	private long gePriceOfItemNamed(String name)
	{
		OptionalInt id = finishedItems.idOf(name);
		return id.isPresent() ? geGuidePrice(id.getAsInt()) : 0;
	}

	// Matches the in-game drop broadcast, whatever price source the member set in RuneLite
	private long geGuidePrice(int itemId)
	{
		return itemManager.getItemPriceWithSource(itemId, false);
	}

	private void postWithScreenshot(BotTarget target, List<PostPayload> posts)
	{
		Account account = playingAccount();
		screenshotService.capture(png ->
		{
			if (png == null)
			{
				clientThread.invoke(() -> warnInChat("Slay Clan: the screenshot failed, the post goes to the clan without one."));
			}
			posts.forEach(payload -> activityReporter.send(target, withScreenshotOutcome(account.stamp(payload), png), png));
		});
	}

	private static PostPayload withScreenshotOutcome(PostPayload payload, byte[] png)
	{
		return png == null ? PostProblems.with(payload, PostProblems.SCREENSHOT_FAILED) : payload;
	}

	// The account is read on the client thread and the queue in the profile on the executor; each account retries
	// only its own queue and the shared one
	private void retryPendingPosts()
	{
		clientThread.invoke(() ->
		{
			long accountHash = client.getAccountHash();
			executor.execute(() -> retryPendingPostsOf(accountHash));
		});
	}

	/**
	 * Only one retry round runs at a time, otherwise two rounds started close together would both deliver the
	 * same post.
	 */
	private void retryPendingPostsOf(long accountHash)
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (!canPost() || remoteConfig == null || !retryInProgress.compareAndSet(false, true))
		{
			return;
		}
		try
		{
			activityReporter.retry(this::botTarget, pendingPostStore.load(accountHash, Instant.now()))
				.whenComplete((ignored, error) ->
				{
					retryInProgress.set(false);
					retryRoundsFinished.incrementAndGet();
				});
		}
		catch (RuntimeException e)
		{
			log.warn("Retrying pending posts failed", e);
			retryInProgress.set(false);
		}
	}

	private boolean canPostForClan()
	{
		return clanPostingBlocker(remoteConfigService.current()).isEmpty();
	}

	private Optional<String> clanPostingBlocker(RemoteConfig remoteConfig)
	{
		return clanPostingBlocker(postingBlockers(), clanSideBlocker(remoteConfig));
	}

	private Optional<String> clanPostingBlocker(List<String> blockers, Optional<String> clanSideBlocker)
	{
		if (!canPost(blockers))
		{
			return Optional.of("posting blocked (" + String.join(", ", blockers) + ")");
		}
		return clanSideBlocker;
	}

	private PostingCheck postingCheck(RemoteConfig remoteConfig)
	{
		List<String> blockers = postingBlockers();
		Optional<String> clanSideBlocker = clanSideBlocker(remoteConfig);
		return new PostingCheck(clanPostingBlocker(blockers, clanSideBlocker), PostingBlock.of(blockers, clanSideBlocker.isPresent()));
	}

	@Value
	private static class PostingCheck
	{
		/** Why nothing can be posted for the clan right now, as the log names it. */
		Optional<String> clanBlocker;
		PostingBlock block;
	}

	private Optional<String> clanSideBlocker(RemoteConfig remoteConfig)
	{
		if (remoteConfig == null)
		{
			return Optional.of("clan config not loaded");
		}
		if (client.getLocalPlayer() == null)
		{
			return Optional.of("not logged in");
		}
		if (!membershipChecker.isClan(client.getClanSettings(), remoteConfig.getClanName()))
		{
			return Optional.of("not in the configured clan " + remoteConfig.getClanName());
		}
		return Optional.empty();
	}

	private PostingBlock postingBlock(RemoteConfig remoteConfig)
	{
		return PostingBlock.of(postingBlockers(), clanSideBlocker(remoteConfig).isPresent());
	}

	/**
	 * Posts need the member's clan token so the bot knows whose they are, and a profile that syncs to a RuneLite
	 * account so that one-time tasks are remembered across computers and shared with alts.
	 */
	private boolean canPost()
	{
		return canPost(postingBlockers());
	}

	private boolean canPost(List<String> blockers)
	{
		if (blockedButNotYetSaid(blockers))
		{
			postingBlockedLogged = true;
			log.info("Posting blocked: {}", String.join(", ", blockers));
		}
		return blockers.isEmpty();
	}

	private boolean blockedButNotYetSaid(List<String> blockers)
	{
		return !blockers.isEmpty() && !postingBlockedLogged;
	}

	private List<String> postingBlockers()
	{
		List<String> blockers = new ArrayList<>();
		if (!config.enabled())
		{
			blockers.add("plugin turned off");
		}
		if (!hasSecretSafeBotUrl())
		{
			blockers.add("bot URL not usable");
		}
		if (clanToken().isEmpty())
		{
			blockers.add("clan token not set");
		}
		if (!profileSyncsToAccount())
		{
			blockers.add("profile not synced to a RuneLite account");
		}
		if (!onMainGameWorld())
		{
			blockers.add(PostingBlock.NOT_ON_A_MAIN_GAME_WORLD);
		}
		return blockers;
	}

	// Posts carry the member's token
	private boolean hasSecretSafeBotUrl()
	{
		return SecretSafeUrl.accepts(botUrl());
	}

	private String botUrl()
	{
		return trimmed(config.botUrl());
	}

	private static String trimmed(String setting)
	{
		return setting == null ? "" : setting.trim();
	}

	// A synced profile needs a RuneLite account login, and it is the sync that carries the task memory along
	private boolean profileSyncsToAccount()
	{
		ConfigProfile profile = configManager.getProfile();
		return profile != null && profile.isSync();
	}

	private String pbSeasonStart()
	{
		RemoteConfig remoteConfig = remoteConfigService.current();
		return remoteConfig == null ? null : remoteConfig.getPbSeasonStart();
	}

	private boolean onMainGameWorld()
	{
		return mainGameWorld;
	}

	private String clanToken()
	{
		return trimmed(config.clanToken());
	}

	private String account()
	{
		Player localPlayer = client.getLocalPlayer();
		return localPlayer == null || localPlayer.getName() == null ? "" : Text.sanitize(localPlayer.getName());
	}

	private Account playingAccount()
	{
		return new Account(account(), client.getAccountHash());
	}

	private void warnAboutSetup()
	{
		setupWarningPending = false;
		if (!config.enabled())
		{
			return;
		}
		warnIfBotUrlUnusable();
		if (clanToken().isEmpty())
		{
			warnInChat("Slay Clan: paste your clan token into the plugin settings, otherwise nothing is posted. Run /plugin token in the clan Discord to get one.");
		}
		if (!profileSyncsToAccount())
		{
			warnInChat("Slay Clan: log in with a RuneLite account and turn on Sync for this profile in the profile panel, otherwise nothing is posted.");
		}
		if (!onMainGameWorld())
		{
			warnInChat("Slay Clan: posts are paused on this world type and sent when you are back on a normal world.");
		}
		int dropped = pendingPostStore.takeDroppedCount();
		if (dropped > 0)
		{
			warnInChat("Slay Clan: " + dropped + " post(s) could not be delivered to the clan bot and were dropped. Submit those tasks manually.");
		}
		if (config.configUrl() == null || config.configUrl().trim().isEmpty())
		{
			warnInChat("Slay Clan: no clan config URL is set. Paste the URL from the clan Discord into the plugin settings.");
			return;
		}
		if (remoteConfigService.lastRefreshFailed())
		{
			warnInChat("Slay Clan: the clan config could not be loaded. Check the config URL in the plugin settings, or ask the clan staff if the config was changed.");
		}
		RemoteConfig remoteConfig = remoteConfigService.current();
		if (remoteConfig == null)
		{
			return;
		}
		boolean needsLootTracker = lootRouter.judgesLoot(remoteConfig);
		boolean lootTrackerEnabled = pluginManager.getPlugins().stream()
			.anyMatch(plugin -> plugin instanceof LootTrackerPlugin && pluginManager.isPluginEnabled(plugin));
		if (needsLootTracker && !lootTrackerEnabled)
		{
			warnInChat("Slay Clan: enable the Loot Tracker plugin, otherwise drops and loot tasks are not detected.");
		}
	}

	private void unansweredTradesChanged(WaitingTrades trades)
	{
		waitingTradeCount = trades.getTrades().size();
		sidePanel.unansweredTradesChanged(trades, buyIns::ask);
	}

	private void remindOfWaitingTrades()
	{
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				sayIfTradesWaitUnseen();
			}
		});
	}

	// Only the side panel can answer a waiting trade, so with the panel hidden the chat is the only place it shows
	private void sayIfTradesWaitUnseen()
	{
		int waiting = waitingTradeCount;
		if (tradesWaitUnseen(waiting))
		{
			warnInChat("Slay Clan: " + waiting + " trade(s) wait for a buy-in or payout answer. Turn on Show side panel in the plugin settings to answer them.");
		}
	}

	private boolean tradesWaitUnseen(int waiting)
	{
		return waiting > 0 && !config.showSidePanel();
	}

	private void warnInChat(String message)
	{
		GameChat.warn(client, message);
	}

	// The bot answers on an HTTP thread, and the chat is only written from the client thread
	@Override
	public void tell(BotReply reply)
	{
		if (staysOutOfTheChat(reply))
		{
			return;
		}
		if (pbAnswerHidden(reply))
		{
			log.debug("Clan bot answer to a PB post kept out of the chat by the PB answers setting: {}", reply.getMessage());
			return;
		}
		clientThread.invoke(() -> sayReply(reply));
	}

	private void sayReply(BotReply reply)
	{
		String line = "Slay Clan: " + reply.getMessage();
		if (reply.isCalm())
		{
			GameChat.say(client, line);
		}
		else
		{
			warnInChat(line);
		}
	}

	private boolean staysOutOfTheChat(BotReply reply)
	{
		return reply.getMessage() == null || blockerAlreadySaid(reply);
	}

	private boolean pbAnswerHidden(BotReply reply)
	{
		return reply.isAnswerToPbPost() && !pbAnswerShown(reply);
	}

	private boolean pbAnswerShown(BotReply reply)
	{
		if (reply.asksTheMemberToAct())
		{
			return true;
		}
		PbAnswersInChat choice = config.pbAnswersInChat();
		if (choice == null)
		{
			choice = PbAnswersInChat.SENT_FOR_REVIEW_ONLY;
		}
		switch (choice)
		{
			case ALL:
				return true;
			case NONE:
				return false;
			case SENT_FOR_REVIEW_ONLY:
			default:
				return !reply.isPbTooSlowForTheBoard();
		}
	}

	private boolean blockerAlreadySaid(BotReply reply)
	{
		return reply.isBlocked() && !blockersSaid.add(reply.getBlocker());
	}

	// The setting was replaced by the clan token; the old value would otherwise sit in every profile for good
	private void forgetTheRetiredDiscordNameSetting()
	{
		configManager.unsetConfiguration(SlayClanConfig.GROUP, RETIRED_DISCORD_NAME_KEY);
	}

	@Provides
	SlayClanConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SlayClanConfig.class);
	}

	@Provides
	@Singleton
	KeptScreenshots provideKeptScreenshots()
	{
		return new KeptScreenshots(() -> getPluginDirectory().joinSegment(KEPT_SCREENSHOT_FOLDER));
	}
}
