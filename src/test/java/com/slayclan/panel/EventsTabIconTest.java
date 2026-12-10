package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.Optional;
import java.util.stream.Stream;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import org.junit.Test;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class EventsTabIconTest
{
	private static final String ROTM_WITH_NOTHING_RUNNING = "[{\"kind\":\"rotm\",\"running\":false,\"links\":{\"website\":null}}]";
	private static final String ROTM_PICTURE_SET = "{\"clanName\":\"SlayClan\",\"panel\":{\"eventIcons\":{\"rotm\":\"Raider\"}},\"tasks\":{}}";

	@Test
	public void anEventWithoutAClanTitlePictureStillShowsAnEventSignBesideItsName()
	{
		Icon sign = headerOf(shown(mock(RankIcons.class), MeTabs.NO_TASKS), "ROTM").getIcon();

		assertNotNull(sign);
		assertEquals(18, sign.getIconWidth());
		assertEquals(18, sign.getIconHeight());
	}

	@Test
	public void anEventWithAClanTitlePictureShowsThatPicture()
	{
		RankIcons icons = mock(RankIcons.class);
		Icon raider = new ImageIcon(new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB));
		when(icons.icon(eq("Raider"), anyInt())).thenReturn(raider);

		assertSame(raider, headerOf(shown(icons, ROTM_PICTURE_SET), "ROTM").getIcon());
	}

	private static EventsTab shown(RankIcons icons, String clanConfig)
	{
		EventsTab tab = new EventsTab(link -> { });
		tab.show(PanelView.of(MeTabs.sources(PanelJson.withEvents(ROTM_WITH_NOTHING_RUNNING)).clanConfig(MeTabs.clanConfig(clanConfig)).build()), icons);
		return tab;
	}

	private static JLabel headerOf(Container tab, String label)
	{
		return labels(tab).filter(found -> label.equals(found.getText())).findFirst()
			.orElseThrow(() -> new AssertionError("No " + label + " heading"));
	}

	private static Stream<JLabel> labels(Component component)
	{
		Stream<JLabel> self = Optional.of(component).filter(JLabel.class::isInstance).map(JLabel.class::cast).stream();
		if (!(component instanceof Container))
		{
			return self;
		}
		return Stream.concat(self, Stream.of(((Container) component).getComponents()).flatMap(EventsTabIconTest::labels));
	}
}
