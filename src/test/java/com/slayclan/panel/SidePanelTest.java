package com.slayclan.panel;

import com.slayclan.SlayClanConfig;
import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import com.slayclan.config.RemoteConfigService;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PendingPostStore;
import com.slayclan.discord.PostPayload;
import com.slayclan.notsent.NotSentPosts;
import com.slayclan.notsent.NotSentReason;
import com.slayclan.progress.TaskProgressStore;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.WorldType;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import org.junit.After;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.Silent.class)
public class SidePanelTest
{
	private static final String BOT = "https://bot.example/api/v1/posts";
	private static final String POINTS = "9,807";
	private static final String ON_AN_ALT = "Amu Alt";
	private static final String LOADING = "Loading your clan numbers...";
	private static final String STAFF_WITH_NOTHING_WAITING = "{'clanCashHeld':0,'lists':[{'title':'Buy-ins: Bingo','state':'taking-buy-ins'}]}";
	private static final String ASK = "Ask staff for a rank up";
	private static final String SENDING = "Sending...";
	private static final String REQUEST_SENT = "Rank-up request sent";
	private static final String SENT_TO_STAFF = "Your rank-up request to Legend was sent to staff.";

	@Mock
	private Client client;
	@Mock
	private ClientThread clientThread;
	@Mock
	private ClientToolbar clientToolbar;
	@Mock
	private EventBus eventBus;
	@Mock
	private SlayClanConfig config;
	@Mock
	private ConfigManager configManager;
	@Mock
	private RemoteConfigService remoteConfigService;
	@Mock
	private PanelClient panelClient;
	@Mock
	private RankUpClient rankUpClient;
	@Mock
	private PendingPostStore pendingPostStore;
	@Mock
	private TaskProgressStore progressStore;
	@Mock
	private ScheduledExecutorService executor;
	@Mock
	private SpriteManager spriteManager;
	@Mock
	private Player player;
	@Mock
	private ScheduledFuture<Object> quietAsks;

	private final AtomicLong clock = new AtomicLong(1_000_000);
	private final AtomicLong untilRetry = new AtomicLong(120);
	private final NotSentPosts notSent = new NotSentPosts();
	private final AtomicLong retryRoundsFinished = new AtomicLong();
	private final MemberPanel readyToRankUp = PanelJson.withRankUp("", null, true);
	private final MemberPanel readyWithTheRequestClosed = PanelJson.readyWithRankUpRequest("\"rankUpRequest\":\"closed\"");
	private SidePanel sidePanel;

	@Before
	public void setUp()
	{
		when(config.showSidePanel()).thenReturn(true);
		when(config.enabled()).thenReturn(true);
		when(config.botUrl()).thenReturn(BOT);
		when(config.clanToken()).thenReturn("sc_token");
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getName()).thenReturn("Amu2e");
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of());
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.member())));
		when(panelClient.fetchFresh(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.member())));
		doAnswer(call -> runNow(call.getArgument(0))).when(clientThread).invoke(any(Runnable.class));
		doAnswer(call -> runNow(call.getArgument(0))).when(executor).execute(any());
		doReturn(quietAsks).when(executor).scheduleAtFixedRate(any(Runnable.class), anyLong(), anyLong(), any(TimeUnit.class));
		GameSide game = new GameSide(client, clientThread, spriteManager, configManager, progressStore);
		BotSide bot = new BotSide(config, new BotClients(panelClient, rankUpClient), remoteConfigService, pendingPostStore, executor);
		sidePanel = new SidePanel(game, bot, clientToolbar, eventBus, clock::get);
	}

	@After
	public void tearDown() throws Exception
	{
		sidePanel.shutDown();
		settle();
	}

	@Test
	public void askingStaffForARankUpSendsTheRequestWithTheMembersTokenAndShowsTheBotsAnswerInTheChatInTheUsualColour() throws Exception
	{
		NavigationButton button = openWithTheRankUpBotAnswering(readyToRankUp, RankUpAnswer.sent(SENT_TO_STAFF));

		press(button, ASK);

		ArgumentCaptor<BotTarget> target = ArgumentCaptor.forClass(BotTarget.class);
		verify(rankUpClient).request(target.capture());
		assertEquals("sc_token", target.getValue().getToken());
		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""), eq("Slay Clan: " + SENT_TO_STAFF), isNull());
	}

	@Test
	public void whileTheRankUpRequestIsOnItsWayTheBoxShowsASendingButtonThatCannotBePressed() throws Exception
	{
		NavigationButton button = openWithTheRankUpBotAnswering(readyToRankUp, new CompletableFuture<>());

		press(button, ASK);

		assertFalse(visibleButtonTexts(button).contains(ASK));
		assertTrue(visibleButtonTexts(button).contains(SENDING));
		assertFalse(buttonSaying(button, SENDING).isEnabled());
	}

	@Test
	public void afterTheBotTookTheRankUpRequestTheBoxSaysItIsWaitingForStaffAlsoAfterARefresh() throws Exception
	{
		NavigationButton button = askedForARankUp(readyToRankUp, RankUpAnswer.sent(SENT_TO_STAFF));

		tickAfter(60_000);

		assertShowsTheRequestWaiting(button);
	}

	@Test
	public void whenTheBotSaysARequestIsAlreadyWaitingTheBoxShowsTheWaitingState() throws Exception
	{
		NavigationButton button = askedForARankUp(readyToRankUp, RankUpAnswer.refused("Your rank-up request is still waiting for staff in #request-to-rankup."));

		assertShowsTheRequestWaiting(button);
	}

	@Test
	public void whenTheBotRefusesTheRankUpRequestTheAskButtonComesBack() throws Exception
	{
		NavigationButton button = askedForARankUp(readyToRankUp, RankUpAnswer.refused("You have 1400 points and Legend needs 1500, so 100 to go."));

		assertOffersTheAskButton(button);
	}

	@Test
	public void whenTheBotIsTooSlowToAnswerTheChatSaysSoAndThePanelIsRefreshedAtOnce() throws Exception
	{
		askedForARankUp(readyWithTheRequestClosed, RankUpAnswer.TIMED_OUT);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			eq("<col=ff0000>Slay Clan: The clan bot is slow to answer, the panel shows if your rank-up request went through.</col>"), isNull());
		verify(panelClient, times(1)).fetchFresh(any());
	}

	@Test
	public void afterTheBotWasTooSlowTheBoxShowsWaitingWhenTheRefreshSaysTheRequestIsOpen() throws Exception
	{
		refreshAnswers(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.readyWithRankUpRequest("\"rankUpRequest\":\"open\""))));

		NavigationButton button = askedForARankUp(readyWithTheRequestClosed, RankUpAnswer.TIMED_OUT);

		assertShowsTheRequestWaiting(button);
	}

	@Test
	public void whileTheRefreshAfterASlowAnswerIsOnItsWayTheBoxKeepsShowingSending() throws Exception
	{
		refreshAnswers(new CompletableFuture<>());

		NavigationButton button = askedForARankUp(readyWithTheRequestClosed, RankUpAnswer.TIMED_OUT);

		assertTrue(visibleButtonTexts(button).contains(SENDING));
		assertFalse(visibleButtonTexts(button).contains(ASK));
	}

	@Test
	public void afterTheBotWasTooSlowAnOlderBotThatSaysNothingAboutOpenRequestsBringsTheAskButtonBack() throws Exception
	{
		refreshAnswers(CompletableFuture.completedFuture(PanelFetch.loaded(readyToRankUp)));

		NavigationButton button = askedForARankUp(readyToRankUp, RankUpAnswer.TIMED_OUT);

		assertOffersTheAskButton(button);
	}

	@Test
	public void whenTheBotCannotBeReachedTheChatSaysSoAndThePanelIsNotRefreshed() throws Exception
	{
		NavigationButton button = askedForARankUp(readyWithTheRequestClosed, RankUpAnswer.UNREACHABLE);

		verify(client).addChatMessage(eq(ChatMessageType.GAMEMESSAGE), eq(""),
			eq("<col=ff0000>Slay Clan: The clan bot could not be reached, try again later.</col>"), isNull());
		verify(panelClient, never()).fetchFresh(any());
		assertTrue(visibleButtonTexts(button).contains(ASK));
	}

	@Test
	public void pressingAskStaffTwiceBeforeTheBoxRedrawsSendsOnlyOneRequest() throws Exception
	{
		NavigationButton button = openWithTheRankUpBotAnswering(readyToRankUp, new CompletableFuture<>());

		SwingUtilities.invokeAndWait(() ->
		{
			JButton ask = buttons(button.getPanel()).stream().filter(candidate -> ASK.equals(candidate.getText())).findFirst().orElseThrow();
			ask.doClick(0);
			ask.doClick(0);
		});
		settle();

		verify(rankUpClient, times(1)).request(any());
	}

	@Test
	public void aRankUpRequestAnsweredAfterSwitchingAccountMarksTheAccountThatAskedAsWaitingAndNotTheOtherOne() throws Exception
	{
		CompletableFuture<RankUpAnswer> answer = new CompletableFuture<>();
		when(client.getAccountHash()).thenReturn(7L);
		NavigationButton button = openWithTheRankUpBotAnswering(readyToRankUp, answer);
		press(button, ASK);

		when(client.getAccountHash()).thenReturn(8L);
		answer.complete(RankUpAnswer.sent(SENT_TO_STAFF));
		settle();
		tickAfter(60_000);
		assertFalse(texts(button).contains("Waiting for staff. Your rank changes when they approve it."));
		assertTrue(visibleButtonTexts(button).contains(ASK));

		when(client.getAccountHash()).thenReturn(7L);
		tickAfter(60_000);
		assertTrue(texts(button).contains(REQUEST_SENT));
	}

	@Test
	public void aRankUpRequestStaffNeverAnsweredBringsTheAskButtonBackAfterHalfAnHour() throws Exception
	{
		NavigationButton button = askedForARankUp(readyToRankUp, RankUpAnswer.sent(SENT_TO_STAFF));

		tickAfter(29 * 60_000);
		assertTrue(texts(button).contains(REQUEST_SENT));

		tickAfter(60_000);
		assertTrue(visibleButtonTexts(button).contains(ASK));
	}

	@Test
	public void aRankUpRequestTheBotSaysIsOpenShowsWaitingOnAClientThatNeverSentIt() throws Exception
	{
		answerThePanelWith(PanelJson.readyWithRankUpRequest("\"rankUpRequest\":\"open\""));
		NavigationButton button = started();

		open(button);

		assertShowsTheRequestWaiting(button);
	}

	@Test
	public void whenStaffRejectTheRequestTheNextPanelAnswerShowsWhatStaffSaidAndTheAskButtonAtOnce() throws Exception
	{
		NavigationButton button = askedForARankUp(readyWithTheRequestClosed, RankUpAnswer.sent(SENT_TO_STAFF));
		assertTrue(texts(button).contains(REQUEST_SENT));

		answerThePanelWith(PanelJson.readyWithRankUpRequest("\"rankUpRequest\":\"closed\",\"rankUpRejectReason\":\"Not enough clan events yet\""));
		tickAfter(60_000);

		assertTrue(texts(button).contains("Rank-up request rejected"));
		assertTrue(texts(button).contains("Staff said: Not enough clan events yet"));
		assertTrue(visibleButtonTexts(button).contains(ASK));
	}

	@Test
	public void aClosedPanelAnswerAskedForBeforeTheRankUpRequestWasSentKeepsTheBoxWaiting() throws Exception
	{
		NavigationButton button = openWithTheRankUpBotAnswering(readyWithTheRequestClosed, RankUpAnswer.sent(SENT_TO_STAFF));
		CompletableFuture<PanelFetch> askedBeforeTheSend = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(askedBeforeTheSend);
		tickAfter(60_000);

		clock.addAndGet(1_000);
		press(button, ASK);
		askedBeforeTheSend.complete(PanelFetch.loaded(readyWithTheRequestClosed));
		settle();

		verify(panelClient, times(2)).fetch(any());
		assertShowsTheRequestWaiting(button);
	}

	@Test
	public void askingStaffForARankUpAfterEnablePostingWasTurnedOffSendsNothingWithTheToken() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withRankUp("", null, true))));
		NavigationButton button = started();
		open(button);
		when(config.enabled()).thenReturn(false);

		press(button, "Ask staff for a rank up");

		verify(rankUpClient, never()).request(any());
	}

	@Test
	public void theStoredPersonalBestsAreReadOffTheGameThreadWhenThePanelIsDrawn() throws Exception
	{
		AtomicBoolean onTheGameThread = new AtomicBoolean();
		List<Boolean> readsOnTheGameThread = new ArrayList<>();
		List<Runnable> backgroundWork = new ArrayList<>();
		doAnswer(call ->
		{
			onTheGameThread.set(true);
			((Runnable) call.getArgument(0)).run();
			onTheGameThread.set(false);
			return null;
		}).when(clientThread).invoke(any(Runnable.class));
		doAnswer(call -> backgroundWork.add(call.getArgument(0))).when(executor).execute(any());
		when(configManager.getRSProfileKey()).thenAnswer(call ->
		{
			readsOnTheGameThread.add(onTheGameThread.get());
			return "rsprofile";
		});

		open(started());
		new ArrayList<>(backgroundWork).forEach(Runnable::run);
		settle();

		assertFalse(readsOnTheGameThread.isEmpty());
		assertFalse(readsOnTheGameThread.contains(true));
	}

	@Test
	public void onALeaguesWorldThePanelReadsNoStoredBestsOfTheSeasonalAccount() throws Exception
	{
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS, WorldType.SEASONAL));

		open(started());

		verify(configManager, never()).getRSProfileKey();
	}

	@Test
	public void openingThePanelAsksTheBotWithTheMembersTokenAndShowsTheNumbers() throws Exception
	{
		NavigationButton button = started();

		open(button);

		ArgumentCaptor<BotTarget> target = ArgumentCaptor.forClass(BotTarget.class);
		verify(panelClient).fetch(target.capture());
		assertEquals(BOT, target.getValue().getBotUrl());
		assertEquals("sc_token", target.getValue().getToken());
		assertTrue(texts(button).contains(POINTS));
	}

	@Test
	public void aMemberWhosePanelStaysClosedIsAskedOnlyOnceAtLogin() throws Exception
	{
		started();

		clock.addAndGet(10 * 60_000);
		tick();

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void nothingIsAskedWithoutAClanToken() throws Exception
	{
		when(config.clanToken()).thenReturn("");

		open(started());

		verify(panelClient, never()).fetch(any());
	}

	@Test
	public void aTokenWithCharactersNoTokenHasIsNeverSentAndThePanelSaysSo() throws Exception
	{
		when(config.clanToken()).thenReturn("sc_töken");
		NavigationButton button = started();

		open(button);

		verify(panelClient, never()).fetch(any());
		assertTrue(texts(button).contains(PanelSetup.UNUSABLE_TOKEN.getMessage()));
	}

	@Test
	public void nothingIsAskedWhilePostingIsSwitchedOff() throws Exception
	{
		when(config.enabled()).thenReturn(false);

		open(started());

		verify(panelClient, never()).fetch(any());
	}

	@Test
	public void nothingIsAskedWhileLoggedOutAndTheBotIsAskedOnceThePlayerLogsIn() throws Exception
	{
		when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		open(started());
		verify(panelClient, never()).fetch(any());

		sidePanel.onGameStateChanged(gameState(GameState.LOGGED_IN));
		settle();

		verify(panelClient).fetch(any());
	}

	@Test
	public void reopeningThePanelRightAwayDoesNotAskTheBotAgain() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);

		open(button);

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void pastingANewTokenWhileThePanelIsOpenAsksTheBotAgain() throws Exception
	{
		open(started());

		sidePanel.onConfigChanged(changed(SlayClanConfig.CLAN_TOKEN_KEY));
		settle();

		verify(panelClient, times(2)).fetch(any());
	}

	@Test
	public void anAnswerForTheOldTokenIsDroppedAfterANewTokenIsPasted() throws Exception
	{
		CompletableFuture<PanelFetch> forOldToken = new CompletableFuture<>();
		CompletableFuture<PanelFetch> forNewToken = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(forOldToken, forNewToken);
		NavigationButton button = started();
		open(button);
		sidePanel.onConfigChanged(changed(SlayClanConfig.CLAN_TOKEN_KEY));
		settle();

		forOldToken.complete(PanelFetch.loaded(PanelJson.member()));
		settle();

		assertFalse(texts(button).contains(POINTS));
		assertTrue(texts(button).contains(LOADING));

		forNewToken.complete(PanelFetch.loaded(PanelJson.panel(PanelJson.MEMBER.replace("\"total\":9807", "\"total\":4321"))));
		settle();

		assertTrue(texts(button).contains("4,321"));
	}

	@Test
	public void switchingToAnotherProfileDropsTheNumbersAndAsksWithThatProfilesToken() throws Exception
	{
		CompletableFuture<PanelFetch> forOtherProfile = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.member())), forOtherProfile);
		NavigationButton button = started();
		open(button);

		sidePanel.onProfileChanged(new ProfileChanged());
		settle();

		verify(panelClient, times(2)).fetch(any());
		assertFalse(texts(button).contains(POINTS));
	}

	@Test
	public void anAnswerThatArrivesAfterLoggingOutIsNotShown() throws Exception
	{
		CompletableFuture<PanelFetch> answer = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(answer);
		NavigationButton button = started();
		open(button);
		sidePanel.onGameStateChanged(gameState(GameState.LOGIN_SCREEN));
		settle();

		answer.complete(PanelFetch.loaded(PanelJson.member()));
		settle();

		assertFalse(texts(button).contains(POINTS));
		assertTrue(texts(button).contains(PanelSetup.LOGGED_OUT.getMessage()));
	}

	@Test
	public void aSettingThatDoesNotChangeWhoIsAskedLeavesTheBotAlone() throws Exception
	{
		open(started());

		sidePanel.onConfigChanged(changed(SlayClanConfig.HIDE_PLAYER_CHAT_KEY));
		settle();

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void hidingTheClanRankingTakesTheRowOffTheOpenPanelWithoutAskingTheBotAgain() throws Exception
	{
		when(config.showClanRanking()).thenReturn(true);
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withClanRanking("{\"place\":14,\"of\":182}"))));
		NavigationButton button = started();
		open(button);
		assertTrue(texts(button).contains("Clan ranking #14 of 182"));

		when(config.showClanRanking()).thenReturn(false);
		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_CLAN_RANKING_KEY));
		settle();

		assertFalse(texts(button).contains("Clan ranking #14 of 182"));
		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void reopeningThePanelRightAfterTheLastAnswerRedrawsFromItWithoutAskingTheBot() throws Exception
	{
		NavigationButton button = started();
		open(button);
		when(player.getName()).thenReturn("Amu Alt");

		reopen(button);

		verify(panelClient, times(1)).fetch(any());
		assertTrue(texts(button).contains(ON_AN_ALT));
	}

	@Test
	public void theHeaderCountsDownToTheNextUpdateOfTheOpenPanel() throws Exception
	{
		NavigationButton button = started();
		open(button);
		assertTrue(texts(button).contains("Updates in 60s"));

		clock.addAndGet(25_000);
		tick();

		assertTrue(texts(button).contains("Updates in 35s"));
		assertFalse(texts(button).contains("Updates in 60s"));
	}

	@Test
	public void theHeaderSaysItIsUpdatingWhileTheBotIsAnswering() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(new CompletableFuture<>());
		NavigationButton button = started();

		open(button);

		assertTrue(texts(button).contains("Updating..."));
	}

	@Test
	public void theHeaderCountsDownAgainOnceTheBotHasAnswered() throws Exception
	{
		CompletableFuture<PanelFetch> answer = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(answer);
		NavigationButton button = started();
		open(button);

		answer.complete(PanelFetch.loaded(PanelJson.member()));
		settle();

		assertFalse(texts(button).contains("Updating..."));
		assertTrue(texts(button).contains("Updates in 60s"));
	}

	@Test
	public void theHeaderSaysTheNumbersAreNotUpdatingWhenTheBotCannotBeAsked() throws Exception
	{
		when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		NavigationButton button = started();

		open(button);

		assertTrue(texts(button).contains("Not updating"));
		assertFalse(texts(button).stream().anyMatch(text -> text != null && text.startsWith("Updates in")));
	}

	@Test
	public void theHeaderHasNoRefreshButtonAndExplainsTheUpdatesInATooltip() throws Exception
	{
		NavigationButton button = started();
		open(button);

		assertTrue(buttons(button.getPanel()).stream().noneMatch(candidate -> "Refresh".equals(candidate.getText())));
		assertEquals(SlayClanPanel.UPDATE_TOOLTIP, ((JLabel) labelSaying(button, "Updates in 60s")).getToolTipText());
	}

	@Test
	public void theUpdateTooltipNamesTheSameWaitAsThePanelKeepsBetweenAsks()
	{
		long seconds = RefreshGate.OPEN_PANEL_INTERVAL_MILLIS / 1000;

		assertTrue(SlayClanPanel.UPDATE_TOOLTIP.contains("every " + seconds + " seconds"));
	}

	@Test
	public void anOpenPanelAsksTheBotAgainAfterAMinute() throws Exception
	{
		open(started());
		clock.addAndGet(59_000);
		tick();
		verify(panelClient, times(1)).fetch(any());

		clock.addAndGet(1_000);
		tick();

		verify(panelClient, times(2)).fetch(any());
	}

	@Test
	public void reopeningThePanelWithinAMinuteShowsTheLastAnswerWithoutAskingTheBot() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);
		clock.addAndGet(20_000);

		open(button);

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void aClosedPanelDoesNotAskTheBotHoweverLongItStaysClosed() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);
		clock.addAndGet(600_000);

		tick();

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void rightAfterLoginTheAccountLineFollowsOnceTheGameNamesThePlayer() throws Exception
	{
		when(client.getLocalPlayer()).thenReturn(null);
		NavigationButton button = started();
		open(button);
		assertTrue(texts(button).contains(POINTS));
		assertFalse(texts(button).contains(ON_AN_ALT));

		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getName()).thenReturn("Amu Alt");
		sidePanel.onGameTick(new GameTick());
		settle();

		assertTrue(texts(button).contains(ON_AN_ALT));
		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void theAccountIsStillReadWhileTheGameLoadsANewArea() throws Exception
	{
		NavigationButton button = started();
		open(button);
		when(client.getGameState()).thenReturn(GameState.LOADING);
		when(player.getName()).thenReturn("Amu Alt");

		reopen(button);

		assertTrue(texts(button).contains(ON_AN_ALT));
	}

	@Test
	public void switchingTheSidePanelOffAndOnAgainShowsTheNumbersWhenItIsOpened() throws Exception
	{
		open(started());
		when(config.showSidePanel()).thenReturn(false);
		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_SIDE_PANEL_KEY));
		settle();
		when(config.showSidePanel()).thenReturn(true);
		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_SIDE_PANEL_KEY));
		settle();
		NavigationButton readded = lastAdded();

		open(readded);

		verify(panelClient, times(2)).fetch(any());
		assertTrue(texts(readded).contains(POINTS));
	}

	@Test
	public void keptPostsThatCannotBeReadLeaveTheNumbersOnThePanelWithANoteThatSomethingIsMissing() throws Exception
	{
		when(pendingPostStore.load(anyLong(), any())).thenThrow(new IllegalStateException("broken"));
		NavigationButton button = started();

		open(button);

		assertTrue(texts(button).contains(POINTS));
		assertTrue(texts(button).contains("Part of the panel could not be shown. The rest is as the clan bot gave it."));
		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void aDropThePluginDidNotSendShowsAtOnceInTheOpenPanelWithoutAskingTheBot() throws Exception
	{
		NavigationButton button = started();
		open(button);

		notSent.add("Venator shard", NotSentReason.STACKABLE);
		notSentChanged();

		assertTrue(texts(button).contains("Venator shard"));
		assertTrue(texts(button).contains("stackable, never counts"));
	}

	@Test
	public void anAnswerThatCannotBeDrawnAtAllSaysSoInsteadOfBlamingTheConnection() throws Exception
	{
		when(remoteConfigService.current()).thenThrow(new IllegalStateException("broken"));
		NavigationButton button = started();

		open(button);

		assertTrue(texts(button).contains("The plugin could not show the clan bot's answer. It tries again by itself."));
		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void severalDropsNotSentInARowRedrawTheOpenPanelOnce() throws Exception
	{
		open(started());
		AtomicInteger gameReads = countGameReads();

		SwingUtilities.invokeAndWait(() ->
		{
			sidePanel.notSentChanged();
			sidePanel.notSentChanged();
			sidePanel.notSentChanged();
		});
		settle();

		assertEquals(1, gameReads.get());
	}

	@Test
	public void aDropNotSentWhileThePanelIsClosedDrawsNothing() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);
		AtomicInteger gameReads = countGameReads();

		notSentChanged();

		assertEquals(0, gameReads.get());
	}

	@Test
	public void hidingTheClanRankingWhileThePanelIsClosedDrawsNothing() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);
		AtomicInteger gameReads = countGameReads();

		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_CLAN_RANKING_KEY));
		settle();

		assertEquals(0, gameReads.get());
	}

	@Test
	public void aDrawingThatFailsKeepsTheNumbersThatWereAlreadyOnThePanel() throws Exception
	{
		NavigationButton button = started();
		open(button);
		when(remoteConfigService.current()).thenThrow(new IllegalStateException("broken"));

		reopen(button);

		assertTrue(texts(button).contains(POINTS));
		assertTrue(texts(button).contains("The plugin could not show the clan bot's answer. It tries again by itself."));
	}

	@Test
	public void standingsStillLoadingWhenTheBotStopsAnsweringAreSaidToBeNotFetched() throws Exception
	{
		String botwLoading = "[{\"running\":true,\"title\":\"BOTW - Nex\",\"kind\":\"botw\",\"type\":\"classic\","
			+ "\"endsAt\":\"2099-12-02T06:00:00.000Z\",\"resultsLoaded\":false}]";
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withEvents(botwLoading))));
		NavigationButton button = started();
		open(button);
		press(button, "Events");
		assertTrue(showsALabelSaying(button, "Standings are loading"));
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE)));

		clock.addAndGet(60_000);
		tick();

		assertTrue(showsALabelSaying(button, "Standings could not be fetched"));
		assertFalse(showsALabelSaying(button, "Standings are loading"));
	}

	@Test
	public void theSameNumbersFromTheBotAgainLeaveWhatIsDrawnInPlace() throws Exception
	{
		NavigationButton button = started();
		open(button);
		Component drawnFirst = labelSaying(button, POINTS);

		clock.addAndGet(60_000);
		tick();

		verify(panelClient, times(2)).fetch(any());
		assertSame(drawnFirst, labelSaying(button, POINTS));
	}

	@Test
	public void whileTheBotIsAskedAgainTheGameAndTheKeptPostsAreNotReadAgain() throws Exception
	{
		open(started());
		clearInvocations(pendingPostStore);
		when(panelClient.fetch(any())).thenReturn(new CompletableFuture<>());

		clock.addAndGet(60_000);
		tick();

		verify(panelClient, times(2)).fetch(any());
		verify(pendingPostStore, never()).load(anyLong(), any());
	}

	@Test
	public void aPostThePluginKeepsIsListedWithTheTimeUntilItIsSentAgain() throws Exception
	{
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(keptDrop()));
		NavigationButton button = started();

		open(button);

		assertTrue(texts(button).contains("retry 2 min"));
	}

	@Test
	public void theRetryTimeOfAKeptPostCountsDownWhileThePanelStaysOpen() throws Exception
	{
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(keptDrop()));
		NavigationButton button = started();
		open(button);

		clock.addAndGet(60_000);
		untilRetry.set(60);
		tick();

		assertTrue(texts(button).contains("retry 1 min"));
	}

	@Test
	public void aKeptPostThatWasSentInTheRetryRoundLeavesTheListAsSoonAsTheRoundIsOverWithoutWaitingForTheBot() throws Exception
	{
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(keptDrop()));
		untilRetry.set(5);
		NavigationButton button = started();
		open(button);
		assertTrue(texts(button).contains("retry 1 min"));

		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of());
		clock.addAndGet(6_000);
		untilRetry.set(599);
		retryRoundsFinished.incrementAndGet();
		tick();

		assertFalse(texts(button).stream().anyMatch(text -> text != null && text.startsWith("retry")));
		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void aPostTheBotTookWhileThePanelIsOpenBringsNumbersReadFromTheSheetJustNow() throws Exception
	{
		NavigationButton button = started();
		open(button);
		clock.addAndGet(RefreshGate.OPEN_PANEL_INTERVAL_MILLIS + 5_000);

		postRecorded();
		tick();

		verify(panelClient, times(1)).fetchFresh(any());
	}

	@Test
	public void aPostTheBotTookRightAfterAnAnswerIsFetchedOnceTheWaitSinceThatAnswerHasPassed() throws Exception
	{
		NavigationButton button = started();
		open(button);
		clock.addAndGet(5_000);

		postRecorded();
		tick();
		verify(panelClient, never()).fetchFresh(any());

		clock.addAndGet(RefreshGate.OPEN_PANEL_INTERVAL_MILLIS - 5_000);
		tick();
		tick();

		verify(panelClient, times(1)).fetchFresh(any());
	}

	@Test
	public void aPostTheBotTookWhileTheBotIsStillAnsweringIsFetchedOnceThatAnswerHasArrivedAndTheWaitHasPassed() throws Exception
	{
		CompletableFuture<PanelFetch> stillAnswering = new CompletableFuture<>();
		NavigationButton button = started();
		open(button);
		when(panelClient.fetch(any())).thenReturn(stillAnswering);
		clock.addAndGet(60_000);
		tick();

		postRecorded();
		stillAnswering.complete(PanelFetch.loaded(PanelJson.member()));
		settle();
		clock.addAndGet(RefreshGate.OPEN_PANEL_INTERVAL_MILLIS);
		tick();

		verify(panelClient, times(1)).fetchFresh(any());
	}

	@Test
	public void aPostTheBotTookWhileThePanelIsClosedIsFetchedWhenThePanelOpens() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);
		clock.addAndGet(RefreshGate.OPEN_PANEL_INTERVAL_MILLIS + 5_000);

		postRecorded();
		tick();
		verify(panelClient, never()).fetchFresh(any());

		open(button);

		verify(panelClient, times(1)).fetchFresh(any());
	}

	@Test
	public void withoutAPostTheBotTookTheOpenPanelWaitsTheFullMinuteBeforeAskingAgain() throws Exception
	{
		NavigationButton button = started();
		open(button);
		clock.addAndGet(20_000);

		tick();

		verify(panelClient, never()).fetchFresh(any());
		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void theKeptPostsAreNotReadAgainWhileTheRetryRoundIsStillSendingThem() throws Exception
	{
		when(pendingPostStore.load(anyLong(), any())).thenReturn(List.of(keptDrop()));
		untilRetry.set(5);
		NavigationButton button = started();
		open(button);
		clearInvocations(pendingPostStore);

		clock.addAndGet(6_000);
		untilRetry.set(599);
		tick();

		verify(pendingPostStore, never()).load(anyLong(), any());
	}

	@Test
	public void thePostsAreNotReadAgainOnEveryTick() throws Exception
	{
		NavigationButton button = started();
		open(button);
		clearInvocations(pendingPostStore);
		untilRetry.set(119);
		clock.addAndGet(1_000);

		tick();

		verify(pendingPostStore, never()).load(anyLong(), any());
	}

	@Test
	public void turningThePluginOffGivesUpOnAnAnswerThatIsStillOnItsWay() throws Exception
	{
		CompletableFuture<PanelFetch> answer = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(answer);
		open(started());

		sidePanel.shutDown();
		settle();

		assertTrue(answer.isCancelled());
	}

	@Test
	public void switchingTheSidePanelOffGivesUpOnAnAnswerThatIsStillOnItsWay() throws Exception
	{
		CompletableFuture<PanelFetch> answer = new CompletableFuture<>();
		when(panelClient.fetch(any())).thenReturn(answer);
		open(started());
		when(config.showSidePanel()).thenReturn(false);

		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_SIDE_PANEL_KEY));
		settle();

		assertTrue(answer.isCancelled());
	}

	@Test
	public void switchingTheSidePanelOffTakesItOutOfTheSidebar() throws Exception
	{
		NavigationButton button = started();
		when(config.showSidePanel()).thenReturn(false);

		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_SIDE_PANEL_KEY));
		settle();

		verify(clientToolbar).removeNavigation(button);
	}

	@Test
	public void turningThePluginOffTakesThePanelOutOfTheSidebar() throws Exception
	{
		NavigationButton button = started();

		sidePanel.shutDown();
		settle();

		verify(clientToolbar).removeNavigation(button);
		verify(eventBus, atLeastOnce()).unregister(sidePanel);
	}

	@Test
	public void withTheSidePanelSwitchedOffNoButtonIsAdded() throws Exception
	{
		when(config.showSidePanel()).thenReturn(false);

		sidePanel.startUp(retryRounds(), notSent::newestFirst);
		settle();

		verify(clientToolbar, never()).addNavigation(any());
	}

	@Test
	public void afterThePanelIsClosedItsSidebarIconCarriesAYellowDotWhileSomethingWaitsForStaff() throws Exception
	{
		NavigationButton plain = started();
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		clock.addAndGet(60_000);
		open(plain);

		close(plain);
		settle();

		assertFalse(carriesTheYellowDot(plain));
		assertTrue(carriesTheYellowDot(lastAdded()));
		assertSame(plain.getPanel(), lastAdded().getPanel());
		verify(clientToolbar).removeNavigation(plain);
	}

	@Test
	public void theSidebarButtonIsLeftInPlaceWhileThePanelIsOpenSoThePanelDoesNotClose() throws Exception
	{
		NavigationButton button = started();
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		clock.addAndGet(60_000);
		clearInvocations(clientToolbar);

		open(button);

		verify(panelClient, times(2)).fetch(any());
		verify(clientToolbar, never()).addNavigation(any());
		verify(clientToolbar, never()).removeNavigation(any());
	}

	@Test
	public void theDotLeavesTheSidebarIconOnceNothingWaitsForStaffAnyMore() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		NavigationButton button = started();
		open(button);
		close(button);
		settle();
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(STAFF_WITH_NOTHING_WAITING))));
		clock.addAndGet(60_000);

		reopen(lastAdded());
		close(lastAdded());
		settle();

		assertFalse(carriesTheYellowDot(lastAdded()));
		verify(clientToolbar, times(3)).addNavigation(any());
	}

	@Test
	public void aStaffMembersOwnUnansweredTradeLightsTheSidebarIconAtOnceWhileThePanelIsClosedAndAnsweringItPutsTheDotOut() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(STAFF_WITH_NOTHING_WAITING))));
		NavigationButton button = started();
		open(button);
		close(button);
		settle();
		assertFalse(carriesTheYellowDot(lastAdded()));

		tradesWaiting(new WaitingTrades(List.of(tradeFromMuse()), null));
		assertTrue(carriesTheYellowDot(lastAdded()));

		tradesWaiting(WaitingTrades.NONE);
		assertFalse(carriesTheYellowDot(lastAdded()));
	}

	@Test
	public void aMemberWhoIsNotStaffNeverGetsADotOnTheSidebarIconEvenWithATradeToAnswer() throws Exception
	{
		NavigationButton button = started();
		open(button);
		close(button);

		tradesWaiting(new WaitingTrades(List.of(tradeFromMuse()), null));

		assertFalse(carriesTheYellowDot(lastAdded()));
		verify(clientToolbar, times(1)).addNavigation(any());
	}

	@Test
	public void theDotLeavesTheSidebarIconWhenTheStaffMemberLogsOut() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		NavigationButton button = started();
		open(button);
		close(button);
		settle();

		sidePanel.onGameStateChanged(gameState(GameState.LOGIN_SCREEN));
		settle();

		assertFalse(carriesTheYellowDot(lastAdded()));
	}

	@Test
	public void theStaffTabShowsOnTheOpenPanelWithItsDotWhenTheBotSendsAStaffBlock() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		NavigationButton button = started();

		open(button);

		assertTrue(visibleButtonTexts(button).contains("Staff"));
		assertTrue(((PanelParts.DotButton) buttonSaying(button, "Staff")).isDotLit());
	}

	@Test
	public void aListFoldedOutOnTheStaffTabIsStillOpenAfterTheSidePanelWasSwitchedOffAndOnAgain() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		NavigationButton button = started();
		open(button);
		press(button, "Staff");
		press(button, "Bingo November");
		when(config.showSidePanel()).thenReturn(false);
		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_SIDE_PANEL_KEY));
		settle();
		when(config.showSidePanel()).thenReturn(true);
		sidePanel.onConfigChanged(changed(SlayClanConfig.SHOW_SIDE_PANEL_KEY));
		settle();

		open(lastAdded());
		press(lastAdded(), "Staff");

		assertTrue(texts(lastAdded()).contains("Team Orange, Muse"));
	}

	@Test
	public void thePluginAsksAboutClanCashOnlyOnceTheBotsAnswerSaysTheMemberHoldsSome() throws Exception
	{
		NavigationButton button = started();
		assertEquals(0, sidePanel.clanCashHeld());
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		clock.addAndGet(60_000);

		open(button);

		assertEquals(240_000_000, sidePanel.clanCashHeld());
	}

	@Test
	public void theClanCashOfAnotherProfileIsForgottenWhenTheProfileChanges() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		NavigationButton button = started();
		open(button);
		close(button);
		when(panelClient.fetch(any())).thenReturn(new CompletableFuture<>());

		sidePanel.onProfileChanged(new ProfileChanged());
		settle();

		assertEquals(0, sidePanel.clanCashHeld());
	}

	@Test
	public void aStaffMemberWhoKeepsThePanelClosedIsAskedQuietlyAtLoginSoTheClanCashQuestionAndTheSidebarDotWork() throws Exception
	{
		when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		started();

		sidePanel.onGameStateChanged(gameState(GameState.LOGGED_IN));
		settle();

		assertEquals(240_000_000, sidePanel.clanCashHeld());
		assertTrue(carriesTheYellowDot(lastAdded()));
	}

	@Test
	public void turningThePluginOnWhileLoggedInAsksQuietlyOnceForTheClanCashHeld() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));

		started();

		verify(panelClient, times(1)).fetch(any());
		assertEquals(240_000_000, sidePanel.clanCashHeld());
	}

	@Test
	public void whileThePanelStaysClosedAStaffMemberIsAskedAgainEveryFiveMinutesAndTheDotFollowsTheAnswer() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		started();
		assertTrue(carriesTheYellowDot(lastAdded()));
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(STAFF_WITH_NOTHING_WAITING))));

		everyFiveMinutes().run();
		settle();

		verify(panelClient, times(2)).fetch(any());
		assertFalse(carriesTheYellowDot(lastAdded()));
		assertEquals(0, sidePanel.clanCashHeld());
	}

	@Test
	public void aMemberWhoIsNotStaffIsNeverAskedAgainWhileThePanelStaysClosed() throws Exception
	{
		started();

		everyFiveMinutes().run();
		settle();

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void whileThePanelIsOpenTheFiveMinuteAskAddsNoRequestOfItsOwn() throws Exception
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));
		NavigationButton button = started();
		open(button);

		everyFiveMinutes().run();
		settle();

		verify(panelClient, times(1)).fetch(any());
	}

	@Test
	public void loggingOutStopsTheFiveMinuteAsks() throws Exception
	{
		started();

		sidePanel.onGameStateChanged(gameState(GameState.LOGIN_SCREEN));
		settle();

		verify(quietAsks).cancel(false);
	}

	@Test
	public void turningThePluginOffStopsTheFiveMinuteAsks() throws Exception
	{
		started();

		sidePanel.shutDown();
		settle();

		verify(quietAsks).cancel(false);
	}

	@Test
	public void aNewProfileIsAskedQuietlyForItsOwnClanCashWhileThePanelIsClosed() throws Exception
	{
		started();
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(PanelJson.withStaff(PanelJson.STAFF))));

		sidePanel.onProfileChanged(new ProfileChanged());
		settle();

		assertEquals(240_000_000, sidePanel.clanCashHeld());
	}

	private Runnable everyFiveMinutes()
	{
		ArgumentCaptor<Runnable> task = ArgumentCaptor.forClass(Runnable.class);
		verify(executor).scheduleAtFixedRate(task.capture(), eq(5L), eq(5L), eq(TimeUnit.MINUTES));
		return task.getValue();
	}

	private void tradesWaiting(WaitingTrades trades) throws Exception
	{
		SwingUtilities.invokeAndWait(() -> sidePanel.unansweredTradesChanged(trades, trade -> { }));
		settle();
	}

	private static UnansweredTrade tradeFromMuse()
	{
		return new UnansweredTrade(new BuyInTrade(new CompletedTrade("Muse", 100_000_000), false, new Account("Amu2e", 7L)), Instant.EPOCH);
	}

	private static boolean carriesTheYellowDot(NavigationButton button)
	{
		BufferedImage icon = button.getIcon();
		return (icon.getRGB(icon.getWidth() - 4, 3) & 0xFFFFFF) == (PanelColors.WAIT_YELLOW.getRGB() & 0xFFFFFF);
	}

	private static PendingPost keptDrop()
	{
		return new PendingPost("2026-11-28T09:00:00Z",
			new PostPayload("drop", "0123456789abcdef", "Amu2e", null, "2026-11-28T09:00:00Z", Map.of("Item", "Dragon warhammer"), null, null));
	}

	private RetryRounds retryRounds()
	{
		return new RetryRounds()
		{
			@Override
			public long secondsUntilNext()
			{
				return untilRetry.get();
			}

			@Override
			public long finished()
			{
				return retryRoundsFinished.get();
			}
		};
	}

	private void answerThePanelWith(MemberPanel member)
	{
		when(panelClient.fetch(any())).thenReturn(CompletableFuture.completedFuture(PanelFetch.loaded(member)));
	}

	private void refreshAnswers(CompletableFuture<PanelFetch> answer)
	{
		when(panelClient.fetchFresh(any())).thenReturn(answer);
	}

	private NavigationButton openWithTheRankUpBotAnswering(MemberPanel member, RankUpAnswer answer) throws Exception
	{
		return openWithTheRankUpBotAnswering(member, CompletableFuture.completedFuture(answer));
	}

	private NavigationButton openWithTheRankUpBotAnswering(MemberPanel member, CompletableFuture<RankUpAnswer> answer) throws Exception
	{
		answerThePanelWith(member);
		when(rankUpClient.request(any())).thenReturn(answer);
		NavigationButton button = started();
		open(button);
		return button;
	}

	private NavigationButton askedForARankUp(MemberPanel member, RankUpAnswer answer) throws Exception
	{
		NavigationButton button = openWithTheRankUpBotAnswering(member, answer);
		press(button, ASK);
		return button;
	}

	private void tickAfter(long millis) throws Exception
	{
		clock.addAndGet(millis);
		tick();
	}

	private static void assertShowsTheRequestWaiting(NavigationButton button) throws Exception
	{
		assertTrue(texts(button).contains(REQUEST_SENT));
		assertFalse(visibleButtonTexts(button).contains(ASK));
	}

	private static void assertOffersTheAskButton(NavigationButton button) throws Exception
	{
		assertTrue(visibleButtonTexts(button).contains(ASK));
		assertFalse(visibleButtonTexts(button).contains(SENDING));
	}

	private NavigationButton started() throws Exception
	{
		sidePanel.startUp(retryRounds(), notSent::newestFirst);
		settle();
		return lastAdded();
	}

	private NavigationButton lastAdded()
	{
		ArgumentCaptor<NavigationButton> button = ArgumentCaptor.forClass(NavigationButton.class);
		verify(clientToolbar, atLeastOnce()).addNavigation(button.capture());
		return button.getValue();
	}

	private static Object runNow(Runnable work)
	{
		work.run();
		return null;
	}

	private static void open(NavigationButton button) throws Exception
	{
		SwingUtilities.invokeAndWait(() -> button.getPanel().onActivate());
		settle();
	}

	private static void close(NavigationButton button) throws Exception
	{
		SwingUtilities.invokeAndWait(() -> button.getPanel().onDeactivate());
	}

	private void postRecorded() throws Exception
	{
		sidePanel.postRecorded();
		settle();
	}

	private AtomicInteger countGameReads()
	{
		AtomicInteger reads = new AtomicInteger();
		doAnswer(call ->
		{
			reads.incrementAndGet();
			return runNow(call.getArgument(0));
		}).when(clientThread).invoke(any(Runnable.class));
		return reads;
	}

	private void notSentChanged() throws Exception
	{
		sidePanel.notSentChanged();
		settle();
	}

	private void tick() throws Exception
	{
		SwingUtilities.invokeAndWait(sidePanel::tick);
		settle();
	}

	private static void reopen(NavigationButton button) throws Exception
	{
		close(button);
		open(button);
	}

	private static void press(NavigationButton button, String label) throws Exception
	{
		SwingUtilities.invokeAndWait(() -> buttons(button.getPanel()).stream()
			.filter(candidate -> label.equals(candidate.getText()))
			.findFirst().orElseThrow().doClick(0));
		settle();
	}

	// Lets everything queued for the Swing thread run, including what those runs queue themselves
	private static void settle() throws Exception
	{
		for (int round = 0; round < 5; round++)
		{
			SwingUtilities.invokeAndWait(() -> { });
		}
	}

	private static List<String> visibleButtonTexts(NavigationButton button) throws Exception
	{
		List<String> texts = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> buttons(button.getPanel()).stream()
			.filter(Component::isVisible).forEach(candidate -> texts.add(candidate.getText())));
		return texts;
	}

	private static JButton buttonSaying(NavigationButton button, String text) throws Exception
	{
		List<JButton> found = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> buttons(button.getPanel()).stream()
			.filter(candidate -> text.equals(candidate.getText())).forEach(found::add));
		return found.get(0);
	}

	private static List<String> texts(NavigationButton button) throws Exception
	{
		List<String> texts = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> texts.addAll(PanelTexts.visible(button.getPanel())));
		return texts;
	}

	private static Component labelSaying(NavigationButton button, String text) throws Exception
	{
		return labelsSaying(button, text).get(0);
	}

	private static boolean showsALabelSaying(NavigationButton button, String text) throws Exception
	{
		return !labelsSaying(button, text).isEmpty();
	}

	private static List<Component> labelsSaying(NavigationButton button, String text) throws Exception
	{
		List<Component> found = new ArrayList<>();
		SwingUtilities.invokeAndWait(() -> collectLabelsSaying(button.getPanel(), text, found));
		return found;
	}

	private static void collectLabelsSaying(Container container, String text, List<Component> found)
	{
		for (Component child : container.getComponents())
		{
			if (isALabelSaying(child, text))
			{
				found.add(child);
			}
			if (child instanceof Container)
			{
				collectLabelsSaying((Container) child, text, found);
			}
		}
	}

	private static boolean isALabelSaying(Component component, String text)
	{
		return component instanceof JLabel && text.equals(((JLabel) component).getText());
	}

	private static List<JButton> buttons(Container container)
	{
		List<JButton> buttons = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (child instanceof JButton)
			{
				buttons.add((JButton) child);
			}
			else if (child instanceof Container)
			{
				buttons.addAll(buttons((Container) child));
			}
		}
		return buttons;
	}

	private static GameStateChanged gameState(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		return event;
	}

	private static ConfigChanged changed(String key)
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(SlayClanConfig.GROUP);
		event.setKey(key);
		return event;
	}
}
