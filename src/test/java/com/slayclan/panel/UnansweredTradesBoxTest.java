package com.slayclan.panel;

import com.slayclan.activity.Account;
import com.slayclan.buyin.BuyInChoices;
import com.slayclan.buyin.BuyInEvent;
import com.slayclan.buyin.BuyInTrade;
import com.slayclan.buyin.CompletedTrade;
import com.slayclan.buyin.UnansweredTrade;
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
		JPanel box = UnansweredTradesBox.of(List.of(tradeFrom("<html><u>Muse")), trade ->
		{
		});

		assertEquals(Boolean.TRUE, labelSaying(box, "<html><u>Muse gave you 100m").getClientProperty("html.disable"));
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
		BuyInTrade trade = new BuyInTrade(new CompletedTrade(partner, 100_000_000), false, new Account("Xalchs", 7L), null);
		return new UnansweredTrade(trade, BuyInChoices.of(partner, false, List.of(new BuyInEvent("100", "Sweatfest"))), Instant.EPOCH);
	}
}
