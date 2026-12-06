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
import net.runelite.client.config.ConfigManager;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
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

	private final ConfigManager configManager = mock(ConfigManager.class);
	private final Map<String, String> settings = new HashMap<>();
	private final UnansweredTradeStore store = new UnansweredTradeStore(configManager, new Gson(), Clock.fixed(NOW, ZoneOffset.UTC));

	@Before
	public void setUp()
	{
		when(configManager.getConfiguration(anyString(), anyString())).thenAnswer(invocation -> settings.get(invocation.<String>getArgument(1)));
		doAnswer(invocation -> settings.put(invocation.getArgument(1), invocation.getArgument(2)))
			.when(configManager).setConfiguration(anyString(), anyString(), anyString());
	}

	@Test
	public void aKeptTradeComesBackAsItWasAfterARestart()
	{
		store.keep(List.of(tradeFrom(NOW)));

		assertEquals(List.of(tradeFrom(NOW)), store.restore());
	}

	@Test
	public void onlyTheTradeItselfIsKeptInTheProfile()
	{
		store.keep(List.of(tradeFrom(NOW)));

		assertEquals("[{\"partner\":\"Muse\",\"gp\":100000000,\"partnerHoldsBuyIns\":true,\"account\":\"Xalchs\",\"accountHash\":7,\"atMillis\":" + NOW.toEpochMilli() + "}]",
			settings.get(UnansweredTradeStore.KEY));
	}

	@Test
	public void gpTheMemberGaveAwayComesBackAsGpGivenAwayAfterARestart()
	{
		UnansweredTrade paidOut = new UnansweredTrade(new BuyInTrade(CompletedTrade.givenTo("Muse", 100_000_000), false, new Account("Xalchs", 7L)), NOW);

		store.keep(List.of(paidOut));

		assertEquals(List.of(paidOut), store.restore());
	}

	@Test
	public void gpTheMemberGaveAwayIsKeptWhereAVersionFromBeforePayoutsNeverReadsItAsGpReceived()
	{
		UnansweredTrade paidOut = new UnansweredTrade(new BuyInTrade(CompletedTrade.givenTo("Imve", 50_000_000), false, new Account("Xalchs", 7L)), NOW);

		store.keep(List.of(paidOut, tradeFrom(NOW)));

		assertFalse(settings.get(UnansweredTradeStore.KEY).contains("Imve"));
		assertTrue(settings.get(UnansweredTradeStore.GIVEN_AWAY_KEY).contains("Imve"));
	}

	@Test
	public void tradesKeptInBothPlacesComeBackInTheOrderTheyWereMade()
	{
		UnansweredTrade paidOutEarlier = new UnansweredTrade(new BuyInTrade(CompletedTrade.givenTo("Imve", 50_000_000), false, new Account("Xalchs", 7L)), NOW.minusSeconds(60));

		store.keep(List.of(paidOutEarlier, tradeFrom(NOW)));

		assertEquals(List.of(paidOutEarlier, tradeFrom(NOW)), store.restore());
	}

	@Test
	public void aTradeKeptByAVersionFromBeforePayoutsComesBackAsGpTheMemberReceived()
	{
		settings.put(UnansweredTradeStore.KEY, "[{\"partner\":\"Muse\",\"gp\":100000000,\"partnerHoldsBuyIns\":true,\"account\":\"Xalchs\",\"accountHash\":7,\"atMillis\":" + NOW.toEpochMilli() + "}]");

		assertEquals(List.of(tradeFrom(NOW)), store.restore());
	}

	@Test
	public void aRestoredTradeIsSentUnderTheAccountItWasMadeOn()
	{
		store.keep(List.of(tradeFrom(NOW)));

		assertEquals(new Account("Xalchs", 7L), store.restore().get(0).getTrade().getAccount());
	}

	@Test
	public void aTradeKeptForMoreThanTwoWeeksIsForgotten()
	{
		store.keep(List.of(tradeFrom(NOW.minus(Duration.ofDays(15)))));

		assertEquals(List.of(), store.restore());
	}

	@Test
	public void keptTradesThatCannotBeReadAreForgotten()
	{
		settings.put(UnansweredTradeStore.KEY, "not json");

		assertEquals(List.of(), store.restore());
	}

	@Test
	public void theTradesAreKeptInTheSlayClanSettingsOfTheProfile()
	{
		store.keep(List.of(tradeFrom(NOW)));

		verify(configManager).setConfiguration(eq(SlayClanConfig.GROUP), eq(UnansweredTradeStore.KEY), anyString());
	}

	private static UnansweredTrade tradeFrom(Instant at)
	{
		BuyInTrade trade = new BuyInTrade(new CompletedTrade("Muse", 100_000_000), true, new Account("Xalchs", 7L));
		return new UnansweredTrade(trade, at);
	}
}
