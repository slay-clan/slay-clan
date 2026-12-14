package com.slayclan.panel;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum PillLook
{
	LIVE(PanelColors.GOOD_GREEN, PanelColors.GOOD_SOFT),
	QUIET(PanelColors.MUTED, PanelColors.MUTED_SOFT),
	WAIT(PanelColors.WAIT_YELLOW, PanelColors.WAIT_SOFT),
	REVIEW(PanelColors.REVIEW_BLUE, PanelColors.REVIEW_SOFT),
	NEEDS_YOU(PanelColors.NEEDS_RED, PanelColors.NEEDS_SOFT);

	private final Color text;
	private final Color fill;
}
