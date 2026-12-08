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
 * Asks the bot which events collect buy-ins right now and which have payouts to make. A bot from before payouts
 * names neither payout events nor events to pass buy-ins on for, which reads as none. A bot from before buy-ins
 * answers 404 and gives an empty answer. A bot that cannot be reached, answers with any other error or with
 * something unreadable fails the future with {@link EventsNotAnswered} or the connection's own failure, so a
 * qualifying trade is kept for a later try rather than read as made while no event was open. Neither is the same as
 * a bot saying that no event is open: a trade kept from earlier must not be dismissed as "no buy-in" only because
 * the bot was away. The token is never logged.
 */
@Slf4j
@Singleton
public class BuyInEventsClient
{
	private static final String EVENTS_SEGMENT = "buy-in-events";
	private static final int HTTP_UNAUTHORIZED = 401;
	private static final int HTTP_NOT_FOUND = 404;
	private static final int HTTP_TOO_MANY_REQUESTS = 429;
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
			result.completeExceptionally(new IOException("The buy-in events request could not be built"));
			return result;
		}
		httpClient.newCall(request.get()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("The clan bot could not be reached for the buy-in events", e);
				result.completeExceptionally(e);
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
					result.completeExceptionally(unreadable);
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
		if (response.code() == HTTP_NOT_FOUND)
		{
			log.debug("The clan bot answered 404 to the buy-in events, so it is from before buy-ins");
			return Optional.empty();
		}
		if (!isAnswerWithBody(response))
		{
			log.debug("The clan bot answered {} to the buy-in events", response.code());
			throw new EventsNotAnswered(whyNotAnswered(response.code()));
		}
		Reply reply = gson.fromJson(response.peekBody(MAX_BODY_BYTES).string(), Reply.class);
		if (reply == null)
		{
			throw new IOException("No buy-in events in the answer");
		}
		return Optional.of(reply.openEvents());
	}

	private static EventsNotAnswered.Why whyNotAnswered(int code)
	{
		switch (code)
		{
			case HTTP_UNAUTHORIZED:
				return EventsNotAnswered.Why.TOKEN_REFUSED;
			case HTTP_TOO_MANY_REQUESTS:
				return EventsNotAnswered.Why.BUSY;
			default:
				return EventsNotAnswered.Why.UNREACHABLE;
		}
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
