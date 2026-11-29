package com.slayclan.panel;

import com.slayclan.SlayClanConfig;
import com.slayclan.activity.PersonalBestReader;
import com.slayclan.clan.ClanTitleIcons;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigService;
import com.slayclan.config.TaskDefinition;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PendingPostStore;
import com.slayclan.progress.TaskProgressStore;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.LongSupplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;

/**
 * Puts the Slay Clan panel in the sidebar and keeps it current. The bot is asked only while the panel is open,
 * the member is logged in and posting is set up, and never from the client thread: the request runs on OkHttp's
 * threads, the game is read on the client thread, the kept posts on the executor, and the drawing on the Swing
 * thread, which also owns every field here except the two volatile ones.
 */
@Slf4j
@Singleton
public class SidePanel
{
	private static final String HEADER_ICON = "header.png";
	private static final int SIDEBAR_ICON_SIZE = 18;
	private static final int SIDEBAR_PRIORITY = 7;
	private static final int TICK_MILLIS = 1_000;
	private static final long POSTS_REDRAW_MILLIS = 60_000;
	private static final long NO_ACCOUNT = -1;
	private static final Set<String> KEYS_THAT_CHANGE_WHO_IS_ASKED = Set.of(
		SlayClanConfig.ENABLED_KEY, SlayClanConfig.BOT_URL_KEY, SlayClanConfig.CLAN_TOKEN_KEY);
	// The player stays in the game while a new area loads or a world hop runs, and keeps its name meanwhile
	private static final Set<GameState> STATES_WITH_A_PLAYER = EnumSet.of(GameState.LOGGED_IN, GameState.LOADING, GameState.HOPPING);

	private final Client client;
	private final ClientThread clientThread;
	private final ClientToolbar clientToolbar;
	private final EventBus eventBus;
	private final SlayClanConfig config;
	private final ConfigManager configManager;
	private final RemoteConfigService remoteConfigService;
	private final PanelClient panelClient;
	private final PendingPostStore pendingPostStore;
	private final TaskProgressStore progressStore;
	private final ScheduledExecutorService executor;
	private final RankIcons icons;
	private final RefreshGate gate;
	private final LongSupplier clockMillis;
	private final Timer ticker = new Timer(TICK_MILLIS, event -> tick());

	private volatile LongSupplier secondsUntilRetry = () -> -1;
	private volatile boolean loggedIn;
	// Right after login the game has no local player yet, so what was drawn then lacks the account
	private volatile boolean redrawOnceThePlayerIsNamed;
	private boolean started;
	private SlayClanPanel panel;
	private NavigationButton navigationButton;
	private boolean open;
	private boolean asking;
	private CompletableFuture<PanelFetch> onItsWay;
	private boolean numbersDrawn;
	private long drawnAtMillis;
	private long secondsUntilRetryWhenDrawn;
	// Raised whenever the answers so far stop applying, so one still on its way is dropped
	private int generation;
	private int drawing;
	private PanelFetch latest;
	private MemberPanel numbers;

	@Value
	private static class GameRead
	{
		String playerName;
		long accountHash;
		GameProgress progress;
	}

	@Inject
	public SidePanel(Client client, ClientThread clientThread, ClientToolbar clientToolbar, EventBus eventBus, SlayClanConfig config,
		ConfigManager configManager, RemoteConfigService remoteConfigService, PanelClient panelClient, PendingPostStore pendingPostStore,
		TaskProgressStore progressStore, ScheduledExecutorService executor, SpriteManager spriteManager)
	{
		this(client, clientThread, clientToolbar, eventBus, config, configManager, remoteConfigService, panelClient, pendingPostStore,
			progressStore, executor, spriteManager, System::currentTimeMillis);
	}

	SidePanel(Client client, ClientThread clientThread, ClientToolbar clientToolbar, EventBus eventBus, SlayClanConfig config,
		ConfigManager configManager, RemoteConfigService remoteConfigService, PanelClient panelClient, PendingPostStore pendingPostStore,
		TaskProgressStore progressStore, ScheduledExecutorService executor, SpriteManager spriteManager, LongSupplier clockMillis)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.clientToolbar = clientToolbar;
		this.eventBus = eventBus;
		this.config = config;
		this.configManager = configManager;
		this.remoteConfigService = remoteConfigService;
		this.panelClient = panelClient;
		this.pendingPostStore = pendingPostStore;
		this.progressStore = progressStore;
		this.executor = executor;
		this.icons = new RankIcons(clientThread, new ClanTitleIcons(client), spriteManager);
		this.gate = new RefreshGate(clockMillis);
		this.clockMillis = clockMillis;
	}

	/** @param secondsUntilRetry seconds until the plugin sends its kept posts again, negative when it has no retry planned */
	public void startUp(LongSupplier secondsUntilRetry)
	{
		this.secondsUntilRetry = secondsUntilRetry;
		loggedIn = client.getGameState() == GameState.LOGGED_IN;
		eventBus.register(this);
		SwingUtilities.invokeLater(() ->
		{
			started = true;
			followTheShowSetting();
		});
	}

	public void shutDown()
	{
		eventBus.unregister(this);
		SwingUtilities.invokeLater(() ->
		{
			started = false;
			removeFromSidebar();
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		boolean wasLoggedIn = loggedIn;
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			loggedIn = true;
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			loggedIn = false;
		}
		if (loggedIn != wasLoggedIn)
		{
			SwingUtilities.invokeLater(this::askIfDueOrDraw);
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (thePlayerGotItsName())
		{
			redrawOnceThePlayerIsNamed = false;
			SwingUtilities.invokeLater(this::draw);
		}
	}

	private boolean thePlayerGotItsName()
	{
		return redrawOnceThePlayerIsNamed && canReadTheGame(client.getLocalPlayer());
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!SlayClanConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if (SlayClanConfig.SHOW_SIDE_PANEL_KEY.equals(event.getKey()))
		{
			SwingUtilities.invokeLater(this::followTheShowSetting);
		}
		else if (KEYS_THAT_CHANGE_WHO_IS_ASKED.contains(event.getKey()))
		{
			SwingUtilities.invokeLater(this::startOverWithTheNewSettings);
		}
	}

	/** Another profile has its own token, so nothing asked or answered for the old one may be shown. */
	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		SwingUtilities.invokeLater(() ->
		{
			followTheShowSetting();
			startOverWithTheNewSettings();
		});
	}

	private void followTheShowSetting()
	{
		if (!started)
		{
			return;
		}
		if (config.showSidePanel())
		{
			addToSidebar();
		}
		else
		{
			removeFromSidebar();
		}
	}

	private void addToSidebar()
	{
		if (panel != null)
		{
			return;
		}
		BufferedImage icon = ImageUtil.loadImageResource(SidePanel.class, HEADER_ICON);
		panel = new SlayClanPanel(icon, this::refreshPressed, this::opened, this::closed, LinkBrowser::browse);
		navigationButton = NavigationButton.builder()
			.tooltip("Slay Clan")
			.icon(sidebarIcon(icon))
			.priority(SIDEBAR_PRIORITY)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigationButton);
		draw();
	}

	private void removeFromSidebar()
	{
		ticker.stop();
		if (navigationButton != null)
		{
			clientToolbar.removeNavigation(navigationButton);
		}
		navigationButton = null;
		panel = null;
		open = false;
		forgetAnswers();
		icons.clear();
	}

	private static BufferedImage sidebarIcon(BufferedImage icon)
	{
		int width = PanelParts.widthAtHeight(icon, SIDEBAR_ICON_SIZE);
		return ImageUtil.resizeCanvas(ImageUtil.resizeImage(icon, width, SIDEBAR_ICON_SIZE), SIDEBAR_ICON_SIZE, SIDEBAR_ICON_SIZE);
	}

	private void opened()
	{
		open = true;
		ticker.start();
		askIfDueOrDraw();
	}

	private void closed()
	{
		open = false;
		ticker.stop();
	}

	private void refreshPressed()
	{
		if (gate.dueOnOpen())
		{
			ask();
		}
		else
		{
			draw();
		}
	}

	void tick()
	{
		if (panel == null)
		{
			return;
		}
		showRefreshCountdown();
		if (dueWhileOpen())
		{
			ask();
		}
		else if (keptPostsMayHaveChanged())
		{
			draw();
		}
	}

	/**
	 * The retry time and the kept posts are only read when the panel is drawn, so an open panel draws again
	 * about once a minute, and as soon as the time to the next retry jumps up, which is a retry round passing.
	 */
	private boolean keptPostsMayHaveChanged()
	{
		return open && numbersDrawn && (aMinuteHasPassedSinceTheDrawing() || secondsUntilRetry.getAsLong() > secondsUntilRetryWhenDrawn);
	}

	private boolean aMinuteHasPassedSinceTheDrawing()
	{
		return clockMillis.getAsLong() - drawnAtMillis >= POSTS_REDRAW_MILLIS;
	}

	private boolean dueWhileOpen()
	{
		return open && !asking && gate.dueWhileOpen() && setup().mayAskTheBot();
	}

	private void askIfDueOrDraw()
	{
		if (shouldAskOnShow())
		{
			ask();
		}
		else
		{
			draw();
		}
	}

	private boolean shouldAskOnShow()
	{
		return open && gate.dueOnOpen();
	}

	private void startOverWithTheNewSettings()
	{
		forgetAnswers();
		askIfDueOrDraw();
	}

	// The gate goes with the answers: with nothing to show, waiting out the minute would only show "Loading"
	private void forgetAnswers()
	{
		generation++;
		if (onItsWay != null)
		{
			onItsWay.cancel(false);
			onItsWay = null;
		}
		asking = false;
		latest = null;
		numbers = null;
		gate.reset();
	}

	private void ask()
	{
		if (canAskNow())
		{
			int asked = generation;
			CompletableFuture<PanelFetch> answer = panelClient.fetch(new BotTarget(PanelText.trimmed(config.botUrl()), PanelText.trimmed(config.clanToken())));
			asking = true;
			onItsWay = answer;
			gate.asked();
			answer.thenAccept(fetch -> SwingUtilities.invokeLater(() -> answered(fetch, asked)));
		}
		draw();
	}

	private boolean canAskNow()
	{
		return panel != null && !asking && setup().mayAskTheBot();
	}

	private void answered(PanelFetch fetch, int asked)
	{
		if (asked != generation)
		{
			return;
		}
		asking = false;
		onItsWay = null;
		latest = fetch;
		if (fetch.getOutcome() == PanelFetch.Outcome.LOADED)
		{
			numbers = fetch.getPanel();
		}
		else if (fetch.getOutcome() != PanelFetch.Outcome.UNAVAILABLE)
		{
			numbers = null;
		}
		log.debug("Side panel answer from the clan bot: {}", fetch.getOutcome());
		draw();
	}

	private PanelSetup setup()
	{
		return PanelSetup.of(config.enabled(), config.botUrl(), config.clanToken(), loggedIn);
	}

	private void draw()
	{
		if (panel == null)
		{
			return;
		}
		showRefreshCountdown();
		PanelNotice notice = PanelNotice.of(setup(), latest, numbers != null);
		panel.showNotice(notice.getText());
		int request = ++drawing;
		numbersDrawn = notice.isNumbersShown();
		if (!numbersDrawn)
		{
			panel.hideNumbers();
			return;
		}
		drawnAtMillis = clockMillis.getAsLong();
		secondsUntilRetryWhenDrawn = secondsUntilRetry.getAsLong();
		MemberPanel shown = numbers;
		clientThread.invoke(() -> readTheGameThenBuild(shown, request));
	}

	private void readTheGameThenBuild(MemberPanel shown, int request)
	{
		try
		{
			RemoteConfig clanConfig = remoteConfigService.current();
			GameRead game = readGame(clanConfig);
			executor.execute(() -> buildTheView(shown, clanConfig, game, request));
		}
		catch (RuntimeException failure)
		{
			giveUpDrawing(request, failure);
		}
	}

	private void buildTheView(MemberPanel shown, RemoteConfig clanConfig, GameRead game, int request)
	{
		try
		{
			List<PendingPost> kept = pendingPostStore.load(game.getAccountHash(), Instant.now());
			PanelView view = PanelView.of(shown, clanConfig, game.getPlayerName(), game.getProgress(), kept, untilTheNextRetry(), Instant.now());
			SwingUtilities.invokeLater(() -> show(view, request));
		}
		catch (RuntimeException failure)
		{
			giveUpDrawing(request, failure);
		}
	}

	private void giveUpDrawing(int request, RuntimeException failure)
	{
		log.debug("The side panel could not draw the bot's answer", failure);
		SwingUtilities.invokeLater(() -> showAsUnreachable(request));
	}

	// The numbers go too, so the drawing that failed is not tried again until the bot has answered anew
	private void showAsUnreachable(int request)
	{
		if (isOutdated(request))
		{
			return;
		}
		latest = PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE);
		numbers = null;
		draw();
	}

	private void show(PanelView view, int request)
	{
		if (isOutdated(request))
		{
			return;
		}
		panel.showNumbers(view, icons);
		icons.fetch(view.iconTitles(), () -> redrawWithNewIcon(view, request));
	}

	private void redrawWithNewIcon(PanelView view, int request)
	{
		if (!isOutdated(request))
		{
			panel.showNumbers(view, icons);
		}
	}

	private void showRefreshCountdown()
	{
		int seconds = gate.secondsUntilRefresh();
		panel.showRefresh(seconds > 0 ? seconds + "s" : "Refresh");
	}

	private GameRead readGame(RemoteConfig clanConfig)
	{
		Player player = client.getLocalPlayer();
		if (!canReadTheGame(player))
		{
			redrawOnceThePlayerIsNamed = true;
			return new GameRead(null, NO_ACCOUNT, GameProgress.UNKNOWN);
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
				loggedItems.put(task.getId(), progressStore.loggedItems(task.getId()).size());
			}
		}
		GameProgress progress = new GameProgress(experience, client.getVarpValue(VarPlayerID.COLLECTION_COUNT),
			new PersonalBestReader(configManager).read(), loggedItems);
		return new GameRead(player.getName(), client.getAccountHash(), progress);
	}

	private OptionalLong untilTheNextRetry()
	{
		long seconds = secondsUntilRetry.getAsLong();
		return seconds > 0 ? OptionalLong.of(seconds) : OptionalLong.empty();
	}

	private boolean canReadTheGame(Player player)
	{
		return player != null && player.getName() != null && STATES_WITH_A_PLAYER.contains(client.getGameState());
	}

	private boolean isOutdated(int request)
	{
		return panel == null || request != drawing;
	}
}
