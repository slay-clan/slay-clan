package com.slayclan.panel;

import com.slayclan.config.SecretSafeUrl;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import okhttp3.HttpUrl;

/**
 * Where the bot answers the member's own numbers. The member only sets the address posts go to, and the panel
 * address sits beside it on the same bot, so it is derived instead of being one more setting.
 */
public final class PanelUrl
{
	private static final String PANEL_SEGMENT = "me";

	private PanelUrl()
	{
	}

	/** Empty when the bot URL is unusable or would send the token unprotected. */
	public static Optional<HttpUrl> of(String botUrl)
	{
		String written = PanelText.trimmed(botUrl);
		if (!SecretSafeUrl.accepts(written))
		{
			return Optional.empty();
		}
		HttpUrl posts = HttpUrl.get(written);
		List<String> segments = new ArrayList<>(posts.pathSegments());
		// A trailing slash reads as an empty last segment
		segments.removeIf(String::isEmpty);
		if (!segments.isEmpty())
		{
			segments.remove(segments.size() - 1);
		}
		segments.add(PANEL_SEGMENT);
		HttpUrl.Builder panel = posts.newBuilder().query(null).fragment(null).encodedPath("/");
		segments.forEach(panel::addPathSegment);
		return Optional.of(panel.build());
	}
}
