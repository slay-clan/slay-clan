package com.slayclan.buyin;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import static org.junit.Assert.assertEquals;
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

		assertEquals(List.of(new BuyInEvent("100", "Sweatfest")), openEvents());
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
	public void aBotFromBeforeBuyInsHasNoEventsToAskAbout() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"status\":\"error\",\"message\":\"Not found.\"}"));

		assertEquals(List.of(), openEvents());
	}

	@Test
	public void anAnswerThatCannotBeReadHasNoEventsToAskAbout() throws Exception
	{
		server.enqueue(new MockResponse().setBody("not json"));

		assertEquals(List.of(), openEvents());
	}

	@Test
	public void anEventWithoutAnIdIsLeftOut() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"ok\",\"events\":[{\"title\":\"Sweatfest\"}]}"));

		assertEquals(List.of(), openEvents());
	}

	private List<BuyInEvent> openEvents() throws Exception
	{
		String botUrl = "http://localhost:" + server.getPort() + "/api/v1/posts";
		return client.openEvents(new BotTarget(botUrl, TOKEN)).get(5, TimeUnit.SECONDS);
	}
}
