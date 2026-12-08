package com.slayclan.panel;

import com.slayclan.discord.BotTarget;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;
import org.junit.Rule;
import org.junit.Test;

public class BesideTheBotTest
{
	private static final String TOKEN = "sc_test-token";

	@Rule
	public final MockWebServer server = new MockWebServer();
	@Rule
	public final MockWebServer elsewhere = new MockWebServer();

	private final BesideTheBot bot = new BesideTheBot(new OkHttpClient());

	@Test
	public void theRequestGoesBesideThePostsAddressWithTheMembersToken() throws Exception
	{
		server.enqueue(new MockResponse().setBody("hello"));

		assertEquals("hello", ask(TOKEN));

		RecordedRequest request = server.takeRequest();
		assertEquals("/api/v1/rankup Bearer " + TOKEN, request.getPath() + " " + request.getHeader("Authorization"));
	}

	@Test
	public void aRedirectIsNotFollowedSoTheTokenStaysWithTheBot() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(302).setHeader("Location", elsewhere.url("/api/v1/rankup")));

		ask(TOKEN);

		assertNull(elsewhere.takeRequest(100, TimeUnit.MILLISECONDS));
	}

	@Test
	public void aTokenAHeaderCannotCarryIsNeverSentAndTheAskFails() throws Exception
	{
		try
		{
			ask("sc_bad\ntoken");
			fail("The request was sent");
		}
		catch (ExecutionException notSent)
		{
			assertEquals(0, server.getRequestCount());
		}
	}

	private String ask(String token) throws Exception
	{
		BotTarget target = new BotTarget("http://localhost:" + server.getPort() + "/api/v1/posts", token);
		return bot.ask(target, new BesideTheBot.Ask("rankup", Request.Builder::get, "a test request"), response -> BesideTheBot.body(response, 1_000))
			.get(5, TimeUnit.SECONDS);
	}
}
