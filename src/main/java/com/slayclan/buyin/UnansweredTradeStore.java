package com.slayclan.buyin;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.slayclan.SlayClanConfig;
import com.slayclan.activity.Account;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Keeps unanswered trades in the plugin settings of the RuneLite profile, which RuneLite syncs to the member's
 * account. Only what the post and the question need is kept: who gave how much to which account, and when.
 * Neither the clan token nor the events are kept; both are read again when the trade is answered. A trade older
 * than two weeks is forgotten, since its event has long ended. Each account's trades have their own key, since
 * RuneLite never reloads what another client on the same profile wrote; an older version kept them all under one
 * key, which is moved to the accounts' keys on the first read.
 */
@Slf4j
@Singleton
public class UnansweredTradeStore implements TradeMemory
{
	static final String KEY = "unansweredTrades";
	private static final String ACCOUNT_KEY_PREFIX = KEY + ".";
	private static final Duration KEPT_FOR = Duration.ofDays(14);

	private final ConfigManager configManager;
	private final Gson gson;
	private final Clock clock;

	@Inject
	UnansweredTradeStore(ConfigManager configManager, Gson gson)
	{
		this(configManager, gson, Clock.systemUTC());
	}

	UnansweredTradeStore(ConfigManager configManager, Gson gson, Clock clock)
	{
		this.configManager = configManager;
		this.gson = gson;
		this.clock = clock;
	}

	@Override
	public List<UnansweredTrade> restore()
	{
		moveTheSharedKeyToTheAccounts();
		Instant oldestKept = clock.instant().minus(KEPT_FOR);
		return accountKeys().stream()
			.flatMap(key -> trades(key).stream())
			.filter(trade -> trade.getAt().isAfter(oldestKept))
			.collect(Collectors.toList());
	}

	@Override
	public void keep(long accountHash, List<UnansweredTrade> trades)
	{
		String key = ACCOUNT_KEY_PREFIX + accountHash;
		if (trades.isEmpty())
		{
			configManager.unsetConfiguration(SlayClanConfig.GROUP, key);
			return;
		}
		List<KeptTrade> kept = trades.stream().map(KeptTrade::of).collect(Collectors.toList());
		configManager.setConfiguration(SlayClanConfig.GROUP, key, gson.toJson(kept));
	}

	private void moveTheSharedKeyToTheAccounts()
	{
		if (configManager.getConfiguration(SlayClanConfig.GROUP, KEY) == null)
		{
			return;
		}
		Map<Long, List<UnansweredTrade>> byAccount = trades(KEY).stream()
			.collect(Collectors.groupingBy(trade -> trade.getTrade().getAccount().getHash(), LinkedHashMap::new, Collectors.toList()));
		byAccount.forEach((accountHash, moved) ->
		{
			List<UnansweredTrade> kept = new ArrayList<>(trades(ACCOUNT_KEY_PREFIX + accountHash));
			moved.stream().filter(trade -> !kept.contains(trade)).forEach(kept::add);
			keep(accountHash, kept);
		});
		configManager.unsetConfiguration(SlayClanConfig.GROUP, KEY);
	}

	private List<String> accountKeys()
	{
		String groupPrefix = SlayClanConfig.GROUP + ".";
		return configManager.getConfigurationKeys(groupPrefix + ACCOUNT_KEY_PREFIX).stream()
			.map(key -> key.substring(groupPrefix.length()))
			.sorted()
			.collect(Collectors.toList());
	}

	private List<UnansweredTrade> trades(String key)
	{
		return stored(key).stream().filter(KeptTrade::isUsable).map(KeptTrade::toTrade).collect(Collectors.toList());
	}

	private List<KeptTrade> stored(String key)
	{
		String json = configManager.getConfiguration(SlayClanConfig.GROUP, key);
		if (json == null)
		{
			return List.of();
		}
		try
		{
			KeptTrade[] kept = gson.fromJson(json, KeptTrade[].class);
			return kept == null ? List.of() : List.of(kept);
		}
		catch (JsonParseException | IllegalStateException unreadable)
		{
			log.debug("The unanswered buy-in trades could not be read and are forgotten");
			return List.of();
		}
	}

	private static final class KeptTrade
	{
		private String partner;
		private long gp;
		private boolean partnerHoldsBuyIns;
		private String account;
		private long accountHash;
		private long atMillis;

		// Edited by hand or written by another version, so any field may be missing
		private static boolean isUsable(KeptTrade kept)
		{
			return kept != null && kept.partner != null && kept.account != null;
		}

		private static KeptTrade of(UnansweredTrade unanswered)
		{
			BuyInTrade trade = unanswered.getTrade();
			KeptTrade kept = new KeptTrade();
			kept.partner = trade.getTrade().getPartner();
			kept.gp = trade.getTrade().getGp();
			kept.partnerHoldsBuyIns = trade.isPartnerHoldsBuyIns();
			kept.account = trade.getAccount().getName();
			kept.accountHash = trade.getAccount().getHash();
			kept.atMillis = unanswered.getAt().toEpochMilli();
			return kept;
		}

		private UnansweredTrade toTrade()
		{
			BuyInTrade trade = new BuyInTrade(new CompletedTrade(partner, gp), partnerHoldsBuyIns, new Account(account, accountHash));
			return new UnansweredTrade(trade, Instant.ofEpochMilli(atMillis));
		}
	}
}
