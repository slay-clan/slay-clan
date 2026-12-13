package com.slayclan.panel;

import java.awt.Color;
import net.runelite.client.ui.ColorScheme;

/**
 * Every colour of the panel, taken from the approved design. Where RuneLite's own scheme has the same value it
 * is used, so the panel follows the client there. The soft colours are see-through and must be painted over
 * what lies under them, never set as the background of an opaque component.
 */
final class PanelColors
{
	static final Color PANEL = ColorScheme.DARKER_GRAY_COLOR;
	static final Color BOX = ColorScheme.DARK_GRAY_COLOR;
	static final Color LINE = new Color(0x3A3A3A);
	static final Color TEXT = new Color(0xE6E2D8);
	static final Color MUTED = new Color(0x9A958A);
	static final Color MUTED_SOFT = new Color(0x229A958A, true);
	static final Color FAINT = new Color(0x6C685F);

	static final Color ACCENT = ColorScheme.BRAND_ORANGE;
	static final Color ACCENT_DEEP = new Color(0xA35D00);
	static final Color ACCENT_SOFT = new Color(0x26DC8A00, true);

	static final Color GOOD_GREEN = new Color(0x3FB37F);
	static final Color GOOD_DEEP = new Color(0x237A55);
	static final Color GOOD_SOFT = new Color(0x263FB37F, true);
	static final Color TICK_MARK = new Color(0x006622);
	static final Color READY_FILL = new Color(0x143FB37F, true);
	static final Color READY_EDGE = new Color(0x663FB37F, true);

	static final Color WAIT_YELLOW = new Color(0xE0B341);
	static final Color WAIT_SOFT = new Color(0x26E0B341, true);
	static final Color REVIEW_BLUE = new Color(0x8FB8FF);
	static final Color REVIEW_SOFT = new Color(0x268FB8FF, true);
	static final Color NEEDS_RED = new Color(0xF06A5F);
	static final Color NEEDS_SOFT = new Color(0x26F06A5F, true);

	static final Color RANK_GOLD = new Color(0xF0C96A);
	static final Color MEDAL_SILVER = new Color(0xC7CBD1);
	static final Color MEDAL_BRONZE = new Color(0xC98A5A);

	static final Color BAR_TRACK = new Color(0x111111);
	static final Color BAR_EDGE = new Color(0x000000);
	static final Color ROW_SHADE = new Color(0x22000000, true);
	static final Color DIVIDER = new Color(0x55000000, true);
	static final Color LINK_FILL = new Color(0x1A1A1A);
	static final Color INSET_FILL = BAR_TRACK;
	static final Color INSET_EDGE = BAR_EDGE;

	private PanelColors()
	{
	}
}
