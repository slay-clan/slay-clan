package com.slayclan.config;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.Value;

/**
 * The names the side panel has to recognise in what the bot sends. They live in the clan config so the clan can
 * rename them without a plugin release; a config from before they existed gets the names of that time.
 */
@Value
public class PanelSettings
{
	public static final PanelSettings DEFAULTS = new PanelSettings("Manual", List.of("unique", "none"), "", null, Map.of());

	/** The bot's point category for points staff award by hand. */
	String manualCategory;
	/** The bot's event kinds for competitions that are no recurring event; those go by their own title. */
	List<String> oneOffEventKinds;
	/** The Discord channel where members ask staff for a rank up, as members know it, such as "#request-to-rankup"; empty when the clan gave none. */
	String rankUpChannel;
	/** A link to that channel on Discord over https, or null when the clan gave none that can be trusted. */
	String rankUpUrl;
	/** In-game clan title names by the bot's event kind in lower case; they go before the clan rank named after the kind. */
	Map<String, String> eventIcons;

	public Optional<String> eventIconOf(String kind)
	{
		return Optional.ofNullable(kind).map(PanelSettings::kindKey).map(eventIcons::get);
	}

	public static String kindKey(String kind)
	{
		return kind.trim().toLowerCase(Locale.ROOT);
	}
}
