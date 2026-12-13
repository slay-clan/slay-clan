package com.slayclan.panel;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.slayclan.discord.BotTarget;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Sends the member's own rank-up request to the clan bot with the member's token, only when they press the button
 * in the side panel. Every request ends in an answer for the game chat, whatever goes wrong.
 */
@Singleton
public class RankUpClient
{
	private static final String RANKUP_SEGMENT = "rankup";
	private static final int NOT_FOUND = 404;
	private static final String CONNECT_TIMEOUT_MESSAGE = "connect timed out";
	// The bot's answer is one sentence; anything bigger is a wrong address
	private static final long MAX_BODY_BYTES = 10_000;
	private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
	private static final BesideTheBot.Ask RANKUP =
		new BesideTheBot.Ask(RANKUP_SEGMENT, request -> request.post(RequestBody.create(JSON, "{}")), "the rank-up request");

	private final BesideTheBot bot;
	private final Gson gson;

	@Inject
	public RankUpClient(OkHttpClient httpClient, Gson gson)
	{
		this(httpClient, gson, TimeUnit.SECONDS.toMillis(PanelClient.ANSWER_TIMEOUT_SECONDS));
	}

	RankUpClient(OkHttpClient httpClient, Gson gson, long readTimeoutMillis)
	{
		this.bot = new BesideTheBot(httpClient.newBuilder().readTimeout(readTimeoutMillis, TimeUnit.MILLISECONDS).build());
		this.gson = gson;
	}

	public CompletableFuture<RankUpAnswer> request(BotTarget target)
	{
		return bot.ask(target, RANKUP, this::read)
			.exceptionally(RankUpClient::answerToNoAnswer);
	}

	int readTimeoutMillis()
	{
		return bot.readTimeoutMillis();
	}

	// A read timeout means the request was sent and the bot may have taken it, unlike a bot that cannot be connected to
	private static RankUpAnswer answerToNoAnswer(Throwable notAnswered)
	{
		return isReadTimeout(notAnswered) ? RankUpAnswer.TIMED_OUT : RankUpAnswer.UNREACHABLE;
	}

	private static boolean isReadTimeout(Throwable notAnswered)
	{
		return notAnswered instanceof SocketTimeoutException && !CONNECT_TIMEOUT_MESSAGE.equals(notAnswered.getMessage());
	}

	private RankUpAnswer read(Response response) throws IOException
	{
		if (response.code() == NOT_FOUND)
		{
			return RankUpAnswer.WITHOUT_RANK_UP_REQUESTS;
		}
		return replyOf(response).map(Reply::answer).orElse(RankUpAnswer.UNREACHABLE);
	}

	private Optional<Reply> replyOf(Response response) throws IOException
	{
		try
		{
			Reply reply = gson.fromJson(BesideTheBot.body(response, MAX_BODY_BYTES), Reply.class);
			return Optional.ofNullable(reply).filter(Reply::hasAMessage);
		}
		catch (JsonParseException notJson)
		{
			return Optional.empty();
		}
	}

	private static final class Reply
	{
		private static final String SENT = "sent";

		private String status;
		private String message;

		boolean hasAMessage()
		{
			return message != null && !message.isBlank();
		}

		RankUpAnswer answer()
		{
			return SENT.equals(status) ? RankUpAnswer.sent(message) : RankUpAnswer.refused(message);
		}
	}
}
