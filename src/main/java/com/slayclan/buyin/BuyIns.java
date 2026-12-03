package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.BotTarget;
import com.slayclan.discord.PostPayload;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;

/**
 * Asks after a qualifying trade which event it paid into, and sends the answer. A question closed without an
 * answer stays in the side panel, also after a restart, so a trade made mid-fight can be answered later. The
 * list of unanswered trades is only touched on the Swing thread.
 */
@Singleton
public class BuyIns
{
	private final Function<BotTarget, CompletableFuture<List<BuyInEvent>>> openEvents;
	private final BuyInAsker asker;
	private final Executor ui;
	private final TradeMemory memory;
	private final List<UnansweredTrade> unanswered = new ArrayList<>();
	private BiConsumer<BotTarget, PostPayload> send = (target, payload) ->
	{
	};
	private Consumer<List<UnansweredTrade>> unansweredChanged = trades ->
	{
	};
	// Read on the client and OkHttp threads, so an answer arriving after shutdown asks nothing
	private volatile boolean running;

	@Inject
	BuyIns(BuyInEventsClient events, BuyInDialog dialog, UnansweredTradeStore memory)
	{
		this(events::openEvents, dialog, SwingUtilities::invokeLater, memory);
	}

	BuyIns(Function<BotTarget, CompletableFuture<List<BuyInEvent>>> openEvents, BuyInAsker asker, Executor ui, TradeMemory memory)
	{
		this.openEvents = openEvents;
		this.asker = asker;
		this.ui = ui;
		this.memory = memory;
	}

	/** {@code send} gets a null target for a trade kept from an earlier session. */
	public void start(BiConsumer<BotTarget, PostPayload> send, Consumer<List<UnansweredTrade>> unansweredChanged)
	{
		this.send = send;
		this.unansweredChanged = unansweredChanged;
		running = true;
		ui.execute(() ->
		{
			unanswered.clear();
			unanswered.addAll(memory.restore());
			unansweredChanged.accept(List.copyOf(unanswered));
		});
	}

	public void stop()
	{
		running = false;
		ui.execute(() ->
		{
			asker.closeAll();
			unanswered.clear();
			unansweredChanged.accept(List.of());
		});
	}

	public void tradeCompleted(BuyInTrade trade)
	{
		if (!running)
		{
			return;
		}
		openEvents.apply(trade.getTarget()).thenAccept(events -> ui.execute(() -> eventsArrived(trade, events)));
	}

	public void ask(UnansweredTrade trade)
	{
		asker.ask(trade, answer -> answered(trade, answer));
	}

	private void eventsArrived(BuyInTrade trade, List<BuyInEvent> events)
	{
		if (isWorthAsking(events))
		{
			remember(new UnansweredTrade(trade, BuyInChoices.of(trade.getTrade().getPartner(), trade.isPartnerHoldsBuyIns(), events), Instant.now()));
		}
	}

	private boolean isWorthAsking(List<BuyInEvent> events)
	{
		return running && !events.isEmpty();
	}

	private void remember(UnansweredTrade trade)
	{
		unanswered.add(trade);
		unansweredChanged();
		ask(trade);
	}

	private void answered(UnansweredTrade trade, BuyInAnswer answer)
	{
		if (answer.isClosed())
		{
			return;
		}
		// The panel can open a second question for a trade that is still being asked about; only one answer counts
		if (!unanswered.remove(trade))
		{
			return;
		}
		answer.chosen().ifPresent(choice -> send(trade.getTrade(), choice));
		unansweredChanged();
	}

	private void send(BuyInTrade trade, BuyInChoice choice)
	{
		Account account = trade.getAccount();
		PostPayload post = BuyInPosts.payload(account.getName(), trade.getTrade(), choice, Instant.now());
		send.accept(trade.getTarget(), account.stamp(post));
	}

	private void unansweredChanged()
	{
		List<UnansweredTrade> trades = List.copyOf(unanswered);
		memory.keep(trades);
		unansweredChanged.accept(trades);
	}
}
