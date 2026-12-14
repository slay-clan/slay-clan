package com.slayclan.panel;

import com.slayclan.discord.BotTarget;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Asks an address beside the member's Clan bot URL with the member's clan token. Redirects are never followed, since
 * the token may only go to the address the member set, and the token is never logged. Every failure, from a request
 * that cannot be built to an answer the reader cannot read, fails the future.
 */
@Slf4j
public class BesideTheBot
{
	public interface Reader<T>
	{
		T read(Response response) throws IOException;
	}

	@Value
	public static class Ask
	{
		String segment;
		Consumer<Request.Builder> verbAndBody;
		/** Names the request in the debug log, such as "the rank-up request". */
		String what;
	}

	private final OkHttpClient httpClient;

	public BesideTheBot(OkHttpClient httpClient)
	{
		this.httpClient = httpClient.newBuilder().followRedirects(false).followSslRedirects(false).build();
	}

	int readTimeoutMillis()
	{
		return httpClient.readTimeoutMillis();
	}

	public <T> CompletableFuture<T> ask(BotTarget target, Ask ask, Reader<T> reader)
	{
		String what = ask.getWhat();
		CompletableFuture<T> result = new CompletableFuture<>();
		Optional<Request> request = requestFor(target, ask);
		if (request.isEmpty())
		{
			result.completeExceptionally(new IOException("The request for " + what + " could not be built"));
			return result;
		}
		httpClient.newCall(request.get()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("The clan bot could not be reached for {}", what, e);
				result.completeExceptionally(e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (response)
				{
					log.debug("The clan bot answered {} to {}", response.code(), what);
					result.complete(reader.read(response));
				}
				catch (IOException | RuntimeException unreadable)
				{
					log.debug("The clan bot's answer to {} could not be read ({})", what, unreadable.getClass().getSimpleName());
					result.completeExceptionally(unreadable);
				}
			}
		});
		return result;
	}

	public static String body(Response response, long maxBytes) throws IOException
	{
		if (response.body() == null)
		{
			throw new IOException("The answer has no body");
		}
		return response.peekBody(maxBytes).string();
	}

	private static Optional<Request> requestFor(BotTarget target, Ask ask)
	{
		Optional<HttpUrl> url = PanelUrl.beside(target.getBotUrl(), ask.getSegment());
		if (url.isEmpty())
		{
			return Optional.empty();
		}
		try
		{
			Request.Builder request = new Request.Builder().url(url.get()).header("Authorization", "Bearer " + target.getToken());
			ask.getVerbAndBody().accept(request);
			return Optional.of(request.build());
		}
		catch (IllegalArgumentException headerRefused)
		{
			// OkHttp's message quotes the whole header, token included
			log.debug("{} was not sent: the clan token has a character a header cannot carry", ask.getWhat());
			return Optional.empty();
		}
	}
}
