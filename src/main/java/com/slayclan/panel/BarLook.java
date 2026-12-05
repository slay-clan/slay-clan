package com.slayclan.panel;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The design's bars: the fill runs from the deep colour to the full one. */
@Getter
@RequiredArgsConstructor
enum BarLook
{
	ACCENT(PanelColors.ACCENT_DEEP, PanelColors.ACCENT, 10),
	GOOD(PanelColors.GOOD_DEEP, PanelColors.GOOD_GREEN, 10),
	GOOD_THIN(PanelColors.GOOD_DEEP, PanelColors.GOOD_GREEN, 6);

	private final Color from;
	private final Color to;
	private final int height;
}
