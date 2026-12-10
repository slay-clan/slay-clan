package com.slayclan.panel;

import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;

// Bundled so BotSide keeps a short constructor
@Getter
@Singleton
public class BotClients
{
	private final PanelClient panel;
	private final RankUpClient rankUp;

	@Inject
	public BotClients(PanelClient panel, RankUpClient rankUp)
	{
		this.panel = panel;
		this.rankUp = rankUp;
	}
}
