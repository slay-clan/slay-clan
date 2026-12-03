package com.slayclan.panel;

import com.slayclan.buyin.UnansweredTrade;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JPanel;

final class UnansweredTradesBox
{
	private UnansweredTradesBox()
	{
	}

	static JPanel of(List<UnansweredTrade> trades, Consumer<UnansweredTrade> answer)
	{
		JPanel box = PanelParts.readyBox();
		box.add(PanelParts.bold("Was this a buy-in?"));
		for (UnansweredTrade trade : trades)
		{
			String gave = trade.getTrade().getTrade().gaveYou();
			box.add(PanelParts.row(null, PanelParts.label(gave, PanelColors.TEXT, PanelParts.bodyFont()),
				PanelParts.textButton("Answer", PanelColors.ACCENT, () -> answer.accept(trade))));
		}
		return box;
	}
}
