package com.slayclan.buyin;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import com.slayclan.panel.PanelUrl;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Asks the bot which events collect buy-ins right now and which have payouts to make. A bot from before
 * payouts names neither payout events nor events to pass buy-ins on for, which reads as none. A bot that cannot be reached, answers with an error or
 * is from before buy-ins gives an empty answer, which is not the same as a bot saying that no event is open: a
 * trade kept from earlier must not be dismissed as "no buy-in" only because the bot was away. The token is
 * never logged.
 */
@Slf4j
@Singleton
public class BuyInEventsClient
{
	private static final String EVENTS_SEGMENT = "buy-in-events";
	// A few open events are a few hundred bytes; anything bigger is a wrong address
	private static final long MAX_BODY_BYTES = 100_000;

	private final OkHttpClient httpClient;
	private final Gson gson;

	@Inject
	public BuyInEventsClient(OkHttpClient httpClient, Gson gson)
	{
		// Redirects are not followed, since the token may only go to the address the member set
		this.httpClient = httpClient.newBuilder().followRedirects(false).followSslRedirects(false).build();
		this.gson = gson;
	}

	public CompletableFuture<Optional<OpenEvents>> openEvents(BotTarget target)
	{
		CompletableFuture<Optional<OpenEvents>> result = new CompletableFuture<>();
		Optional<Request> request = requestFor(target);
		if (request.isEmpty())
		{
			result.complete(Optional.empty());
			return result;
		}
		httpClient.newCall(request.get()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("The clan bot could not be reached for the buy-in events", e);
				result.complete(Optional.empty());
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
					log.debug("The clan bot's buy-in events could not be read ({})", unreadable.getClass().getSimpleName());
					result.complete(Optional.empty());
				}
			}
		});
		return result;
	}

	private static Optional<Request> requestFor(BotTarget target)
	{
		Optional<HttpUrl> url = PanelUrl.beside(target.getBotUrl(), EVENTS_SEGMENT);
		if (url.isEmpty())
		{
			return Optional.empty();
		}
		try
		{
			return Optional.of(new Request.Builder().url(url.get()).header("Authorization", "Bearer " + target.getToken()).get().build());
		}
		catch (IllegalArgumentException headerRefused)
		{
			// OkHttp's message quotes the whole header, token included
			log.debug("The buy-in events request was not sent: the clan token has a character a header cannot carry");
			return Optional.empty();
		}
	}

	private Optional<OpenEvents> read(Response response) throws IOException
	{
		if (!isAnswerWithBody(response))
		{
			log.debug("The clan bot answered {} to the buy-in events", response.code());
			return Optional.empty();
		}
		Reply reply = gson.fromJson(response.peekBody(MAX_BODY_BYTES).string(), Reply.class);
		return Optional.ofNullable(reply).map(Reply::openEvents);
	}

	private static boolean isAnswerWithBody(Response response)
	{
		return response.isSuccessful() && response.body() != null;
	}

	private static final class Reply
	{
		private List<Event> events;
		private List<Event> payoutEvents;
		private List<Event> passOnEvents;

		private OpenEvents openEvents()
		{
			return new OpenEvents(usable(events), usable(payoutEvents), usable(passOnEvents));
		}

		private static List<BuyInEvent> usable(List<Event> events)
		{
			List<BuyInEvent> usable = new ArrayList<>();
			if (events != null)
			{
				events.stream().filter(Objects::nonNull).filter(Event::isUsable).forEach(event -> usable.add(new BuyInEvent(event.id, event.title)));
			}
			return List.copyOf(usable);
		}
	}

	private static final class Event
	{
		private String id;
		private String title;

		private boolean isUsable()
		{
			return !isBlank(id) && !isBlank(title);
		}

		private static boolean isBlank(String text)
		{
			return text == null || text.isBlank();
		}
	}
}
