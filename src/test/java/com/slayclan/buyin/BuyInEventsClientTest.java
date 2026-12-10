package com.slayclan.buyin;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;
import org.junit.Rule;
import org.junit.Test;

public class BuyInEventsClientTest
{
	private static final String TOKEN = "sc_test-token";
	private static final String SWEATFEST = "{\"status\":\"ok\",\"message\":\"x\",\"events\":[{\"id\":\"100\",\"title\":\"Sweatfest\"}]}";

	@Rule
	public final MockWebServer server = new MockWebServer();

	private final BuyInEventsClient client = new BuyInEventsClient(new OkHttpClient(), new Gson());

	@Test
	public void theEventsWithAnOpenBuyInListComeFromTheBot() throws Exception
	{
		server.enqueue(new MockResponse().setBody(SWEATFEST));

		assertEquals(Optional.of(List.of(new BuyInEvent("100", "Sweatfest"))), openEvents().map(OpenEvents::getBuyIns));
	}

	@Test
	public void theEventsWithAnOpenPayoutListComeFromTheBotToo() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"ok\",\"events\":[],\"payoutEvents\":[{\"id\":\"90\",\"title\":\"Raid Race\"}]}"));

		assertEquals(Optional.of(new OpenEvents(List.of(), List.of(new BuyInEvent("90", "Raid Race")), List.of())), openEvents());
	}

	@Test
	public void theEndedEventsStaffMayStillPassBuyInsOnForComeFromTheBotToo() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"ok\",\"events\":[],\"payoutEvents\":[],\"passOnEvents\":[{\"id\":\"90\",\"title\":\"Raid Race\"}]}"));

		assertEquals(Optional.of(new OpenEvents(List.of(), List.of(), List.of(new BuyInEvent("90", "Raid Race")))), openEvents());
	}

	@Test
	public void aBotFromBeforePayoutsNamesNoEndedEventToPassBuyInsOnFor() throws Exception
	{
		server.enqueue(new MockResponse().setBody(SWEATFEST));

		assertEquals(Optional.of(List.of()), openEvents().map(OpenEvents::getPassOn));
	}

	@Test
	public void aBotFromBeforePayoutsHasNoEventWithAnOpenPayoutList() throws Exception
	{
		server.enqueue(new MockResponse().setBody(SWEATFEST));

		assertEquals(Optional.of(List.of()), openEvents().map(OpenEvents::getPayouts));
	}

	@Test
	public void aPayoutEventWithoutATitleIsLeftOut() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"ok\",\"events\":[],\"payoutEvents\":[{\"id\":\"90\"}]}"));

		assertEquals(Optional.of(OpenEvents.NONE), openEvents());
	}

	@Test
	public void theBotIsAskedBesideThePostsAddressWithTheMembersToken() throws Exception
	{
		server.enqueue(new MockResponse().setBody(SWEATFEST));

		openEvents();

		RecordedRequest request = server.takeRequest();
		assertEquals("/api/v1/buy-in-events Bearer " + TOKEN, request.getPath() + " " + request.getHeader("Authorization"));
	}

	@Test
	public void aBotFromBeforeBuyInsCountsAsABotWithoutBuyInsSoNothingIsAsked() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"status\":\"error\",\"message\":\"Not found.\"}"));

		assertEquals(Optional.empty(), openEvents());
	}

	@Test
	public void aBotThatDropsTheConnectionCountsAsNotReachedRatherThanAsABotWithoutBuyIns() throws Exception
	{
		server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START));

		assertNotReached();
	}

	@Test
	public void aBotAnsweringWithAServerErrorCountsAsNotReachedRatherThanAsABotWithoutBuyIns() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(503));

		assertNotReached();
	}

	@Test
	public void aTokenTheBotDoesNotAcceptIsReportedAsARefusedTokenRatherThanAsNotReached() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(401));

		assertEquals(EventsNotAnswered.Why.TOKEN_REFUSED, whyNotAnswered());
	}

	@Test
	public void aBotThatIsAskedTooOftenIsReportedAsBusyRatherThanAsNotReached() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429));

		assertEquals(EventsNotAnswered.Why.BUSY, whyNotAnswered());
	}

	@Test
	public void aBotAnsweringWithoutEventsSaysThatNoEventTakesBuyIns() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"ok\",\"events\":[]}"));

		assertEquals(Optional.of(OpenEvents.NONE), openEvents());
	}

	@Test
	public void anAnswerThatCannotBeReadCountsAsNotReachedRatherThanAsABotWithoutBuyIns() throws Exception
	{
		server.enqueue(new MockResponse().setBody("not json"));

		assertNotReached();
	}

	@Test
	public void anEventWithoutAnIdIsLeftOut() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"ok\",\"events\":[{\"title\":\"Sweatfest\"}]}"));

		assertEquals(Optional.of(OpenEvents.NONE), openEvents());
	}

	private Optional<OpenEvents> openEvents() throws Exception
	{
		String botUrl = "http://localhost:" + server.getPort() + "/api/v1/posts";
		return client.openEvents(new BotTarget(botUrl, TOKEN)).get(5, TimeUnit.SECONDS);
	}

	private void assertNotReached() throws Exception
	{
		try
		{
			openEvents();
			fail("The bot was read as answering");
		}
		catch (ExecutionException notReached)
		{
			assertNotNull(notReached.getCause());
		}
	}

	private EventsNotAnswered.Why whyNotAnswered() throws Exception
	{
		try
		{
			openEvents();
			throw new AssertionError("The bot was read as answering");
		}
		catch (ExecutionException notAnswered)
		{
			return EventsNotAnswered.whyOf(notAnswered.getCause());
		}
	}
}
