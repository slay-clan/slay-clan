package com.slayclan.panel;

import com.slayclan.config.SecretSafeUrl;
import java.util.regex.Pattern;
import lombok.Getter;

/**
 * Whether the panel may ask the bot, and what the member has to do first when it may not. Asking sends the
 * member's token and IP address to the clan's bot, so it needs the same consent as posting.
 */
public enum PanelSetup
{
	READY(""),
	POSTING_OFF("Turn on Enable posting in the Slay Clan plugin settings to see your clan numbers here."),
	NO_BOT_URL("Paste the clan bot URL from the clan Discord into the plugin settings. It must start with https://."),
	NO_TOKEN("Run /plugin token in the clan Discord and paste the answer into Clan token in the plugin settings."),
	UNUSABLE_TOKEN("The Clan token in the plugin settings has a character no token has. Run /plugin token in the clan Discord and paste the answer again."),
	LOGGED_OUT("Log in to the game to see your clan numbers.");

	// What an HTTP header can carry; anything else makes OkHttp refuse the request with the token in its error
	private static final Pattern SENDABLE_TOKEN = Pattern.compile("[\\x21-\\x7E]+");

	@Getter
	private final String message;

	PanelSetup(String message)
	{
		this.message = message;
	}

	public static PanelSetup of(boolean postingEnabled, String botUrl, String token, boolean loggedIn)
	{
		if (!postingEnabled)
		{
			return POSTING_OFF;
		}
		if (!SecretSafeUrl.accepts(PanelText.trimmed(botUrl)))
		{
			return NO_BOT_URL;
		}
		String written = PanelText.trimmed(token);
		if (written.isEmpty())
		{
			return NO_TOKEN;
		}
		if (!SENDABLE_TOKEN.matcher(written).matches())
		{
			return UNUSABLE_TOKEN;
		}
		return loggedIn ? READY : LOGGED_OUT;
	}

	public boolean mayAskTheBot()
	{
		return this == READY;
	}
}
