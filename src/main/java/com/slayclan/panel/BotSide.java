package com.slayclan.panel;

import com.slayclan.SlayClanConfig;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigService;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PendingPostStore;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * What the panel takes from the clan's side: the member's settings for reaching the bot, the bot's answer, the
 * clan config and the posts the plugin still has to deliver.
 */
@Singleton
public class BotSide
{
	private final SlayClanConfig config;
	private final PanelClient panelClient;
	private final RankUpClient rankUpClient;
	private final RemoteConfigService remoteConfigService;
	private final PendingPostStore pendingPostStore;
	private final ScheduledExecutorService executor;

	@Inject
	public BotSide(SlayClanConfig config, BotClients clients, RemoteConfigService remoteConfigService, PendingPostStore pendingPostStore,
		ScheduledExecutorService executor)
	{
		this.config = config;
		this.panelClient = clients.getPanel();
		this.rankUpClient = clients.getRankUp();
		this.remoteConfigService = remoteConfigService;
		this.pendingPostStore = pendingPostStore;
		this.executor = executor;
	}

	boolean hidesDoneTasks()
	{
		return config.hideDoneTasks();
	}

	boolean showsClanRanking()
	{
		return config.showClanRanking();
	}

	boolean wantsThePanelShown()
	{
		return config.showSidePanel();
	}

	PanelSetup setup(boolean loggedIn)
	{
		return PanelSetup.of(config.enabled(), config.botUrl(), config.clanToken(), loggedIn);
	}

	CompletableFuture<PanelFetch> ask()
	{
		return panelClient.fetch(target());
	}

	CompletableFuture<PanelFetch> askFresh()
	{
		return panelClient.fetchFresh(target());
	}

	CompletableFuture<RankUpAnswer> askToRankUp()
	{
		return rankUpClient.request(target());
	}

	private BotTarget target()
	{
		return new BotTarget(PanelText.trimmed(config.botUrl()), PanelText.trimmed(config.clanToken()));
	}

	/** Null while it has not loaded. */
	RemoteConfig clanConfig()
	{
		return remoteConfigService.current();
	}

	/** The kept posts live in the profile, which is read off the client and Swing threads. */
	void offTheGameAndSwingThreads(Runnable work)
	{
		executor.execute(work);
	}

	ScheduledFuture<?> every(long minutes, Runnable task)
	{
		return executor.scheduleAtFixedRate(task, minutes, minutes, TimeUnit.MINUTES);
	}

	List<PendingPost> keptPosts(GameRead game)
	{
		return pendingPostStore.load(game.getAccountHash(), Instant.now());
	}
}
