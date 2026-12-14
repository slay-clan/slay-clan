package com.slayclan.panel;

import java.util.Optional;
import okhttp3.HttpUrl;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class PanelUrlTest
{
	@Test
	public void thePanelAsksTheSameBotThatReceivesThePosts()
	{
		assertEquals("https://bot.example/api/v1/me", text(PanelUrl.of("https://bot.example/api/v1/posts")));
		assertEquals("https://bot.example/clan/api/v1/me", text(PanelUrl.of("https://bot.example/clan/api/v1/posts/")));
		assertEquals("http://localhost:3000/api/v1/me", text(PanelUrl.of("http://localhost:3000/api/v1/posts?x=1")));
	}

	@Test
	public void noAddressIsGivenForABotUrlThatWouldSendTheTokenUnprotected()
	{
		assertEquals(Optional.empty(), PanelUrl.of("http://bot.example/api/v1/posts"));
	}

	@Test
	public void noAddressIsGivenWithoutAUsableBotUrl()
	{
		assertEquals(Optional.empty(), PanelUrl.of("not a url"));
		assertEquals(Optional.empty(), PanelUrl.of(""));
		assertEquals(Optional.empty(), PanelUrl.of(null));
	}

	private static String text(Optional<HttpUrl> url)
	{
		return url.map(HttpUrl::toString).orElse("none");
	}
}
