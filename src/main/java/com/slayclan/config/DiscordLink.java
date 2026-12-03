package com.slayclan.config;

import java.util.Optional;
import java.util.Set;
import okhttp3.HttpUrl;

public final class DiscordLink
{
	private static final int HTTPS_PORT = 443;
	private static final Set<String> DISCORD_HOSTS = Set.of("discord.com", "ptb.discord.com", "canary.discord.com");

	private DiscordLink()
	{
	}

	/** The link as checked, so what is opened is exactly what was checked; empty when it leads anywhere but Discord. */
	public static Optional<String> checked(String link)
	{
		HttpUrl parsed = link == null ? null : HttpUrl.parse(link);
		return leadsOnlyToDiscord(parsed) ? Optional.of(parsed.toString()) : Optional.empty();
	}

	static boolean leadsOnlyToDiscord(HttpUrl link)
	{
		return link != null && link.isHttps() && link.port() == HTTPS_PORT && DISCORD_HOSTS.contains(link.host())
			&& link.username().isEmpty() && link.password().isEmpty();
	}
}
