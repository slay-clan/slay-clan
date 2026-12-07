package com.slayclan.panel;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.slayclan.discord.BotTarget;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Sends the member's own rank-up request to the clan bot with the member's token, only when they press the button
 * in the side panel. Every request ends in an answer for the game chat, whatever goes wrong. The token is never
 * logged.
 */
@Slf4j
@Singleton
public class RankUpClient
{
	private static final String RANKUP_SEGMENT = "rankup";
	private static final int NOT_FOUND = 404;
	// The bot's answer is one sentence; anything bigger is a wrong address
	private static final long MAX_BODY_BYTES = 10_000;
	private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

	private final OkHttpClient httpClient;
	private final Gson gson;

	@Inject
	public RankUpClient(OkHttpClient httpClient, Gson gson)
	{
		// Redirects are not followed, since the token may only go to the address the member set
		this.httpClient = httpClient.newBuilder().followRedirects(false).followSslRedirects(false).build();
		this.gson = gson;
	}

	public CompletableFuture<RankUpAnswer> request(BotTarget target)
	{
		CompletableFuture<RankUpAnswer> result = new CompletableFuture<>();
		Optional<Request> request = requestFor(target);
		if (request.isEmpty())
		{
			result.complete(RankUpAnswer.UNREACHABLE);
			return result;
		}
		httpClient.newCall(request.get()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("The clan bot could not be reached for the rank-up request", e);
				result.complete(RankUpAnswer.UNREACHABLE);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (response)
				{
					result.complete(read(response));
				}
				catch (IOException | RuntimeException unreadable)
				{
					log.debug("The clan bot's answer to the rank-up request could not be read ({})", unreadable.getClass().getSimpleName());
					result.complete(RankUpAnswer.UNREACHABLE);
				}
			}
		});
		return result;
	}

	private static Optional<Request> requestFor(BotTarget target)
	{
		Optional<HttpUrl> url = PanelUrl.beside(target.getBotUrl(), RANKUP_SEGMENT);
		if (url.isEmpty())
		{
			return Optional.empty();
		}
		try
		{
			return Optional.of(new Request.Builder()
				.url(url.get())
				.header("Authorization", "Bearer " + target.getToken())
				.post(RequestBody.create(JSON, "{}"))
				.build());
		}
		catch (IllegalArgumentException headerRefused)
		{
			// OkHttp's message quotes the whole header, token included
			log.debug("The rank-up request was not sent: the clan token has a character a header cannot carry");
			return Optional.empty();
		}
	}

	private RankUpAnswer read(Response response) throws IOException
	{
		log.debug("The clan bot answered {} to the rank-up request", response.code());
		if (response.code() == NOT_FOUND)
		{
			return RankUpAnswer.WITHOUT_RANK_UP_REQUESTS;
		}
		return replyOf(response).map(Reply::answer).orElse(RankUpAnswer.UNREACHABLE);
	}

	private Optional<Reply> replyOf(Response response) throws IOException
	{
		if (response.body() == null)
		{
			return Optional.empty();
		}
		try
		{
			Reply reply = gson.fromJson(response.peekBody(MAX_BODY_BYTES).string(), Reply.class);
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
