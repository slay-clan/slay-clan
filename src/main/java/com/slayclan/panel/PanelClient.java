package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okio.Buffer;
import okio.BufferedSource;

/**
 * Asks the clan bot for the member's own numbers with the member's token. Every request ends in an outcome,
 * whatever goes wrong, since the panel waits for it. Nothing here is worth more than a debug line: the panel
 * shows what went wrong, and it asks again by itself. The token is never logged.
 */
@Slf4j
@Singleton
public class PanelClient
{
	// A real answer is a few kB; anything bigger is a wrong address or a hostile host
	static final long MAX_BODY_BYTES = 1_000_000;
	private static final int UNAUTHORIZED = 401;
	private static final int NOT_FOUND = 404;
	// The bot bounds its first read of the clan sheet after a start at 25 seconds, so its answer comes before this
	private static final int ANSWER_TIMEOUT_SECONDS = 30;
	// The read timeout only bounds the gap between bytes, so a host that trickles its answer needs this too
	private static final long WHOLE_ANSWER_TIMEOUT_MILLIS = 60_000;

	private final OkHttpClient httpClient;
	private final Function<String, PanelFetch> parser;

	@Inject
	public PanelClient(OkHttpClient httpClient, Gson gson)
	{
		this(httpClient, new PanelReplyParser(gson)::parse);
	}

	PanelClient(OkHttpClient httpClient, Function<String, PanelFetch> parser)
	{
		this(httpClient, parser, WHOLE_ANSWER_TIMEOUT_MILLIS);
	}

	PanelClient(OkHttpClient httpClient, Function<String, PanelFetch> parser, long wholeAnswerTimeoutMillis)
	{
		// Redirects are not followed, since the token may only go to the address the member set
		this.httpClient = httpClient.newBuilder()
			.followRedirects(false)
			.followSslRedirects(false)
			.readTimeout(ANSWER_TIMEOUT_SECONDS, TimeUnit.SECONDS)
			.callTimeout(wholeAnswerTimeoutMillis, TimeUnit.MILLISECONDS)
			.build();
		this.parser = parser;
	}

	/** Lets the bot answer from its last read of the clan sheet, which is at most a minute old. */
	public CompletableFuture<PanelFetch> fetch(BotTarget target)
	{
		return fetch(target, false);
	}

	/** For a Refresh the member pressed: the bot reads the clan sheet anew before it answers. */
	public CompletableFuture<PanelFetch> fetchFresh(BotTarget target)
	{
		return fetch(target, true);
	}

	private CompletableFuture<PanelFetch> fetch(BotTarget target, boolean fresh)
	{
		CompletableFuture<PanelFetch> result = new CompletableFuture<>();
		Optional<HttpUrl> url = PanelUrl.of(target.getBotUrl()).map(panel -> fresh ? panel.newBuilder().addQueryParameter("fresh", "1").build() : panel);
		if (url.isEmpty())
		{
			result.complete(PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE));
			return result;
		}
		Request built;
		try
		{
			built = new Request.Builder()
				.url(url.get())
				.header("Authorization", "Bearer " + target.getToken())
				.get()
				.build();
		}
		catch (IllegalArgumentException headerRefused)
		{
			// OkHttp's message quotes the whole header, token included, so the exception is neither logged nor passed on
			log.debug("The side panel request was not sent: the clan token has a character a header cannot carry");
			result.complete(PanelFetch.failed(PanelFetch.Outcome.TOKEN_REJECTED));
			return result;
		}
		Call request = httpClient.newCall(built);
		// Whoever gives up on the answer also takes the request off the wire
		result.whenComplete((fetch, failure) -> cancelIfGivenUp(request, result));
		request.enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("The clan bot could not be reached for the side panel", e);
				result.complete(PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE));
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (response)
				{
					result.complete(read(response));
				}
				catch (RuntimeException unreadable)
				{
					log.debug("The clan bot's answer to the side panel could not be read ({})", unreadable.getClass().getSimpleName());
					result.complete(PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE));
				}
			}
		});
		return result;
	}

	private static void cancelIfGivenUp(Call request, CompletableFuture<PanelFetch> result)
	{
		if (result.isCancelled())
		{
			request.cancel();
		}
	}

	private PanelFetch read(Response response)
	{
		if (response.isSuccessful())
		{
			return bodyOf(response).map(parser).orElse(PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE));
		}
		log.debug("The clan bot answered {} to the side panel", response.code());
		if (response.code() == NOT_FOUND)
		{
			return PanelFetch.failed(PanelFetch.Outcome.NOT_SUPPORTED);
		}
		if (response.code() == UNAUTHORIZED)
		{
			return PanelFetch.failed(PanelFetch.Outcome.TOKEN_REJECTED);
		}
		return PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE);
	}

	private static Optional<String> bodyOf(Response response)
	{
		if (response.body() == null)
		{
			return Optional.empty();
		}
		try
		{
			BufferedSource source = response.body().source();
			Buffer read = new Buffer();
			long total = 0;
			while (total <= MAX_BODY_BYTES)
			{
				long count = source.read(read, MAX_BODY_BYTES + 1 - total);
				if (count < 0)
				{
					return Optional.of(read.readUtf8());
				}
				total += count;
			}
			return Optional.empty();
		}
		catch (IOException e)
		{
			return Optional.empty();
		}
	}
}
