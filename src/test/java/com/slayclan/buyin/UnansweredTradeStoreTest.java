package com.slayclan.buyin;

import com.google.gson.Gson;
import com.slayclan.SlayClanConfig;
import com.slayclan.activity.Account;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.runelite.client.config.ConfigManager;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class UnansweredTradeStoreTest
{
	private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");
	private static final Account MAIN = new Account("Xalchs", 7L);
	private static final Account ALT = new Account("Xalchs alt", 8L);
	private static final String MAIN_KEY = "unansweredTrades.7";

	private final ConfigManager configManager = mock(ConfigManager.class);
	private final Map<String, String> settings = new HashMap<>();
	private final UnansweredTradeStore store = new UnansweredTradeStore(configManager, new Gson(), Clock.fixed(NOW, ZoneOffset.UTC));

	@Before
	public void setUp()
	{
		when(configManager.getConfiguration(anyString(), anyString())).thenAnswer(invocation -> settings.get(invocation.<String>getArgument(1)));
		doAnswer(invocation -> settings.put(invocation.getArgument(1), invocation.getArgument(2)))
			.when(configManager).setConfiguration(anyString(), anyString(), anyString());
		doAnswer(invocation -> settings.remove(invocation.<String>getArgument(1)))
			.when(configManager).unsetConfiguration(anyString(), anyString());
		when(configManager.getConfigurationKeys(anyString())).thenAnswer(invocation -> settings.keySet().stream()
			.map(key -> SlayClanConfig.GROUP + "." + key)
			.filter(key -> key.startsWith(invocation.getArgument(0)))
			.collect(Collectors.toList()));
	}

	@Test
	public void aKeptTradeComesBackAsItWasAfterARestart()
	{
		store.keep(7L, List.of(tradeFrom(MAIN, NOW)));

		assertEquals(List.of(tradeFrom(MAIN, NOW)), store.restore());
	}

	@Test
	public void onlyTheTradeItselfIsKeptInTheProfile()
	{
		store.keep(7L, List.of(tradeFrom(MAIN, NOW)));

		assertEquals("[{\"partner\":\"Muse\",\"gp\":100000000,\"partnerHoldsBuyIns\":true,\"account\":\"Xalchs\",\"accountHash\":7,\"atMillis\":" + NOW.toEpochMilli() + "}]",
			settings.get(MAIN_KEY));
	}

	@Test
	public void eachAccountsTradesAreKeptUnderTheirOwnKeySoAClientOnAnotherAccountNeverRewritesThem()
	{
		store.keep(7L, List.of(tradeFrom(MAIN, NOW)));
		store.keep(8L, List.of(tradeFrom(ALT, NOW)));

		store.keep(7L, List.of());

		assertNull(settings.get(MAIN_KEY));
		assertEquals(List.of(tradeFrom(ALT, NOW)), store.restore());
	}

	@Test
	public void tradesKeptUnderTheOldSharedKeyMoveToTheirAccountsKeysAndNoneIsLost()
	{
		settings.put(UnansweredTradeStore.KEY, new Gson().toJson(List.of(kept(MAIN), kept(ALT))));

		assertEquals(List.of(tradeFrom(MAIN, NOW), tradeFrom(ALT, NOW)), store.restore());
		assertNull(settings.get(UnansweredTradeStore.KEY));
		assertEquals(List.of(tradeFrom(MAIN, NOW), tradeFrom(ALT, NOW)), store.restore());
	}

	@Test
	public void aRestoredTradeIsSentUnderTheAccountItWasMadeOn()
	{
		store.keep(7L, List.of(tradeFrom(MAIN, NOW)));

		assertEquals(MAIN, store.restore().get(0).getTrade().getAccount());
	}

	@Test
	public void aTradeKeptForMoreThanTwoWeeksIsForgotten()
	{
		store.keep(7L, List.of(tradeFrom(MAIN, NOW.minus(Duration.ofDays(15)))));

		assertEquals(List.of(), store.restore());
	}

	@Test
	public void keptTradesThatCannotBeReadAreForgotten()
	{
		settings.put(MAIN_KEY, "not json");

		assertEquals(List.of(), store.restore());
	}

	@Test
	public void theTradesAreKeptInTheSlayClanSettingsOfTheProfile()
	{
		store.keep(7L, List.of(tradeFrom(MAIN, NOW)));

		verify(configManager).setConfiguration(eq(SlayClanConfig.GROUP), eq(MAIN_KEY), anyString());
	}

	private static UnansweredTrade tradeFrom(Account account, Instant at)
	{
		BuyInTrade trade = new BuyInTrade(new CompletedTrade("Muse", 100_000_000), true, account);
		return new UnansweredTrade(trade, at);
	}

	private static Map<String, Object> kept(Account account)
	{
		return Map.of("partner", "Muse", "gp", 100_000_000, "partnerHoldsBuyIns", true, "account", account.getName(),
			"accountHash", account.getHash(), "atMillis", NOW.toEpochMilli());
	}
}
