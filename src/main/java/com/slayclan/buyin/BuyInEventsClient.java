package com.slayclan.buyin;

import com.google.gson.Gson;
import com.slayclan.discord.BotTarget;
import com.slayclan.panel.BesideTheBot;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Asks the bot which events collect buy-ins right now and which have payouts to make. A bot from before
 * payouts names neither payout events nor events to pass buy-ins on for, which reads as none. A bot that cannot be reached, answers with an error or
 * is from before buy-ins gives an empty answer, which is not the same as a bot saying that no event is open: a
 * trade kept from earlier must not be dismissed as "no buy-in" only because the bot was away.
 */
@Singleton
public class BuyInEventsClient
{
	private static final String EVENTS_SEGMENT = "buy-in-events";
	private static final BesideTheBot.Ask EVENTS = new BesideTheBot.Ask(EVENTS_SEGMENT, Request.Builder::get, "the buy-in events");
	// A few open events are a few hundred bytes; anything bigger is a wrong address
	private static final long MAX_BODY_BYTES = 100_000;

	private final BesideTheBot bot;
	private final Gson gson;

	@Inject
	public BuyInEventsClient(OkHttpClient httpClient, Gson gson)
	{
		this.bot = new BesideTheBot(httpClient);
		this.gson = gson;
	}

	public CompletableFuture<Optional<OpenEvents>> openEvents(BotTarget target)
	{
		return bot.ask(target, EVENTS, this::read)
			.exceptionally(notAnswered -> Optional.empty());
	}

	private Optional<OpenEvents> read(Response response) throws IOException
	{
		if (!response.isSuccessful())
		{
			return Optional.empty();
		}
		Reply reply = gson.fromJson(BesideTheBot.body(response, MAX_BODY_BYTES), Reply.class);
		return Optional.ofNullable(reply).map(Reply::openEvents);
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
