package com.slayclan.panel;

import com.slayclan.SlayClanConfig;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import com.slayclan.config.RemoteConfig;
import com.slayclan.notsent.NotSentPost;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;

/**
 * Puts the Slay Clan panel in the sidebar and keeps it current. The bot is asked once a minute while the panel is
 * open, the member is logged in and posting is set up. While it is closed the bot is asked quietly at login, and
 * then every five minutes only while its last answer had a staff block, so the clan cash question and the sidebar
 * dot follow the bot for staff and members make no extra requests. Nothing is asked from the client thread: the
 * request runs on OkHttp's threads, the game is read on the client thread, the kept posts on the executor, and the
 * drawing on the Swing thread, which also owns every field here except the volatile ones.
 */
@Slf4j
@Singleton
public class SidePanel
{
	private static final String HEADER_ICON = "header.png";
	private static final long NO_ACCOUNT = -1;
	private static final int SIDEBAR_ICON_SIZE = 18;
	private static final int SIDEBAR_PRIORITY = 7;
	private static final int TICK_MILLIS = 1_000;
	private static final long POSTS_REDRAW_MILLIS = 60_000;
	private static final long QUIET_ASK_MINUTES = 5;
	private static final Set<String> KEYS_THAT_CHANGE_WHO_IS_ASKED = Set.of(
		SlayClanConfig.ENABLED_KEY, SlayClanConfig.BOT_URL_KEY, SlayClanConfig.CLAN_TOKEN_KEY);
	private static final RetryRounds NO_RETRY_ROUNDS = new RetryRounds()
	{
		@Override
		public long secondsUntilNext()
		{
			return -1;
		}

		@Override
		public long finished()
		{
			return 0;
		}
	};

	private final GameSide game;
	private final BotSide bot;
	private final ClientToolbar clientToolbar;
	private final EventBus eventBus;
	private final RankIcons icons;
	private final RefreshGate gate;
	private final LongSupplier clockMillis;
	private final Timer ticker = new Timer(TICK_MILLIS, event -> tick());
	private final AtomicBoolean notSentRedrawQueued = new AtomicBoolean();

	private volatile RetryRounds retryRounds = NO_RETRY_ROUNDS;
	private volatile Supplier<List<NotSentPost>> notSent = List::of;
	private volatile boolean loggedIn;
	// Right after login the game has no local player yet, so what was drawn then lacks the account
	private volatile boolean redrawOnceThePlayerIsNamed;
	private boolean started;
	private SlayClanPanel panel;
	private NavigationButton navigationButton;
	private BufferedImage sidebarIcon;
	private boolean sidebarIconDotted;
	private final Set<String> openStaffRows = new HashSet<>();
	private volatile long clanCashHeld;
	private boolean open;
	private ScheduledFuture<?> quietAsks;
	private boolean asking;
	private boolean rankUpOnItsWay;
	private Long accountAwaitingTheBotsWord;
	private final RankUpRequests rankUpRequests;
	private boolean freshAnswerWanted;
	private CompletableFuture<PanelFetch> onItsWay;
	private boolean numbersDrawn;
	private long drawnAtMillis;
	private long retryRoundsFinishedWhenDrawn;
	// Raised whenever the answers so far stop applying, so one still on its way is dropped
	private int generation;
	private int drawing;
	private PanelFetch latest;
	private volatile MemberPanel numbers;
	private long numbersAskedAtMillis;
	private WaitingTrades unansweredTrades = WaitingTrades.NONE;
	private Consumer<UnansweredTrade> answerTrade = trade ->
	{
	};
	// Null while the panel shows no numbers. An equal view is not drawn again, which would drop focus, tooltips and clicks
	private PanelView shownView;
	private PanelNotice.Drawing lastDrawing = PanelNotice.Drawing.WHOLE;

	@Inject
	public SidePanel(GameSide game, BotSide bot, ClientToolbar clientToolbar, EventBus eventBus)
	{
		this(game, bot, clientToolbar, eventBus, System::currentTimeMillis);
	}

	SidePanel(GameSide game, BotSide bot, ClientToolbar clientToolbar, EventBus eventBus, LongSupplier clockMillis)
	{
		this.game = game;
		this.bot = bot;
		this.clientToolbar = clientToolbar;
		this.eventBus = eventBus;
		this.icons = game.rankIcons();
		this.gate = new RefreshGate(clockMillis);
		this.clockMillis = clockMillis;
		this.rankUpRequests = new RankUpRequests(clockMillis);
	}

	public void startUp(RetryRounds retryRounds, Supplier<List<NotSentPost>> notSent)
	{
		this.retryRounds = retryRounds;
		this.notSent = notSent;
		loggedIn = game.isLoggedIn();
		eventBus.register(this);
		SwingUtilities.invokeLater(() ->
		{
			started = true;
			followTheShowSetting();
			if (loggedIn)
			{
				startQuietAsks();
			}
		});
	}

	public void shutDown()
	{
		eventBus.unregister(this);
		SwingUtilities.invokeLater(() ->
		{
			started = false;
			stopQuietAsks();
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
			boolean nowLoggedIn = loggedIn;
			SwingUtilities.invokeLater(() -> loginChanged(nowLoggedIn));
		}
	}

	private void loginChanged(boolean nowLoggedIn)
	{
		askIfDueOrDraw();
		if (nowLoggedIn)
		{
			startQuietAsks();
		}
		else
		{
			stopQuietAsks();
		}
	}

	private void startQuietAsks()
	{
		stopQuietAsks();
		askQuietly();
		quietAsks = bot.every(QUIET_ASK_MINUTES, () -> SwingUtilities.invokeLater(this::askQuietlyWhileStaff));
	}

	private void stopQuietAsks()
	{
		if (quietAsks != null)
		{
			quietAsks.cancel(false);
			quietAsks = null;
		}
	}

	private void askQuietlyWhileStaff()
	{
		if (hasAStaffBlock(numbers))
		{
			askQuietly();
		}
	}

	// An open panel asks once a minute by itself
	private void askQuietly()
	{
		if (!open)
		{
			ask();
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
		return redrawOnceThePlayerIsNamed && game.hasANamedPlayer();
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
		else if (SlayClanConfig.SHOW_CLAN_RANKING_KEY.equals(event.getKey()))
		{
			SwingUtilities.invokeLater(this::drawIfOpen);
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
		if (bot.wantsThePanelShown())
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
		panel = new SlayClanPanel(icon, PanelActions.builder()
			.opened(this::opened)
			.closed(this::closed)
			.openLink(LinkBrowser::browse)
			.askToRankUp(this::askToRankUp)
			.hidesDoneTasks(bot::hidesDoneTasks)
			.rememberHidesDoneTasks(game::rememberHidesDoneTasks)
			.openStaffRows(openStaffRows)
			.build());
		sidebarIcon = sidebarIcon(icon);
		sidebarIconDotted = false;
		navigationButton = sidebarButton(sidebarIcon);
		clientToolbar.addNavigation(navigationButton);
		panel.showUnansweredTrades(unansweredTrades, answerTrade);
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
		sidebarIconDotted = false;
		panel = null;
		shownView = null;
		open = false;
		forgetAnswers();
		icons.clear();
	}

	private NavigationButton sidebarButton(BufferedImage icon)
	{
		return NavigationButton.builder()
			.tooltip("Slay Clan")
			.icon(icon)
			.priority(SIDEBAR_PRIORITY)
			.panel(panel)
			.build();
	}

	private void followTheStaffDot()
	{
		boolean waits = StaffView.waits(shownView == null ? null : shownView.getStaff(), unansweredTrades);
		if (mayChangeTheSidebarIconTo(waits))
		{
			NavigationButton shown = navigationButton;
			sidebarIconDotted = waits;
			navigationButton = sidebarButton(waits ? PanelIcons.withWaitingDot(sidebarIcon) : sidebarIcon);
			clientToolbar.removeNavigation(shown);
			clientToolbar.addNavigation(navigationButton);
		}
	}

	// A sidebar button cannot change its icon, so it is replaced, and replacing the button of an open panel would close the panel.
	// While the panel is open the dot shows on its Staff tab, and the icon follows when the panel closes
	private boolean mayChangeTheSidebarIconTo(boolean dotted)
	{
		return navigationButton != null && !open && dotted != sidebarIconDotted;
	}

	private static BufferedImage sidebarIcon(BufferedImage icon)
	{
		int width = PanelIcons.widthAtHeight(icon, SIDEBAR_ICON_SIZE);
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
		followTheStaffDot();
	}

	private void askToRankUp(RankUp rankUp)
	{
		if (!mayAskToRankUpNow())
		{
			return;
		}
		rankUpOnItsWay = true;
		String rank = rankOf(numbers);
		game.withAccountHash(account -> SwingUtilities.invokeLater(() -> sendRankUp(rankUp, account, rank)));
	}

	private void sendRankUp(RankUp rankUp, long account, String rank)
	{
		if (isKnownAccount(account))
		{
			rankUpRequests.sending(account);
			draw();
		}
		bot.askToRankUp().thenAccept(answer -> SwingUtilities.invokeLater(() -> rankUpAnswered(answer, rankUp, account, rank)));
	}

	private static boolean isKnownAccount(long account)
	{
		return account != NO_ACCOUNT;
	}

	// One request at a time, so a double click sends it once
	private boolean mayAskToRankUpNow()
	{
		return !rankUpOnItsWay && setup().mayAskTheBot();
	}

	private void rankUpAnswered(RankUpAnswer answer, RankUp rankUp, long account, String rankWhenSent)
	{
		rankUpOnItsWay = false;
		if (isKnownAccount(account))
		{
			keepRankUpRequestOf(account, answer, rankWhenSent);
		}
		log.debug("Rank-up request answered by the clan bot, older bot: {}", answer.isFromABotWithoutRankUpRequests());
		RankUpRequest.handle(answer, rankUp, new RankUpRequest.Replies(LinkBrowser::browse, game::sayInChat, game::warnInChat));
		draw();
		if (answer.isTimedOut())
		{
			askFreshAfterASlowAnswer();
		}
	}

	private void keepRankUpRequestOf(long account, RankUpAnswer answer, String rankWhenSent)
	{
		if (answer.isTimedOut())
		{
			accountAwaitingTheBotsWord = account;
		}
		else if (staffHasTheRequest(answer))
		{
			rankUpRequests.sent(account, rankWhenSent);
		}
		else
		{
			rankUpRequests.failed(account);
		}
	}

	// The sending state stays until the answer asked for after this one, so the box never shows the button as if nothing happened
	private void askFreshAfterASlowAnswer()
	{
		if (canAskNow())
		{
			askFresh();
		}
		else
		{
			freshAnswerWanted = true;
		}
	}

	private static boolean staffHasTheRequest(RankUpAnswer answer)
	{
		return answer.isSent() || answer.isRequestAlreadyWaiting();
	}

	private static String rankOf(MemberPanel member)
	{
		return member == null ? null : member.getRank();
	}

	/** The gp of clan cash the bot's last answer says the member holds, 0 for a member who is not staff. Read from any thread. */
	public long clanCashHeld()
	{
		return clanCashHeld;
	}

	/** Whether the name is the member's main or an alt, by the bot's last answer. Read from any thread. */
	public boolean isOwnAccount(String name)
	{
		return AccountList.isOwnAccount(numbers, name);
	}

	private void rememberClanCashHeld()
	{
		Double held = hasAStaffBlock(numbers) ? numbers.getStaff().getClanCashHeld() : null;
		clanCashHeld = held == null ? 0 : held.longValue();
	}

	private static boolean hasAStaffBlock(MemberPanel member)
	{
		return member != null && member.getStaff() != null;
	}

	/** Called on the Swing thread whenever a trade starts or stops waiting for a buy-in answer. */
	public void unansweredTradesChanged(WaitingTrades trades, Consumer<UnansweredTrade> answer)
	{
		unansweredTrades = trades;
		answerTrade = answer;
		if (panel != null)
		{
			panel.showUnansweredTrades(trades, answer);
			followTheStaffDot();
		}
	}

	/** Called on an HTTP thread when the bot recorded one of the member's posts, which then waits in the sheet. */
	public void postRecorded()
	{
		SwingUtilities.invokeLater(() -> freshAnswerWanted = true);
	}

	/** Called on the client thread whenever the plugin itself left a drop or post unsent, or forgot those it had. */
	public void notSentChanged()
	{
		if (notSentRedrawQueued.compareAndSet(false, true))
		{
			SwingUtilities.invokeLater(this::redrawForNotSent);
		}
	}

	// A closed panel draws the list anyway when it opens
	private void redrawForNotSent()
	{
		notSentRedrawQueued.set(false);
		drawIfOpen();
	}

	private void drawIfOpen()
	{
		if (open)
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
		showUpdateStatus();
		if (freshAnswerDue())
		{
			askFresh();
		}
		else if (dueWhileOpen())
		{
			ask();
		}
		else if (shownPostsMayBeOutdated())
		{
			draw();
		}
	}

	// The retry time and the kept posts are only read when the panel is drawn
	private boolean shownPostsMayBeOutdated()
	{
		return open && numbersDrawn && keptPostsMayHaveChanged();
	}

	private boolean keptPostsMayHaveChanged()
	{
		return aMinuteHasPassedSinceTheDrawing() || aRetryRoundHasFinishedSinceTheDrawing();
	}

	private boolean aRetryRoundHasFinishedSinceTheDrawing()
	{
		return retryRounds.finished() != retryRoundsFinishedWhenDrawn;
	}

	private boolean aMinuteHasPassedSinceTheDrawing()
	{
		return clockMillis.getAsLong() - drawnAtMillis >= POSTS_REDRAW_MILLIS;
	}

	private boolean dueWhileOpen()
	{
		return open && !asking && gate.due() && setup().mayAskTheBot();
	}

	// Waits out a minute after the last answer, so a post recorded right after an answer is still fetched on the next read
	private boolean freshAnswerDue()
	{
		return open && freshAnswerWanted && canAskNow() && gate.answerWaitPassed();
	}

	private void askIfDueOrDraw()
	{
		if (freshAnswerDue())
		{
			askFresh();
		}
		else if (shouldAskOnShow())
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
		return open && gate.due();
	}

	private void startOverWithTheNewSettings()
	{
		forgetAnswers();
		askIfDueOrDraw();
		askQuietly();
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
		rememberClanCashHeld();
		lastDrawing = PanelNotice.Drawing.WHOLE;
		gate.reset();
	}

	private void ask()
	{
		ask(bot::ask);
	}

	private void askFresh()
	{
		// Kept while a request is on its way, since that answer may have been read before the post was recorded
		if (canAskNow())
		{
			freshAnswerWanted = false;
		}
		ask(bot::askFresh);
	}

	private void ask(Supplier<CompletableFuture<PanelFetch>> question)
	{
		if (canAskNow())
		{
			int asked = generation;
			long askedAtMillis = clockMillis.getAsLong();
			Long settlesRankUpOf = accountAwaitingTheBotsWord;
			CompletableFuture<PanelFetch> answer = question.get();
			asking = true;
			onItsWay = answer;
			gate.asked();
			answer.thenAccept(fetch -> SwingUtilities.invokeLater(() -> answered(fetch, asked, askedAtMillis, settlesRankUpOf)));
		}
		showWhatIsKnownWhileWaiting();
	}

	// The answer draws the numbers anew, so numbers already on the panel are left alone until then
	private void showWhatIsKnownWhileWaiting()
	{
		if (shownView == null)
		{
			draw();
		}
		else
		{
			showNotice();
		}
	}

	private boolean canAskNow()
	{
		return panel != null && !asking && setup().mayAskTheBot();
	}

	private void answered(PanelFetch fetch, int asked, long askedAtMillis, Long settlesRankUpOf)
	{
		if (asked != generation)
		{
			return;
		}
		asking = false;
		onItsWay = null;
		gate.answered();
		settleRankUpRequestOf(settlesRankUpOf);
		latest = fetch;
		if (fetch.getOutcome() == PanelFetch.Outcome.LOADED)
		{
			numbers = fetch.getPanel();
			numbersAskedAtMillis = askedAtMillis;
		}
		else if (fetch.getOutcome() != PanelFetch.Outcome.UNAVAILABLE)
		{
			numbers = null;
		}
		rememberClanCashHeld();
		log.debug("Side panel answer from the clan bot: {}", fetch.getOutcome());
		draw();
	}

	private void settleRankUpRequestOf(Long account)
	{
		if (account == null)
		{
			return;
		}
		rankUpRequests.failed(account);
		if (account.equals(accountAwaitingTheBotsWord))
		{
			accountAwaitingTheBotsWord = null;
		}
	}

	private PanelSetup setup()
	{
		return bot.setup(loggedIn);
	}

	private void draw()
	{
		if (panel == null)
		{
			return;
		}
		showNotice();
		if (!numbersDrawn)
		{
			return;
		}
		int request = ++drawing;
		drawnAtMillis = clockMillis.getAsLong();
		retryRoundsFinishedWhenDrawn = retryRounds.finished();
		MemberPanel shown = numbers;
		boolean botReached = latestAnswerWasLoaded();
		BotRankUpRequest botSays = BotRankUpRequest.in(shown, numbersAskedAtMillis);
		game.onClientThread(() -> readTheGameThenBuild(shown, botReached, botSays, request));
	}

	private void showNotice()
	{
		showUpdateStatus();
		PanelNotice notice = PanelNotice.of(setup(), latest, numbers != null).after(lastDrawing);
		panel.showNotice(notice.getText());
		numbersDrawn = notice.isNumbersShown();
		if (!numbersDrawn)
		{
			drawing++;
			shownView = null;
			panel.hideNumbers();
			followTheStaffDot();
		}
	}

	private boolean latestAnswerWasLoaded()
	{
		return latest != null && latest.getOutcome() == PanelFetch.Outcome.LOADED;
	}

	private void readTheGameThenBuild(MemberPanel shown, boolean botReached, BotRankUpRequest botSays, int request)
	{
		try
		{
			RemoteConfig clanConfig = bot.clanConfig();
			GameRead read = game.read(clanConfig);
			redrawOnceThePlayerIsNamed |= !read.isOfANamedPlayer();
			PanelSources.PanelSourcesBuilder sources = PanelSources.builder()
				.member(shown)
				.botReached(botReached)
				.clanConfig(clanConfig)
				.loggedInName(read.getPlayerName())
				.showClanRanking(bot.showsClanRanking())
				.rankUpProgress(rankUpRequests.progressOf(read.getAccountHash(), rankOf(shown), botSays));
			bot.offTheGameAndSwingThreads(() -> buildTheView(sources, read, request));
		}
		catch (RuntimeException failure)
		{
			giveUpDrawing(request, failure);
		}
	}

	private void buildTheView(PanelSources.PanelSourcesBuilder sources, GameRead read, int request)
	{
		try
		{
			sources.game(progressWithStoredBests(read)).secondsUntilRetry(untilTheNextRetry()).notSent(notSent.get()).now(Instant.now());
			addKeptPosts(sources, read);
			PanelView view = PanelView.of(sources.build());
			SwingUtilities.invokeLater(() -> show(view, request));
		}
		catch (RuntimeException failure)
		{
			giveUpDrawing(request, failure);
		}
	}

	private void addKeptPosts(PanelSources.PanelSourcesBuilder sources, GameRead read)
	{
		try
		{
			sources.keptPosts(bot.keptPosts(read));
		}
		catch (RuntimeException failure)
		{
			log.debug("The side panel could not read the kept posts", failure);
			sources.keptPostsRead(false);
		}
	}

	private GameProgress progressWithStoredBests(GameRead read)
	{
		if (!read.carriesMainGameProgress())
		{
			return read.getProgress();
		}
		return read.getProgress().withBests(game.storedBests());
	}

	private void giveUpDrawing(int request, RuntimeException failure)
	{
		log.debug("The side panel could not draw the bot's answer", failure);
		SwingUtilities.invokeLater(() -> drawn(PanelNotice.Drawing.FAILED, request));
	}

	// What was on the panel stays, and nothing is drawn from here, so a drawing that keeps failing cannot loop
	private void drawn(PanelNotice.Drawing outcome, int request)
	{
		if (isOutdated(request))
		{
			return;
		}
		lastDrawing = outcome;
		showNotice();
	}

	private void show(PanelView view, int request)
	{
		if (isOutdated(request))
		{
			return;
		}
		drawn(view.isComplete() ? PanelNotice.Drawing.WHOLE : PanelNotice.Drawing.PARTLY, request);
		if (!numbersDrawn)
		{
			return;
		}
		if (!view.equals(shownView))
		{
			shownView = view;
			panel.showNumbers(view, icons);
			followTheStaffDot();
		}
		icons.fetch(view.iconTitles(), this::redrawWithNewIcon);
	}

	// Whatever view is on the panel by then gets the picture, since an equal later view is never drawn again
	private void redrawWithNewIcon()
	{
		if (shownView != null)
		{
			panel.showNumbers(shownView, icons);
		}
	}

	private void showUpdateStatus()
	{
		panel.showUpdateStatus(updateStatus());
	}

	private String updateStatus()
	{
		if (!setup().mayAskTheBot())
		{
			return "Not updating";
		}
		int seconds = gate.secondsUntilNextAsk();
		return asking || seconds == 0 ? "Updating..." : "Updates in " + seconds + "s";
	}

	private OptionalLong untilTheNextRetry()
	{
		long seconds = retryRounds.secondsUntilNext();
		return seconds > 0 ? OptionalLong.of(seconds) : OptionalLong.empty();
	}

	private boolean isOutdated(int request)
	{
		return panel == null || request != drawing;
	}
}
