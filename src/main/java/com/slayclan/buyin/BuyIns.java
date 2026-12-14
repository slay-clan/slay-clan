package com.slayclan.buyin;

import com.slayclan.discord.BotReply;
import com.slayclan.discord.BotTarget;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;

/**
 * Asks after a qualifying trade which event it paid into, and sends the answer. A question closed without an
 * answer stays in the side panel, also after a restart, so a trade made mid-fight can be answered later. So does a
 * trade made while the bot could not be reached, and an answer that could not be sent or that the bot refused:
 * the trade only leaves once the bot has the buy-in or the member says it was none. Whether and where posts may
 * go is read when the answer is given, never when the trade was made. Gp the member gave away is asked about in
 * the same way, as a payout. Only the trades of the account logged in are shown, asked about and counted; the
 * other accounts' trades stay stored until their account logs in, in this client or another. The list of
 * unanswered trades is only touched on the Swing thread.
 */
@Singleton
public class BuyIns
{
	private final Function<BotTarget, CompletableFuture<Optional<OpenEvents>>> openEvents;
	private final BuyInAsker asker;
	private final Executor ui;
	private final TradeMemory memory;
	private static final String STAYS = ". The trade stays here until you answer again.";
	private static final String UNREACHABLE = "the clan bot could not be reached";
	private static final String NOT_TAKEN = "the clan bot did not take it";

	private final List<UnansweredTrade> unanswered = new ArrayList<>();
	// Answered and sent, but the bot has not said yet whether it took the buy-in
	private final Set<UnansweredTrade> onItsWay = new HashSet<>();
	private String notice;
	private UnansweredTrade noticeAbout;
	private OptionalLong playing = OptionalLong.empty();
	private BuyInPosting posting;
	private Consumer<WaitingTrades> waitingChanged = trades ->
	{
	};
	private volatile Consumer<BuyInTrade> whenNoEventFits = trade ->
	{
	};
	private volatile LongSupplier clanCashHeld = () -> 0;
	private volatile Predicate<String> isOwnAccount = name -> false;
	private Runnable remindOfWaitingTrades = () ->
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

	/**
	 * @param then called on the Swing thread with gp given away that turned out to belong to no event: no payout list
	 *             was open, the gift was too small to keep while the bot could not list the events, or the member
	 *             answered that it was no payout
	 */
	public void whenNoEventFits(Consumer<BuyInTrade> then)
	{
		whenNoEventFits = then;
	}

	/** @param held the gp of clan cash the bot last said the member holds, read on the Swing thread */
	public void knowsClanCashHeld(LongSupplier held)
	{
		clanCashHeld = held;
	}

	/** @param isOwnAccount whether a name is the member's main or one of their alts, false for all until the bot has answered */
	public void knowsOwnAccounts(Predicate<String> isOwnAccount)
	{
		this.isOwnAccount = isOwnAccount;
	}

	/** @param remindOfWaitingTrades called on the Swing thread when a trade is left waiting without an open question */
	public void start(BuyInPosting posting, Consumer<WaitingTrades> waitingChanged, Runnable remindOfWaitingTrades)
	{
		this.posting = posting;
		this.waitingChanged = waitingChanged;
		this.remindOfWaitingTrades = remindOfWaitingTrades;
		running = true;
		ui.execute(() -> showTradesOf(OptionalLong.empty()));
	}

	/** Logging in again on the same account, such as after a world hop, changes nothing. */
	public void loggedIn(long accountHash)
	{
		ui.execute(() -> switchTo(OptionalLong.of(accountHash)));
	}

	public void loggedOut()
	{
		ui.execute(() -> switchTo(OptionalLong.empty()));
	}

	private void switchTo(OptionalLong account)
	{
		if (!switchesAccount(account))
		{
			return;
		}
		boolean leavesAnAccount = playing.isPresent();
		// Shown first, so the closed questions find their trades no longer shown and remind of nothing
		showTradesOf(account);
		if (leavesAnAccount)
		{
			asker.closeAll();
		}
		if (!unanswered.isEmpty())
		{
			remindOfWaitingTrades.run();
		}
	}

	private void showTradesOf(OptionalLong account)
	{
		playing = account;
		unanswered.clear();
		notice = null;
		noticeAbout = null;
		memory.restore().stream().filter(this::isOfPlayingAccount).forEach(unanswered::add);
		waitingChanged();
	}

	private boolean switchesAccount(OptionalLong account)
	{
		return running && !account.equals(playing);
	}

	private boolean isOfPlayingAccount(UnansweredTrade trade)
	{
		return playing.equals(OptionalLong.of(accountOf(trade)));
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
		openEvents.apply(target.get()).whenComplete((events, notReached) -> ui.execute(() -> eventsAnswered(unansweredTrade, events, notReached)));
	}

	/**
	 * The events are asked for again, since the ones open when the trade was made may have closed since. With
	 * none open the question still comes, so the member can say it was no buy-in or no payout. When the bot cannot
	 * say which are open no question comes: its only answer would be "no", which would throw a real buy-in away.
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
		openEvents.apply(target.get())
			.whenComplete((events, notReached) -> ui.execute(() -> askIfStillWaiting(trade, knownEvents(events, notReached), EventsNotAnswered.whyOf(notReached))));
	}

	private static Optional<OpenEvents> knownEvents(Optional<OpenEvents> events, Throwable notReached)
	{
		return notReached == null ? events : Optional.empty();
	}

	private void askIfStillWaiting(UnansweredTrade trade, Optional<OpenEvents> events, EventsNotAnswered.Why why)
	{
		if (!isStillWaiting(trade))
		{
			return;
		}
		if (events.isEmpty())
		{
			tell(trade, "The clan bot " + why.getSaid() + ", so it is not known which events " + whatIsOpenFor(trade) + STAYS);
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
		List<BuyInChoice> offered = BuyInChoices.withClanCash(trade.getTrade(), choices, clanCashHeld.getAsLong(), isOwnAccount);
		asker.ask(new BuyInQuestion(trade, offered), answer -> answered(trade, offered, answer));
	}

	private void eventsAnswered(UnansweredTrade trade, Optional<OpenEvents> events, Throwable notReached)
	{
		if (notReached != null)
		{
			keepUnasked(trade, EventsNotAnswered.whyOf(notReached));
			return;
		}
		eventsArrived(trade, events.orElse(OpenEvents.NONE));
	}

	private void eventsArrived(UnansweredTrade trade, OpenEvents events)
	{
		List<BuyInChoice> choices = BuyInChoices.of(trade.getTrade(), events);
		if (isWorthAsking(choices))
		{
			startsWaiting(trade);
			askIfShown(trade, choices);
		}
		else if (running)
		{
			whenNoEventFits.accept(trade.getTrade());
		}
	}

	private void askIfShown(UnansweredTrade trade, List<BuyInChoice> choices)
	{
		if (isStillWaiting(trade))
		{
			waitingChanged();
			ask(trade, choices);
		}
	}

	// Gp given away while no payout list is open is an ordinary trade, and so is gp received while nothing collects
	private boolean isWorthAsking(List<BuyInChoice> choices)
	{
		return running && !choices.isEmpty();
	}

	private void keepUnasked(UnansweredTrade trade, EventsNotAnswered.Why why)
	{
		if (isWorthKeepingUnasked(trade))
		{
			startsWaiting(trade);
			sayWhyUnaskedIfShown(trade, why);
		}
		else if (running)
		{
			whenNoEventFits.accept(trade.getTrade());
		}
	}

	private void sayWhyUnaskedIfShown(UnansweredTrade trade, EventsNotAnswered.Why why)
	{
		if (isStillWaiting(trade))
		{
			tell(trade, "The clan bot " + why.getSaid() + " after this trade, so nothing was asked. The trade stays here until you answer.");
			remindOfWaitingTrades.run();
		}
	}

	private boolean isWorthKeepingUnasked(UnansweredTrade trade)
	{
		return running && isBuyInSized(trade);
	}

	// Gp received only gets here from the buy-in minimum up. Gp given away has no minimum of its own, so without the
	// bot saying whether a payout list is open only gp given away of buy-in size is kept
	private boolean isBuyInSized(UnansweredTrade trade)
	{
		CompletedTrade made = trade.getTrade().getTrade();
		return !made.isGivenAway() || made.getGp() >= posting.buyInMinimum();
	}

	private void answered(UnansweredTrade trade, List<BuyInChoice> offered, BuyInAnswer answer)
	{
		if (isLeftForLater(trade, answer))
		{
			remindOfWaitingTrades.run();
			return;
		}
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
		if (goesOnToTheClanCashQuestion(trade, offered))
		{
			whenNoEventFits.accept(trade.getTrade());
		}
	}

	// A question that offered clan cash already had its answer to that
	private boolean goesOnToTheClanCashQuestion(UnansweredTrade trade, List<BuyInChoice> offered)
	{
		return running && trade.getTrade().getTrade().isGivenAway() && offered.stream().noneMatch(BuyInChoice::isClanCash);
	}

	private boolean isLeftForLater(UnansweredTrade trade, BuyInAnswer answer)
	{
		return answer.isClosed() && isOpenToAnAnswer(trade);
	}

	// The panel can open a second question for a trade that is still being asked about; only one answer counts
	private boolean changesNothing(UnansweredTrade trade, BuyInAnswer answer)
	{
		return answer.isClosed() || !isOpenToAnAnswer(trade);
	}

	private void leaves(UnansweredTrade trade)
	{
		stopsWaiting(trade);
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
		posting.send(target.get(), BuyInPosts.answer(trade, choice))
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
			changeKept(trade, kept -> kept.remove(trade));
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
		if (!unanswered.contains(trade))
		{
			return;
		}
		notice = text;
		noticeAbout = trade;
		waitingChanged();
	}

	private void startsWaiting(UnansweredTrade trade)
	{
		if (isOfPlayingAccount(trade))
		{
			unanswered.add(trade);
		}
		changeKept(trade, kept ->
		{
			if (!kept.contains(trade))
			{
				kept.add(trade);
			}
		});
	}

	private void stopsWaiting(UnansweredTrade trade)
	{
		unanswered.remove(trade);
		changeKept(trade, kept -> kept.remove(trade));
	}

	// RuneLite never reloads what another client on the same profile wrote, such as an alt logged in beside the main,
	// so only the trade's own account is rewritten and the other accounts' trades are left as stored
	private void changeKept(UnansweredTrade trade, Consumer<List<UnansweredTrade>> change)
	{
		long account = accountOf(trade);
		List<UnansweredTrade> kept = memory.restore().stream()
			.filter(other -> accountOf(other) == account)
			.collect(Collectors.toCollection(ArrayList::new));
		change.accept(kept);
		memory.keep(account, kept);
	}

	private static long accountOf(UnansweredTrade trade)
	{
		return trade.getTrade().getAccount().getHash();
	}

	private void waitingChanged()
	{
		List<UnansweredTrade> trades = List.copyOf(unanswered);
		waitingChanged.accept(new WaitingTrades(trades, trades.isEmpty() ? null : notice));
	}
}
