package com.slayclan.buyin;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;

/**
 * Remembers what the second trade screen last showed, since by the time the game says the trade was accepted
 * that screen has already closed.
 */
public class TradeWatcher
{
	private static final String ACCEPTED_LINE = "Accepted trade.";
	private static final String TITLE_LEAD = "trading with:";
	private static final long GP_PER_PLATINUM_TOKEN = 1_000;
	// The accept line comes on the tick the screen closes; a little slack covers a late read of the screen
	private static final int TICKS_AFTER_CONFIRM_SCREEN = 2;

	private CompletedTrade shown;
	private int shownTick;

	/** {@code netGp} is the gp the player is about to receive less the gp they are about to give. */
	public void confirmScreenShown(String title, long netGp, int tick)
	{
		shown = CompletedTrade.ofNetGp(partnerIn(title), netGp);
		shownTick = tick;
	}

	public Optional<CompletedTrade> tradeAccepted(int tick)
	{
		CompletedTrade accepted = shown;
		shown = null;
		return isRightAfterTheConfirmScreen(accepted, tick) ? Optional.of(accepted) : Optional.empty();
	}

	private boolean isRightAfterTheConfirmScreen(CompletedTrade accepted, int tick)
	{
		return accepted != null && tick - shownTick <= TICKS_AFTER_CONFIRM_SCREEN;
	}

	public static long netGp(List<Item> theirOffer, List<Item> ownOffer)
	{
		return gpIn(theirOffer) - gpIn(ownOffer);
	}

	public static long gpIn(List<Item> offer)
	{
		long gp = 0;
		for (Item item : offer)
		{
			gp += gpOf(item);
		}
		return gp;
	}

	public static boolean isAcceptedLine(String message)
	{
		return ACCEPTED_LINE.equals(message);
	}

	private static long gpOf(Item item)
	{
		if (item.getId() == ItemID.COINS)
		{
			return item.getQuantity();
		}
		if (item.getId() == ItemID.PLATINUM)
		{
			return item.getQuantity() * GP_PER_PLATINUM_TOKEN;
		}
		return 0;
	}

	private static String partnerIn(String title)
	{
		String text = title.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]*>", "").replace('\u00A0', ' ').trim();
		int lead = text.toLowerCase(Locale.ROOT).indexOf(TITLE_LEAD);
		String name = lead >= 0 ? text.substring(lead + TITLE_LEAD.length()) : text.substring(text.lastIndexOf('\n') + 1);
		return name.trim();
	}
}
