package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Rule;
import org.junit.Test;

public class PanelClientTest
{
	private static final String TOKEN = "sc_test-token";

	@Rule
	public final MockWebServer server = new MockWebServer();

	@Rule
	public final MockWebServer elsewhere = new MockWebServer();

	private final PanelClient client = new PanelClient(new OkHttpClient(), new Gson());

	@Test
	public void theMembersNumbersLoadFromTheBotsAnswer() throws Exception
	{
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER));

		PanelFetch fetch = fetch();

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		assertEquals("Hero", fetch.getPanel().getRank());
	}

	@Test
	public void asksTheBotForTheMembersNumbersWithTheMembersToken() throws Exception
	{
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER));

		fetch();

		RecordedRequest request = server.takeRequest();
		assertEquals("GET", request.getMethod());
		assertEquals("/api/v1/me", request.getPath());
		assertEquals("Bearer " + TOKEN, request.getHeader("Authorization"));
	}

	@Test
	public void aBotFromBeforeThePanelExistedIsReportedAsNotSupportingIt() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"status\":\"error\",\"message\":\"Not found.\"}"));

		assertEquals(PanelFetch.Outcome.NOT_SUPPORTED, fetch().getOutcome());
	}

	@Test
	public void aTokenTheBotDoesNotAcceptIsReportedAsRejected() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(401).setBody("{\"status\":\"error\",\"message\":\"Token not accepted.\"}"));

		assertEquals(PanelFetch.Outcome.TOKEN_REJECTED, fetch().getOutcome());
	}

	@Test
	public void aMemberTheBotRefusesGetsTheBotsReason() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"refused\",\"message\":\"x\",\"reason\":\"You are no longer an active member.\"}"));

		PanelFetch fetch = fetch();

		assertEquals(PanelFetch.Outcome.REFUSED, fetch.getOutcome());
		assertEquals("You are no longer an active member.", fetch.getReason());
	}

	@Test
	public void aBusyOrBrokenBotIsReportedAsUnavailable() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "60"));
		server.enqueue(new MockResponse().setResponseCode(503));

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch().getOutcome());
		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch().getOutcome());
		assertEquals(2, server.getRequestCount());
	}

	@Test
	public void aBotThatCannotBeReachedIsReportedAsUnavailable() throws Exception
	{
		String url = botUrl();
		server.shutdown();

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, client.fetch(new BotTarget(url, TOKEN)).get(5, TimeUnit.SECONDS).getOutcome());
	}

	@Test
	public void theTokenIsNeverSentOverAnUnprotectedAddress() throws Exception
	{
		PanelFetch fetch = client.fetch(new BotTarget("http://bot.example/api/v1/posts", TOKEN)).get(5, TimeUnit.SECONDS);

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch.getOutcome());
	}

	@Test
	public void aTokenThatCannotBeSentIsReportedAsRejectedWithoutAnErrorOrARequest() throws Exception
	{
		PanelFetch fetch = client.fetch(new BotTarget(botUrl(), "sc_töken\n")).get(5, TimeUnit.SECONDS);

		assertEquals(PanelFetch.Outcome.TOKEN_REJECTED, fetch.getOutcome());
		assertEquals(0, server.getRequestCount());
	}

	@Test
	public void anAnswerThatBreaksTheReadingIsReportedAsUnavailableInsteadOfNeverArriving() throws Exception
	{
		PanelClient breaking = new PanelClient(new OkHttpClient(), body ->
		{
			throw new IllegalStateException("broken");
		});
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER));

		PanelFetch fetch = breaking.fetch(new BotTarget(botUrl(), TOKEN)).get(5, TimeUnit.SECONDS);

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch.getOutcome());
	}

	@Test
	public void givingUpOnAnAnswerAlsoStopsTheRequestThatIsOnItsWay() throws Exception
	{
		OkHttpClient http = new OkHttpClient();
		CountDownLatch nothingRunning = new CountDownLatch(1);
		server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
		CompletableFuture<PanelFetch> answer = new PanelClient(http, new Gson()).fetch(new BotTarget(botUrl(), TOKEN));
		server.takeRequest();
		http.dispatcher().setIdleCallback(nothingRunning::countDown);

		answer.cancel(false);

		assertTrue(nothingRunning.await(3, TimeUnit.SECONDS));
		assertEquals(0, http.dispatcher().runningCallsCount());
	}

	@Test
	public void aRedirectIsNotFollowedSoTheTokenStaysWithTheBot() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(302).setHeader("Location", elsewhere.url("/api/v1/me")));

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch().getOutcome());
		assertEquals(0, elsewhere.getRequestCount());
		assertNull(elsewhere.takeRequest(100, TimeUnit.MILLISECONDS));
	}

	@Test
	public void anAnswerFarLargerThanAnyRealOneIsNotRead() throws Exception
	{
		String padding = "x".repeat((int) PanelClient.MAX_BODY_BYTES);
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER.replace("\"rsn\"", "\"padding\":\"" + padding + "\",\"rsn\"")));

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch().getOutcome());
	}

	@Test
	public void aRefreshAsksTheBotForNumbersReadFromTheSheetJustNow() throws Exception
	{
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER));

		client.fetchFresh(new BotTarget(botUrl(), TOKEN)).get(5, TimeUnit.SECONDS);

		assertEquals("1", server.takeRequest().getRequestUrl().queryParameter("fresh"));
	}

	@Test
	public void thePanelAskingByItselfLetsTheBotAnswerFromItsLastRead() throws Exception
	{
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER));

		fetch();

		assertNull(server.takeRequest().getRequestUrl().queryParameter("fresh"));
	}

	private PanelFetch fetch() throws Exception
	{
		return client.fetch(new BotTarget(botUrl(), TOKEN)).get(5, TimeUnit.SECONDS);
	}

	@Test
	public void numbersTheBotSendsSlowlyStillShowInsteadOfAnUnreachableMessage() throws Exception
	{
		OkHttpClient impatient = new OkHttpClient.Builder().readTimeout(1, TimeUnit.SECONDS).build();
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER).setHeadersDelay(2, TimeUnit.SECONDS));

		PanelFetch fetch = new PanelClient(impatient, new Gson()).fetch(new BotTarget(botUrl(), TOKEN)).get(10, TimeUnit.SECONDS);

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
	}

	@Test
	public void aHostThatTricklesItsAnswerForeverEndsAsAnUnreachableBotInsteadOfLoadingForever() throws Exception
	{
		server.enqueue(new MockResponse().setBody(PanelJson.MEMBER).throttleBody(1, 200, TimeUnit.MILLISECONDS));
		PanelClient limited = new PanelClient(new OkHttpClient(), new PanelReplyParser(new Gson())::parse, 1_000);

		PanelFetch fetch = limited.fetch(new BotTarget(botUrl(), TOKEN)).get(5, TimeUnit.SECONDS);

		assertEquals(PanelFetch.Outcome.UNAVAILABLE, fetch.getOutcome());
	}

	private String botUrl()
	{
		return "http://localhost:" + server.getPort() + "/api/v1/posts";
	}
}
