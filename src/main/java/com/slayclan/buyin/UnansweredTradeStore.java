package com.slayclan.buyin;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.slayclan.SlayClanConfig;
import com.slayclan.activity.Account;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Keeps unanswered trades in the plugin settings of the RuneLite profile. The bot target is left out, since it
 * holds the clan token: a restored trade goes to the bot the member has set when it is answered. A trade older
 * than two weeks is forgotten, since its event has long ended.
 */
@Slf4j
@Singleton
public class UnansweredTradeStore implements TradeMemory
{
	static final String KEY = "unansweredTrades";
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
		Instant oldestKept = clock.instant().minus(KEPT_FOR);
		return stored().stream()
			.filter(KeptTrade::isUsable)
			.map(KeptTrade::toTrade)
			.filter(trade -> trade.getAt().isAfter(oldestKept))
			.collect(Collectors.toList());
	}

	@Override
	public void keep(List<UnansweredTrade> trades)
	{
		List<KeptTrade> kept = trades.stream().map(KeptTrade::of).collect(Collectors.toList());
		configManager.setConfiguration(SlayClanConfig.GROUP, KEY, gson.toJson(kept));
	}

	private List<KeptTrade> stored()
	{
		String json = configManager.getConfiguration(SlayClanConfig.GROUP, KEY);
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
		private List<KeptChoice> choices;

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
			kept.choices = unanswered.getChoices().stream().map(KeptChoice::of).collect(Collectors.toList());
			return kept;
		}

		private UnansweredTrade toTrade()
		{
			BuyInTrade trade = new BuyInTrade(new CompletedTrade(partner, gp), partnerHoldsBuyIns, new Account(account, accountHash), null);
			List<BuyInChoice> restored = new ArrayList<>();
			if (choices != null)
			{
				choices.stream().filter(KeptChoice::isUsable).forEach(choice -> restored.add(choice.toChoice()));
			}
			return new UnansweredTrade(trade, List.copyOf(restored), Instant.ofEpochMilli(atMillis));
		}
	}

	private static final class KeptChoice
	{
		private String eventId;
		private String eventTitle;
		private BuyInChoice.Kind kind;
		private String label;

		private static boolean isUsable(KeptChoice kept)
		{
			return kept != null && kept.eventId != null && kept.kind != null;
		}

		private static KeptChoice of(BuyInChoice choice)
		{
			KeptChoice kept = new KeptChoice();
			kept.eventId = choice.getEvent().getId();
			kept.eventTitle = choice.getEvent().getTitle();
			kept.kind = choice.getKind();
			kept.label = choice.getLabel();
			return kept;
		}

		private BuyInChoice toChoice()
		{
			return new BuyInChoice(new BuyInEvent(eventId, eventTitle), kind, label);
		}
	}
}
