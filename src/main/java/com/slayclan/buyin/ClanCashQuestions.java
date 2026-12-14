package com.slayclan.buyin;

import com.slayclan.discord.BotReply;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;

/**
 * Clan cash is gp staff keep for the clan between events. When a member who holds some gives gp to a clan member
 * and no buy-in or payout question comes of it, they are asked once whether it was clan cash. Only a yes is sent;
 * the question is never kept, so closing it sends nothing. The bot refuses the post from anyone without clan cash.
 * An answer that never reaches the bot is not kept either, so the chat says to add it by hand.
 */
@Slf4j
@Singleton
public class ClanCashQuestions
{
	static final String LOST = "Slay Clan: The clan cash answer did not reach the clan bot. Add it by hand with /clan-cash in Discord.";

	private final BuyInAsker asker;
	private final Executor ui;
	// Null while the plugin is off. Read on the client, Swing and OkHttp threads
	private volatile BuyInPosting posting;
	private volatile LongSupplier clanCashHeld = () -> 0;
	private volatile Predicate<String> isOwnAccount = name -> false;
	private volatile Consumer<String> warn = message ->
	{
	};

	@Inject
	ClanCashQuestions(BuyInDialog dialog)
	{
		this(dialog, SwingUtilities::invokeLater);
	}

	ClanCashQuestions(BuyInAsker asker, Executor ui)
	{
		this.asker = asker;
		this.ui = ui;
	}

	/**
	 * @param clanCashHeld the gp of clan cash the bot last said the member holds, read on any thread
	 * @param isOwnAccount whether a name is the member's main or one of their alts, read on any thread
	 * @param warn         says a line in the game chat, called on an HTTP thread
	 */
	public void start(BuyInPosting posting, LongSupplier clanCashHeld, Predicate<String> isOwnAccount,
		Consumer<String> warn)
	{
		this.isOwnAccount = isOwnAccount;
		this.warn = warn;
		this.clanCashHeld = clanCashHeld;
		this.posting = posting;
	}

	/** The open questions are closed by {@link BuyIns#stop()}, which shares the asker. */
	public void stop()
	{
		posting = null;
	}

	/** For a trade with a clan member that no buy-in or payout question is asked about. Called on any thread. */
	public void tradedOutsideAnyEvent(BuyInTrade trade)
	{
		if (BuyInCheck.asksAboutClanCash(trade.getTrade(), clanCashHeld.getAsLong(), isOwnAccount))
		{
			UnansweredTrade given = new UnansweredTrade(trade, Instant.now().truncatedTo(ChronoUnit.MILLIS));
			ui.execute(() -> askOnce(given));
		}
	}

	private void askOnce(UnansweredTrade given)
	{
		if (posting != null)
		{
			asker.ask(BuyInQuestion.aboutClanCash(given), answer -> answer.chosen().ifPresent(choice -> send(given, choice)));
		}
	}

	private void send(UnansweredTrade given, BuyInChoice choice)
	{
		BuyInPosting allowed = posting;
		if (allowed != null)
		{
			allowed.target().ifPresent(target -> allowed.send(target, BuyInPosts.clanCash(given, choice.getKind()))
				.whenComplete((reply, failure) -> warnIfLost(reply, failure)));
		}
	}

	private void warnIfLost(BotReply reply, Throwable failure)
	{
		if (neverReachedTheBot(reply, failure))
		{
			log.debug("A clan cash answer did not reach the clan bot", failure);
			warn.accept(LOST);
		}
	}

	private static boolean neverReachedTheBot(BotReply reply, Throwable failure)
	{
		return failure != null || reply == null || !reply.isDelivered();
	}
}
