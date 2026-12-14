package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Rule;
import org.junit.Test;

public class RankUpClientTest
{
	private static final String TOKEN = "sc_test-token";
	private static final String SENT = "Your rank-up request to Elder was sent to staff. The bot will DM you their answer, so keep your DMs open.";

	@Rule
	public final MockWebServer server = new MockWebServer();

	private final RankUpClient client = new RankUpClient(new OkHttpClient(), new Gson());

	@Test
	public void aRequestTheBotSentToStaffBringsTheBotsWordsForTheChat() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"sent\",\"message\":\"" + SENT + "\"}"));

		RankUpAnswer answer = request();

		assertFalse(answer.isFromABotWithoutRankUpRequests());
		assertTrue(answer.isSent());
		assertEquals(SENT, answer.getMessage());
	}

	@Test
	public void aRequestTheBotRefusedBringsTheReasonForTheChat() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"refused\",\"message\":\"You have 1400 points and Elder needs 1500, so 100 to go.\"}"));

		RankUpAnswer answer = request();

		assertFalse(answer.isSent());
		assertEquals("You have 1400 points and Elder needs 1500, so 100 to go.", answer.getMessage());
	}

	@Test
	public void theRequestIsPostedBesideThePostsAddressWithTheMembersToken() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"status\":\"sent\",\"message\":\"x\"}"));

		request();

		RecordedRequest sent = server.takeRequest();
		assertEquals("POST /api/v1/rankup Bearer " + TOKEN, sent.getMethod() + " " + sent.getPath() + " " + sent.getHeader("Authorization"));
	}

	@Test
	public void aBotThatAnswers404IsTreatedAsOlderSoThePanelOpensTheRankUpChannelInstead() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(404).setBody("{\"status\":\"error\",\"message\":\"Not found.\"}"));

		assertTrue(request().isFromABotWithoutRankUpRequests());
	}

	@Test
	public void aBotThatIsStartingAnswers503WithItsOwnWordsForTheChatInsteadOfOpeningTheRankUpChannel() throws Exception
	{
		String starting = "The bot is starting, press the button again in a minute.";
		server.enqueue(new MockResponse().setResponseCode(503).setBody("{\"status\":\"error\",\"message\":\"" + starting + "\"}"));

		RankUpAnswer answer = request();

		assertFalse(answer.isFromABotWithoutRankUpRequests());
		assertFalse(answer.isSent());
		assertEquals(starting, answer.getMessage());
	}

	@Test
	public void aGatewayErrorPageInFrontOfTheBotIsSaidAsUnreachableInsteadOfOpeningTheRankUpChannel() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(502).setBody("<html><body>502 Bad Gateway</body></html>"));

		RankUpAnswer answer = request();

		assertFalse(answer.isFromABotWithoutRankUpRequests());
		assertEquals("The clan bot could not be reached, try again later.", answer.getMessage());
	}

	@Test
	public void aTokenTheBotDoesNotAcceptBringsTheBotsAdviceForTheChat() throws Exception
	{
		String advice = "Token not accepted. Run /plugin token in Discord and paste the new token into the plugin settings.";
		server.enqueue(new MockResponse().setResponseCode(401).setBody("{\"status\":\"error\",\"message\":\"" + advice + "\"}"));

		assertEquals(advice, request().getMessage());
	}

	@Test
	public void aBotThatCannotBeReachedIsSaidInTheChat() throws Exception
	{
		server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START));

		RankUpAnswer answer = request();

		assertFalse(answer.isFromABotWithoutRankUpRequests());
		assertEquals("The clan bot could not be reached, try again later.", answer.getMessage());
	}

	@Test
	public void aBotThatDoesNotAnswerInTimeIsSaidAsSlowInsteadOfUnreachable() throws Exception
	{
		server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));

		RankUpAnswer answer = new RankUpClient(new OkHttpClient(), new Gson(), 200).request(target()).get(5, TimeUnit.SECONDS);

		assertTrue(answer.isTimedOut());
		assertFalse(answer.isSent());
		assertEquals("The clan bot is slow to answer, the panel shows if your rank-up request went through.", answer.getMessage());
	}

	@Test
	public void aBotThatRefusesTheConnectionIsStillSaidAsUnreachable() throws Exception
	{
		BotTarget nobodyListening = new BotTarget("http://localhost:1/api/v1/posts", TOKEN);

		RankUpAnswer answer = client.request(nobodyListening).get(5, TimeUnit.SECONDS);

		assertFalse(answer.isTimedOut());
		assertEquals("The clan bot could not be reached, try again later.", answer.getMessage());
	}

	@Test
	public void aBotThatCannotBeConnectedToInTimeIsSaidAsUnreachableInsteadOfSlow() throws Exception
	{
		OkHttpClient connectTimingOut = new OkHttpClient.Builder()
			.addInterceptor(chain ->
			{
				throw new SocketTimeoutException("connect timed out");
			})
			.build();

		RankUpAnswer answer = new RankUpClient(connectTimingOut, new Gson()).request(target()).get(5, TimeUnit.SECONDS);

		assertFalse(answer.isTimedOut());
		assertEquals("The clan bot could not be reached, try again later.", answer.getMessage());
	}

	@Test
	public void theRankUpRequestWaitsAsLongForTheBotAsThePanelDoes() throws Exception
	{
		assertEquals(30_000, client.readTimeoutMillis());
	}

	@Test
	public void anAnswerThatCannotBeReadIsSaidInTheChat() throws Exception
	{
		server.enqueue(new MockResponse().setBody("not json"));

		assertEquals("The clan bot could not be reached, try again later.", request().getMessage());
	}

	private RankUpAnswer request() throws Exception
	{
		return client.request(target()).get(5, TimeUnit.SECONDS);
	}

	private BotTarget target()
	{
		return new BotTarget("http://localhost:" + server.getPort() + "/api/v1/posts", TOKEN);
	}
}
