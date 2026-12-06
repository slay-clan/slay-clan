package com.slayclan.buyin;

import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;

/**
 * Asks after a qualifying trade which event it paid into, and sends the answer. A question closed without an
 * answer stays in the side panel, also after a restart, so a trade made mid-fight can be answered later. So does
 * an answer that could not be sent or that the bot refused: the trade only leaves once the bot has the buy-in or
 * the member says it was none. Whether and where posts may go is read when the answer is given, never when the
 * trade was made. Gp the member gave away is asked about in the same way, as a payout. The list of unanswered trades is only touched on the Swing thread.
 */
@Singleton
public class BuyIns
{
	private final Function<BotTarget, CompletableFuture<Optional<OpenEvents>>> openEvents;
	private final BuyInAsker asker;
	private final Executor ui;
	private final TradeMemory memory;
	private static final String STAYS = ". The trade stays here until you answer again.";
	private static final String EVENTS_UNKNOWN = "The clan bot could not be reached, so it is not known which events ";
	private static final String UNREACHABLE = "the clan bot could not be reached";
	private static final String NOT_TAKEN = "the clan bot did not take it";

	private final List<UnansweredTrade> unanswered = new ArrayList<>();
	// Answered and sent, but the bot has not said yet whether it took the buy-in
	private final Set<UnansweredTrade> onItsWay = new HashSet<>();
	private String notice;
	private UnansweredTrade noticeAbout;
	private BuyInPosting posting;
	private Consumer<WaitingTrades> waitingChanged = trades ->
	{
	};
	// Read on the client and OkHttp threads, so an answer arriving after shutdown asks nothing
	private volatile boolean running;

	@Inject
	BuyIns(BuyInEventsClient events, BuyInDialog dialog, UnansweredTradeStore memory)
	{
		this(events::openEvents, dialog, SwingUtilities::invokeLater, memory);
	}

	BuyIns(Function<BotTarget, CompletableFuture<Optional<OpenEvents>>> openEvents, BuyInAsker asker, Executor ui, TradeMemory memory)
	{
		this.openEvents = openEvents;
		this.asker = asker;
		this.ui = ui;
		this.memory = memory;
	}

	public void start(BuyInPosting posting, Consumer<WaitingTrades> waitingChanged)
	{
		this.posting = posting;
		this.waitingChanged = waitingChanged;
		running = true;
		ui.execute(() ->
		{
			unanswered.clear();
			notice = null;
			unanswered.addAll(memory.restore());
			waitingChanged.accept(new WaitingTrades(List.copyOf(unanswered), null));
		});
	}

	public void stop()
	{
		running = false;
		ui.execute(() ->
		{
			asker.closeAll();
			unanswered.clear();
			notice = null;
			waitingChanged.accept(WaitingTrades.NONE);
		});
	}

	public void tradeCompleted(BuyInTrade trade)
	{
		Optional<BotTarget> target = running ? posting.target() : Optional.empty();
		if (target.isEmpty())
		{
			return;
		}
		UnansweredTrade unansweredTrade = new UnansweredTrade(trade, Instant.now().truncatedTo(ChronoUnit.MILLIS));
		openEvents.apply(target.get()).thenAccept(events -> ui.execute(() -> eventsArrived(unansweredTrade, events.orElse(OpenEvents.NONE))));
	}

	/**
	 * The events are asked for again, since the ones open when the trade was made may have closed since. With
	 * none open the question still comes, so the member can say it was no buy-in or no payout. When the bot cannot say which
	 * are open no question comes: its only answer would be "no", which would throw a real buy-in away.
	 */
	public void ask(UnansweredTrade trade)
	{
		if (onItsWay.contains(trade))
		{
			return;
		}
		Optional<BotTarget> target = posting.target();
		if (target.isEmpty())
		{
			notSent(trade, posting.whyNothingIsPosted());
			return;
		}
		openEvents.apply(target.get()).thenAccept(events -> ui.execute(() -> askIfStillWaiting(trade, events)));
	}

	private void askIfStillWaiting(UnansweredTrade trade, Optional<OpenEvents> events)
	{
		if (!isStillWaiting(trade))
		{
			return;
		}
		if (events.isEmpty())
		{
			tell(trade, EVENTS_UNKNOWN + whatIsOpenFor(trade) + STAYS);
			return;
		}
		ask(trade, BuyInChoices.of(trade.getTrade(), events.get()));
	}

	private static String whatIsOpenFor(UnansweredTrade trade)
	{
		return trade.getTrade().getTrade().isGivenAway() ? "have an open payout list" : "take buy-ins";
	}

	private boolean isStillWaiting(UnansweredTrade trade)
	{
		return running && unanswered.contains(trade);
	}

	private void ask(UnansweredTrade trade, List<BuyInChoice> choices)
	{
		asker.ask(new BuyInQuestion(trade, choices), answer -> answered(trade, answer));
	}

	private void eventsArrived(UnansweredTrade trade, OpenEvents events)
	{
		List<BuyInChoice> choices = BuyInChoices.of(trade.getTrade(), events);
		if (isWorthAsking(choices))
		{
			unanswered.add(trade);
			waitingChanged();
			ask(trade, choices);
		}
	}

	// Gp given away while no payout list is open is an ordinary trade, and so is gp received while nothing collects
	private boolean isWorthAsking(List<BuyInChoice> choices)
	{
		return running && !choices.isEmpty();
	}

	private void answered(UnansweredTrade trade, BuyInAnswer answer)
	{
		if (changesNothing(trade, answer))
		{
			return;
		}
		if (answer.chosen().isPresent())
		{
			send(trade, answer.chosen().get());
			return;
		}
		leaves(trade);
	}

	// The panel can open a second question for a trade that is still being asked about; only one answer counts
	private boolean changesNothing(UnansweredTrade trade, BuyInAnswer answer)
	{
		return answer.isClosed() || !isOpenToAnAnswer(trade);
	}

	private void leaves(UnansweredTrade trade)
	{
		unanswered.remove(trade);
		if (trade.equals(noticeAbout))
		{
			notice = null;
			noticeAbout = null;
		}
		waitingChanged();
	}

	private boolean isOpenToAnAnswer(UnansweredTrade trade)
	{
		return unanswered.contains(trade) && !onItsWay.contains(trade);
	}

	private void send(UnansweredTrade trade, BuyInChoice choice)
	{
		Optional<BotTarget> target = posting.target();
		if (target.isEmpty())
		{
			notSent(trade, posting.whyNothingIsPosted());
			return;
		}
		onItsWay.add(trade);
		posting.send(target.get(), BuyInPosts.payload(trade, choice))
			.whenComplete((reply, error) -> ui.execute(() -> botAnswered(trade, reply)));
	}

	// A buy-in the bot already has is answered as recorded too
	private void botAnswered(UnansweredTrade trade, BotReply reply)
	{
		onItsWay.remove(trade);
		if (!running)
		{
			forgetIfRecordedAfterTurningOff(trade, reply);
			return;
		}
		if (isRecorded(reply))
		{
			leaves(trade);
			return;
		}
		notSent(trade, whyNotTaken(reply));
	}

	private static String whyNotTaken(BotReply reply)
	{
		if (isRefusedWithWords(reply))
		{
			return withoutFullStop(reply.getMessage());
		}
		return couldNotBeReached(reply) ? UNREACHABLE : NOT_TAKEN;
	}

	private static boolean couldNotBeReached(BotReply reply)
	{
		return reply == null || reply.getBlocker() == BotReply.Blocker.UNREACHABLE;
	}

	private static String withoutFullStop(String sentence)
	{
		String trimmed = sentence.trim();
		return trimmed.endsWith(".") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
	}

	// The panel is empty while the plugin is off, so the trade is taken out of what the next start restores
	private void forgetIfRecordedAfterTurningOff(UnansweredTrade trade, BotReply reply)
	{
		if (isRecorded(reply))
		{
			List<UnansweredTrade> kept = new ArrayList<>(memory.restore());
			kept.remove(trade);
			memory.keep(kept);
		}
	}

	private static boolean isRecorded(BotReply reply)
	{
		return reply != null && reply.isRecorded();
	}

	private static boolean isRefusedWithWords(BotReply reply)
	{
		return reply != null && reply.isRefused() && reply.getMessage() != null;
	}

	private void notSent(UnansweredTrade trade, String why)
	{
		tell(trade, "Not sent: " + why + STAYS);
	}

	private void tell(UnansweredTrade trade, String text)
	{
		notice = text;
		noticeAbout = trade;
		waitingChanged();
	}

	private void waitingChanged()
	{
		List<UnansweredTrade> trades = List.copyOf(unanswered);
		memory.keep(trades);
		waitingChanged.accept(new WaitingTrades(trades, trades.isEmpty() ? null : notice));
	}
}
