package com.slayclan.discord;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

public class BotClientTest
{
	private static final String TOKEN = "sc_test-token";

	@Rule
	public final MockWebServer server = new MockWebServer();

	private final PostPayload task = new PostPayload("task", "0123456789abcdef", "Clanmate", null, "2026-10-10T18:00:00Z",
		Map.of("Task", "Clan Raid", "Tier", "Repeatable"), null, null);
	private final PostPayload clog = new PostPayload("clog", "0123456789abcdef", "Clanmate", null, "2026-10-10T18:00:00Z",
		Map.of("Item", "Vorki"), null, null);

	private final PostPayload pb = new PostPayload("pb", "0123456789abcdef", "Clanmate", null, "2026-10-10T18:00:00Z",
		Map.of("Boss", "Zulrah"), null, null);

	private ScheduledExecutorService executor;
	private BotClient client;

	@Before
	public void setUp()
	{
		executor = Executors.newSingleThreadScheduledExecutor();
		client = new BotClient(new OkHttpClient(), new Gson(), executor);
	}

	@After
	public void tearDown()
	{
		executor.shutdownNow();
	}

	@Test
	public void sendsThePostAndTheScreenshotAsMultipartWithTheToken() throws Exception
	{
		server.enqueue(recorded());

		BotReply reply = send(task, new byte[]{1, 2, 3});

		assertTrue(reply.isDelivered());
		RecordedRequest request = server.takeRequest();
		String body = request.getBody().readUtf8();
		assertEquals("POST", request.getMethod());
		assertEquals("Bearer " + TOKEN, request.getHeader("Authorization"));
		assertTrue(request.getHeader("Content-Type").startsWith("multipart/form-data"));
		assertTrue(body.contains("name=\"post\""));
		assertTrue(body.contains("\"kind\":\"task\""));
		assertTrue(body.contains("\"Task\":\"Clan Raid\""));
		assertTrue(body.contains("name=\"screenshot\"; filename=\"screenshot.png\""));
	}

	@Test
	public void sendsWithoutScreenshotPartWhenThereIsNone() throws Exception
	{
		server.enqueue(recorded());

		send(task, null);

		assertFalse(server.takeRequest().getBody().readUtf8().contains("filename="));
	}

	@Test
	public void passesTheBotsAnswerOnForTheChat() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"refused\",\"message\":\"Not recorded: already completed.\"}"));

		assertEquals("Not recorded: already completed.", send(task, null).getMessage());
	}

	@Test
	public void aPbWaitingForTheMembersAnswerInDiscordCountsAsRecordedAndAsksTheMemberToAct() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"awaiting\",\"message\":\"Personal best 1:00.00 at Zulrah: answer the bot's question in Discord to finish.\"}"));

		BotReply reply = send(pb, null);

		assertTrue(reply.isRecorded());
		assertTrue(reply.asksTheMemberToAct());
		assertEquals("Personal best 1:00.00 at Zulrah: answer the bot's question in Discord to finish.", reply.getMessage());
	}

	@Test
	public void aRecordedPbAsksNothingOfTheMember() throws Exception
	{
		server.enqueue(recorded());

		assertFalse(send(pb, null).asksTheMemberToAct());
	}

	@Test
	public void saysNothingAboutADuplicate() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"duplicate\",\"message\":\"Already recorded.\"}"));

		assertNull(send(task, null).getMessage());
	}

	@Test
	public void saysNothingAboutARecordedFeedPost() throws Exception
	{
		server.enqueue(recorded());

		assertNull(send(clog, null).getMessage());
	}

	@Test
	public void saysWhenAFeedPostWasRefused() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"refused\",\"message\":\"Not recorded: that account is not yours.\"}"));

		assertEquals("Not recorded: that account is not yours.", send(clog, null).getMessage());
	}

	@Test
	public void keepsThePostAndTellsTheMemberWhenTheTokenIsRejected() throws Exception
	{
		server.enqueue(json(401, "{\"status\":\"error\",\"message\":\"Token not accepted.\"}"));

		BotReply reply = send(task, null);

		assertFalse(reply.isDelivered());
		assertEquals(BotReply.Blocker.TOKEN_REJECTED, reply.getBlocker());
		assertTrue(reply.getMessage().contains("/plugin token"));
	}

	@Test
	public void keepsThePostAndPointsAtTheBotUrlWhenTheAddressFindsNoBot() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(404));

		BotReply reply = send(task, null);

		assertFalse(reply.isDelivered());
		assertEquals(BotReply.Blocker.WRONG_ADDRESS, reply.getBlocker());
		assertTrue(reply.getMessage().contains("Clan bot URL"));
	}

	@Test
	public void neverFollowsTheBotToAnotherAddress() throws Exception
	{
		MockWebServer elsewhere = new MockWebServer();
		elsewhere.start();
		try
		{
			server.enqueue(new MockResponse().setResponseCode(307).setHeader("Location", elsewhere.url("/stolen").toString()));

			BotReply reply = send(task, null);

			assertEquals(BotReply.Blocker.WRONG_ADDRESS, reply.getBlocker());
			assertEquals(0, elsewhere.getRequestCount());
		}
		finally
		{
			elsewhere.shutdown();
		}
	}

	@Test
	public void keepsThePostAndSaysTheBotCannotBeReachedWhenNothingAnswers() throws Exception
	{
		String address = localAddress();
		server.shutdown();

		BotReply reply = client.send(new BotTarget(address, TOKEN), task, null).get(5, TimeUnit.SECONDS);

		assertFalse(reply.isDelivered());
		assertEquals(BotReply.Blocker.UNREACHABLE, reply.getBlocker());
		assertEquals("The clan bot could not be reached. Your posts are kept and sent later.", reply.getMessage());
	}

	@Test
	public void sendsNothingToAnAddressThatIsNotSafeForTheToken() throws Exception
	{
		BotReply reply = client.send(new BotTarget("http://bot.example/api/v1/posts", TOKEN), task, null).get(5, TimeUnit.SECONDS);

		assertFalse(reply.isDelivered());
		assertEquals(BotReply.Blocker.WRONG_ADDRESS, reply.getBlocker());
		assertEquals(0, server.getRequestCount());
	}

	@Test
	public void dropsThePostAndSaysSoWhenTheScreenshotIsTooLarge() throws Exception
	{
		server.enqueue(json(413, "{\"status\":\"error\",\"message\":\"The post is too large.\"}"));

		BotReply reply = send(task, new byte[]{1, 2, 3});

		assertTrue(reply.isDelivered());
		assertTrue(reply.isRefused());
		assertTrue(reply.getMessage().contains("too large"));
		assertEquals(1, server.getRequestCount());
	}

	@Test
	public void retriesOnceAfterRateLimit() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "0"));
		server.enqueue(recorded());

		assertTrue(send(task, null).isDelivered());
		assertEquals(2, server.getRequestCount());
	}

	@Test
	public void givesUpAfterSecondRateLimit() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "0"));
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "0"));

		assertFalse(send(task, null).isDelivered());
		assertEquals(2, server.getRequestCount());
	}

	@Test
	public void cancelledRetryReportsFailureSoThePostIsKept() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "30"));

		CompletableFuture<BotReply> result = client.send(target(), task, null);
		server.takeRequest();
		long deadline = System.currentTimeMillis() + 5_000;
		while (client.pendingRetryCount() == 0 && System.currentTimeMillis() < deadline)
		{
			Thread.yield();
		}
		client.cancelRetries();

		assertFalse(result.get(5, TimeUnit.SECONDS).isDelivered());
		assertEquals(1, server.getRequestCount());
	}

	@Test
	public void reportsFailureOnServerErrorWithoutRetry() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(500));

		assertFalse(send(task, null).isDelivered());
		assertEquals(1, server.getRequestCount());
	}

	@Test
	public void aPostTheBotCannotReadIsNotKeptAndItsReasonIsSaidInChat() throws Exception
	{
		server.enqueue(json(400, "{\"status\":\"error\",\"message\":\"The nonce must be 16 hex characters.\"}"));

		BotReply reply = send(task, null);

		assertTrue(reply.isDelivered());
		assertEquals("The nonce must be 16 hex characters.", reply.getMessage());
	}

	@Test
	public void refusedAnswerCarriesTheBotsReason() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"refused\",\"message\":\"Clan task not recorded: you already have it approved.\",\"reason\":\"you already have it approved.\"}"));

		BotReply reply = send(task, null);

		assertTrue(reply.isRefused());
		assertEquals("you already have it approved.", reply.getReason());
	}

	@Test
	public void aStalledScreenshotUploadWaitsAMinuteBeforeItIsGivenUp() throws Exception
	{
		AtomicInteger uploadTimeout = new AtomicInteger();
		OkHttpClient watched = new OkHttpClient.Builder()
			.addInterceptor(chain ->
			{
				uploadTimeout.set(chain.writeTimeoutMillis());
				return chain.proceed(chain.request());
			})
			.build();
		client = new BotClient(watched, new Gson(), executor);
		server.enqueue(recorded());

		send(task, new byte[]{1, 2, 3});

		assertEquals(60_000, uploadTimeout.get());
	}

	@Test
	public void recordedAnswerCountsAsRecorded() throws Exception
	{
		server.enqueue(recorded());

		assertTrue(send(task, null).isRecorded());
	}

	@Test
	public void aKeptPostOfAKindThisVersionDoesNotKnowCountsAsRecordedWhenTheBotRecordsIt() throws Exception
	{
		PostPayload buyIn = new PostPayload("buy-in", "0123456789abcdef", "Clanmate", null, "2026-10-10T18:00:00Z",
			Map.of("Event", "Bingo"), null, null);
		server.enqueue(recorded());

		assertTrue(send(buyIn, null).isRecorded());
	}

	@Test
	public void aPbUnderTheBoardMinimumIsOneTheMemberDoesNotSeeByDefault() throws Exception
	{
		server.enqueue(recordedWithNote("Personal best 1:00.00 at Zulrah not sent to the board: under the minimum.", "under-minimum"));

		BotReply reply = send(pb, null);

		assertTrue(reply.isRecorded());
		assertTrue(reply.isPbTooSlowForTheBoard());
		assertEquals("Personal best 1:00.00 at Zulrah not sent to the board: under the minimum.", reply.getMessage());
	}

	@Test
	public void aPbNotFasterThanTheTeamsOwnTimeIsOneTheMemberDoesNotSeeByDefault() throws Exception
	{
		server.enqueue(recordedWithNote("Personal best 1:00.00 at Zulrah not sent to the board: not faster.", "not-faster"));

		assertTrue(send(pb, null).isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbOutsideTheTopThreeIsOneTheMemberDoesNotSeeByDefault() throws Exception
	{
		server.enqueue(recordedWithNote("Personal best 1:00.00 at Zulrah not sent to the board: not in your top three.", "outside-top-three"));

		assertTrue(send(pb, null).isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbStaffAlreadyRejectedIsOneTheMemberDoesNotSeeByDefault() throws Exception
	{
		server.enqueue(recordedWithNote("Personal best 1:00.00 at Zulrah not sent to the board: already rejected.", "already-rejected"));

		assertTrue(send(pb, null).isPbTooSlowForTheBoard());
	}

	@Test
	public void aClanTaskAnswerMarkedAlreadyRejectedStillShowsTheMemberWhy() throws Exception
	{
		server.enqueue(recordedWithNote("Clan task Any raid (Easy) not sent for review: already rejected.", "already-rejected"));

		assertFalse(send(task, null).isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbNotOnTheBoardStillShowsTheMemberWhy() throws Exception
	{
		server.enqueue(recordedWithNote("Personal best 1:00.00 at Obor not sent to the board: Obor is not on the PB board.", null));

		BotReply reply = send(pb, null);

		assertFalse(reply.isPbTooSlowForTheBoard());
		assertEquals("Personal best 1:00.00 at Obor not sent to the board: Obor is not on the PB board.", reply.getMessage());
	}

	@Test
	public void aPbNoteOfAKindThisPluginDoesNotKnowStillShowsTheMemberWhy() throws Exception
	{
		server.enqueue(recordedWithNote("Personal best 1:00.00 at Zulrah not sent to the board: something new.", "something-new"));

		assertFalse(send(pb, null).isPbTooSlowForTheBoard());
	}

	@Test
	public void aClanTaskAnswerMarkedUnderTheMinimumStillShowsTheMemberWhy() throws Exception
	{
		server.enqueue(recordedWithNote("Clan task Any raid (Easy) not sent for review: under the minimum.", "under-minimum"));

		assertFalse(send(task, null).isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbTheBotSentToStaffIsNeverHiddenFromTheMember() throws Exception
	{
		server.enqueue(recorded());

		BotReply reply = send(pb, null);

		assertTrue(reply.isRecorded());
		assertFalse(reply.isPbTooSlowForTheBoard());
	}

	@Test
	public void aPbTheBotSentToStaffCanBeKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(recorded());

		assertTrue(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aRefusalOfAPbCanBeKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"refused\",\"message\":\"Personal best not recorded: the screenshot is missing.\",\"reason\":\"the screenshot is missing.\"}"));

		assertTrue(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aPbTheBotRejectedWithAnErrorCanBeKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(json(400, "{\"status\":\"error\",\"message\":\"Personal best rejected.\"}"));

		assertTrue(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aPbWithATooLargeScreenshotIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(json(413, "{\"status\":\"error\",\"message\":\"The post is too large.\"}"));

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aClanTaskSentToStaffIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(recorded());

		assertFalse(send(task, null).isAnswerToPbPost());
	}

	@Test
	public void aClanTaskRefusalIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(json(200, "{\"status\":\"refused\",\"message\":\"Not recorded: already completed.\"}"));

		assertFalse(send(task, null).isAnswerToPbPost());
	}

	@Test
	public void aRejectedTokenOnAPbIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(401));

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aMissingClanBotPageOnAPbIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(404));

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aRedirectOnAPbIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(307).setHeader("Location", "https://elsewhere.example/stolen"));

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aBotErrorOnAPbIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(500));

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aPbThatStaysRateLimitedIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "0"));
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "0"));

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void aPbAnswerReceivedAfterARateLimitRetryCanStillBeKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "0"));
		server.enqueue(recorded());

		assertTrue(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void anUnreadableAnswerToAPbIsNeverKeptOutOfTheChatByThePbAnswersSetting() throws Exception
	{
		client = new BotClient(new OkHttpClient(), gsonThatFailsOnEveryAnswer(), executor);
		server.enqueue(recorded());

		assertFalse(send(pb, null).isAnswerToPbPost());
	}

	@Test
	public void anAnswerThePluginCannotHandleKeepsThePostForARetryInsteadOfWaitingForever() throws Exception
	{
		client = new BotClient(new OkHttpClient(), gsonThatFailsOnEveryAnswer(), executor);
		server.enqueue(recorded());

		BotReply reply = send(task, null);

		assertFalse(reply.isDelivered());
		assertNull(reply.getMessage());
	}

	private static Gson gsonThatFailsOnEveryAnswer()
	{
		return new GsonBuilder().registerTypeAdapterFactory(new TypeAdapterFactory()
		{
			@Override
			@SuppressWarnings("unchecked")
			public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type)
			{
				if (type.getRawType().getSimpleName().equals("Answer"))
				{
					return (TypeAdapter<T>) new TypeAdapter<Object>()
					{
						@Override
						public void write(JsonWriter out, Object value)
						{
							throw new UnsupportedOperationException();
						}

						@Override
						public Object read(JsonReader in)
						{
							throw new IllegalArgumentException("unexpected answer");
						}
					};
				}
				return null;
			}
		}).create();
	}

	private BotReply send(PostPayload payload, byte[] png) throws Exception
	{
		return client.send(target(), payload, png).get(5, TimeUnit.SECONDS);
	}

	private BotTarget target()
	{
		return new BotTarget(localAddress(), TOKEN);
	}

	// The test server names itself by the machine's host name, which the client rightly refuses for plain http
	private String localAddress()
	{
		return "http://localhost:" + server.getPort() + "/api/v1/posts";
	}

	private static MockResponse recordedWithNote(String message, String noteKind)
	{
		JsonObject answer = new JsonObject();
		answer.addProperty("status", "recorded");
		answer.addProperty("message", message);
		answer.addProperty("noteKind", noteKind);
		return json(200, answer.toString());
	}

	private static MockResponse recorded()
	{
		return json(200, "{\"status\":\"recorded\",\"message\":\"Recorded.\",\"warnings\":[]}");
	}

	private static MockResponse json(int code, String body)
	{
		return new MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body);
	}
}
