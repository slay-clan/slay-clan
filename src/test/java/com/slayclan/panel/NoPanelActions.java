package com.slayclan.panel;

final class NoPanelActions
{
	private NoPanelActions()
	{
	}

	static PanelActions none()
	{
		return PanelActions.builder()
			.refresh(() -> { })
			.opened(() -> { })
			.closed(() -> { })
			.openLink(url -> { })
			.askToRankUp(rankUp -> { })
			.hidesDoneTasks(() -> false)
			.rememberHidesDoneTasks(hides -> { })
			.build();
	}
}
