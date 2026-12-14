package com.slayclan.panel;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum ChipLook
{
	PLAIN(PanelColors.TEXT, PanelColors.LINE, PanelColors.BOX),
	SELECTED(PanelColors.RANK_GOLD, PanelColors.ACCENT, PanelColors.ACCENT_SOFT),
	LINK(PanelColors.TEXT, PanelColors.LINE, PanelColors.LINK_FILL),
	LINK_IN_THE_READY_BOX(PanelColors.TEXT, PanelColors.READY_EDGE, PanelColors.LINK_FILL);

	private final Color text;
	private final Color outline;
	private final Color fill;
}
