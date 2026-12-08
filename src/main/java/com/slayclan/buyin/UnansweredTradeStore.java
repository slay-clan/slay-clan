package com.slayclan.buyin;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.slayclan.SlayClanConfig;
import com.slayclan.activity.Account;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Keeps unanswered trades in the plugin settings of the RuneLite profile, which RuneLite syncs to the member's
 * account. Only what the post and the question need is kept: who gave whom how much on which account, and when.
 * Neither the clan token nor the events are kept; both are read again when the trade is answered. A trade older
 * than two weeks is forgotten, since its event has long ended. Gp the member gave away is kept under its own
 * key: a plugin version from before payouts reads the first key only and would show it as gp received. Each
 * account's trades have their own keys, since RuneLite never reloads what another client on the same profile
 * wrote; an older version kept them all under one key each, which is moved to the accounts' keys on the first read.
 */
@Slf4j
@Singleton
public class UnansweredTradeStore implements TradeMemory
{
	static final String KEY = "unansweredTrades";
	static final String GIVEN_AWAY_KEY = "unansweredTradesGivenAway";
	private static final Duration KEPT_FOR = Duration.ofDays(14);

	private enum Shelf
	{
		RECEIVED(KEY),
		GIVEN_AWAY(GIVEN_AWAY_KEY);

		private final String sharedKey;

		Shelf(String sharedKey)
		{
			this.sharedKey = sharedKey;
		}

		private String keyOf(long accountHash)
		{
			return sharedKey + "." + accountHash;
		}

		private boolean holds(UnansweredTrade trade)
		{
			return trade.getTrade().getTrade().isGivenAway() == (this == GIVEN_AWAY);
		}
	}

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
		moveTheSharedKeysToTheAccounts();
		Instant oldestKept = clock.instant().minus(KEPT_FOR);
		return Stream.of(Shelf.values())
			.flatMap(this::tradesOnAccountKeys)
			.filter(trade -> trade.getAt().isAfter(oldestKept))
			.sorted(Comparator.comparing(UnansweredTrade::getAt))
			.collect(Collectors.toList());
	}

	@Override
	public void keep(long accountHash, List<UnansweredTrade> trades)
	{
		for (Shelf shelf : Shelf.values())
		{
			keepOn(shelf, accountHash, trades);
		}
	}

	private void keepOn(Shelf shelf, long accountHash, List<UnansweredTrade> trades)
	{
		String key = shelf.keyOf(accountHash);
		List<KeptTrade> kept = trades.stream()
			.filter(shelf::holds)
			.map(KeptTrade::of)
			.collect(Collectors.toList());
		if (kept.isEmpty())
		{
			configManager.unsetConfiguration(SlayClanConfig.GROUP, key);
			return;
		}
		configManager.setConfiguration(SlayClanConfig.GROUP, key, gson.toJson(kept));
	}

	private void moveTheSharedKeysToTheAccounts()
	{
		Map<Long, List<UnansweredTrade>> byAccount = Stream.of(Shelf.values())
			.flatMap(shelf -> tradesUnder(shelf.sharedKey, shelf))
			.collect(Collectors.groupingBy(trade -> trade.getTrade().getAccount().getHash(), LinkedHashMap::new, Collectors.toList()));
		byAccount.forEach((accountHash, moved) ->
		{
			List<UnansweredTrade> kept = Stream.of(Shelf.values())
				.flatMap(shelf -> tradesUnder(shelf.keyOf(accountHash), shelf))
				.collect(Collectors.toCollection(ArrayList::new));
			moved.stream().filter(trade -> !kept.contains(trade)).forEach(kept::add);
			keep(accountHash, kept);
		});
		unsetTheSharedKeys();
	}

	private void unsetTheSharedKeys()
	{
		for (Shelf shelf : Shelf.values())
		{
			if (configManager.getConfiguration(SlayClanConfig.GROUP, shelf.sharedKey) != null)
			{
				configManager.unsetConfiguration(SlayClanConfig.GROUP, shelf.sharedKey);
			}
		}
	}

	private Stream<UnansweredTrade> tradesOnAccountKeys(Shelf shelf)
	{
		String groupPrefix = SlayClanConfig.GROUP + ".";
		return configManager.getConfigurationKeys(groupPrefix + shelf.sharedKey + ".").stream()
			.map(fullKey -> fullKey.substring(groupPrefix.length()))
			.sorted()
			.flatMap(accountKey -> tradesUnder(accountKey, shelf));
	}

	private Stream<UnansweredTrade> tradesUnder(String key, Shelf shelf)
	{
		return stored(key).stream().filter(KeptTrade::isUsable).map(kept -> kept.toTrade(shelf));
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

		private UnansweredTrade toTrade(Shelf shelf)
		{
			CompletedTrade completed = shelf == Shelf.GIVEN_AWAY ? CompletedTrade.givenTo(partner, gp) : new CompletedTrade(partner, gp);
			BuyInTrade trade = new BuyInTrade(completed, partnerHoldsBuyIns, new Account(account, accountHash));
			return new UnansweredTrade(trade, Instant.ofEpochMilli(atMillis));
		}
	}
}
