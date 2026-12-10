package com.slayclan.panel;

import com.slayclan.clan.ClanTitleIcons;
import com.slayclan.task.Names;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.SpriteManager;

/**
 * The game's own clan title pictures, by title name. The game's title list is read on the client thread and the
 * picture arrives later, so a picture is simply missing until it has loaded. Everything else runs on the Swing
 * thread.
 */
class RankIcons
{
	private final ClientThread clientThread;
	private final ClanTitleIcons titleIcons;
	private final SpriteManager spriteManager;
	private final Map<String, BufferedImage> loaded = new HashMap<>();
	private final Set<String> asked = new HashSet<>();

	RankIcons(ClientThread clientThread, ClanTitleIcons titleIcons, SpriteManager spriteManager)
	{
		this.clientThread = clientThread;
		this.titleIcons = titleIcons;
		this.spriteManager = spriteManager;
	}

	/** Null while the picture has not loaded, or when the game has no such title. */
	Icon icon(String titleName, int size)
	{
		BufferedImage image = titleName == null ? null : loaded.get(Names.normalize(titleName));
		return image == null ? null : new ImageIcon(pixelSharp(image, size));
	}

	void fetch(Collection<String> titleNames, Runnable whenOneLoaded)
	{
		for (String titleName : titleNames)
		{
			String key = Names.normalize(titleName);
			if (asked.add(key))
			{
				clientThread.invoke(() -> fetchOnClientThread(titleName, key, whenOneLoaded));
			}
		}
	}

	void clear()
	{
		loaded.clear();
		asked.clear();
	}

	private void fetchOnClientThread(String titleName, String key, Runnable whenOneLoaded)
	{
		OptionalInt sprite = titleIcons.spriteId(titleName);
		if (sprite.isEmpty())
		{
			// The title list may not have loaded yet, so the next drawing asks again
			SwingUtilities.invokeLater(() -> asked.remove(key));
			return;
		}
		spriteManager.getSpriteAsync(sprite.getAsInt(), 0, image -> SwingUtilities.invokeLater(() -> keep(key, image, whenOneLoaded)));
	}

	private void keep(String key, BufferedImage image, Runnable whenOneLoaded)
	{
		if (image != null)
		{
			loaded.put(key, image);
			whenOneLoaded.run();
		}
	}

	private static BufferedImage pixelSharp(BufferedImage image, int size)
	{
		if (image.getHeight() == size)
		{
			return image;
		}
		int width = PanelIcons.widthAtHeight(image, size);
		BufferedImage scaled = new BufferedImage(width, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = scaled.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.drawImage(image, 0, 0, width, size, null);
		graphics.dispose();
		return scaled;
	}
}
