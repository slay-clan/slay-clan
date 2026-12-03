package com.slayclan.panel;

import javax.swing.JButton;
import javax.swing.JPanel;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LinkChipsTest
{
	@Test
	public void wiseOldManAndSlayClanLinksShareOneLineInAnEventCard()
	{
		JButton wiseOldMan = PanelParts.linkChip("Wise Old Man", ChipLook.LINK, () -> { });
		JButton clanSite = PanelParts.linkChip("slayclan.net", ChipLook.LINK, () -> { });
		JPanel row = new JPanel(new WrappingRow(PanelParts.BOX_TEXT_WIDTH, 6, 6));
		row.add(wiseOldMan);
		row.add(clanSite);

		assertEquals(wiseOldMan.getPreferredSize().height, row.getPreferredSize().height);
	}

	@Test
	public void tierChipsKeepTheirNormalSizeText()
	{
		assertEquals(12, PanelParts.chip("Social", ChipLook.PLAIN, () -> { }).getFont().getSize());
	}
}
