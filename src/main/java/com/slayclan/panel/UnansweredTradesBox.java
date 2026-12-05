package com.slayclan.panel;

import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.util.function.Consumer;
import javax.swing.JPanel;

final class UnansweredTradesBox
{
	private UnansweredTradesBox()
	{
	}

	static JPanel of(WaitingTrades waiting, Consumer<UnansweredTrade> answer)
	{
		JPanel box = PanelParts.readyBox();
		box.add(PanelParts.bold("Was this a buy-in?"));
		for (UnansweredTrade trade : waiting.getTrades())
		{
			String gave = trade.getTrade().getTrade().gaveYou();
			box.add(PanelParts.row(null, PanelParts.label(gave, PanelColors.TEXT, PanelParts.bodyFont()),
				PanelParts.textButton("Answer", PanelColors.ACCENT, () -> answer.accept(trade))));
		}
		if (waiting.getNotice() != null)
		{
			box.add(PanelParts.wrapped(waiting.getNotice(), PanelColors.NEEDS_RED, PanelParts.BOX_TEXT_WIDTH));
		}
		return box;
	}
}
