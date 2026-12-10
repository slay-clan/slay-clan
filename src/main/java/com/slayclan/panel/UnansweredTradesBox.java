package com.slayclan.panel;

import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JPanel;

final class UnansweredTradesBox
{
	private UnansweredTradesBox()
	{
	}

	static JPanel of(WaitingTrades waiting, Consumer<UnansweredTrade> answer)
	{
		JPanel box = PanelParts.readyBox();
		box.add(PanelParts.cutToFit(PanelParts.bold("Was this a buy-in?"), PanelParts.BOX_TEXT_WIDTH));
		for (UnansweredTrade trade : waiting.getTrades())
		{
			String gave = trade.getTrade().getTrade().gaveYou();
			JButton answerButton = PanelParts.textButton("Answer", PanelColors.ACCENT, () -> answer.accept(trade));
			int roomForText = PanelParts.BOX_TEXT_WIDTH - answerButton.getPreferredSize().width - PanelParts.ROW_GAP;
			box.add(PanelParts.row(null, PanelParts.cutToFit(PanelParts.label(gave, PanelColors.TEXT, PanelParts.bodyFont()), roomForText), answerButton));
		}
		if (waiting.getNotice() != null)
		{
			box.add(PanelParts.wrapped(waiting.getNotice(), PanelColors.NEEDS_RED, PanelParts.BOX_TEXT_WIDTH));
		}
		return box;
	}
}
