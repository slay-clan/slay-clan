package com.slayclan.panel;

import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class UnansweredTradesBoxTest
{
	@Test
	public void aTradePartnerWhoseNameLooksLikeHtmlIsShownAsPlainText()
	{
		JPanel box = UnansweredTradesBox.of(new WaitingTrades(List.of(tradeFrom("<html><u>Muse")), null), trade ->
		{
		});

		assertEquals(Boolean.TRUE, labelSaying(box, "<html><u>Muse gave you 100m").getClientProperty("html.disable"));
	}

	@Test
	public void theReasonAnAnswerWasNotSentIsShownWithTheWaitingTrades()
	{
		JPanel box = UnansweredTradesBox.of(new WaitingTrades(List.of(tradeFrom("Muse")), "Not sent: plugin turned off."), trade ->
		{
		});

		assertEquals(1, PanelTexts.of(box).stream().filter("Not sent: plugin turned off."::equals).count());
	}

	private static JLabel labelSaying(Container container, String text)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof JLabel && text.equals(((JLabel) child).getText()))
			{
				return (JLabel) child;
			}
			if (child instanceof Container)
			{
				JLabel found = labelSaying((Container) child, text);
				if (found != null)
				{
					return found;
				}
			}
		}
		return null;
	}

	private static UnansweredTrade tradeFrom(String partner)
	{
		BuyInTrade trade = new BuyInTrade(new CompletedTrade(partner, 100_000_000), false, new Account("Xalchs", 7L));
		return new UnansweredTrade(trade, Instant.EPOCH);
	}
}
