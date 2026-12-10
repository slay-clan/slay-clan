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
		return beside(botUrl, PANEL_SEGMENT);
	}

	/** Another address on the same bot, in place of the last path segment of the posts address. */
	public static Optional<HttpUrl> beside(String botUrl, String segment)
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
		segments.add(segment);
		HttpUrl.Builder beside = posts.newBuilder().query(null).fragment(null).encodedPath("/");
		segments.forEach(beside::addPathSegment);
		return Optional.of(beside.build());
	}
}
