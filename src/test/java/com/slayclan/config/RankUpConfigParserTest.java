package com.slayclan.config;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class RankUpConfigParserTest
{
	private static final String URL = "https://discord.com/channels/1049805003453386822/1059059296521949255";

	private final RemoteConfigParser parser = new RemoteConfigParser(new Gson());

	@Test
	public void theRankUpChannelAndItsLinkComeFromTheClanConfig()
	{
		PanelSettings panel = panel("\"rankUpChannel\":\" #request-to-rankup \",\"rankUpUrl\":\"" + URL + "\"");

		assertEquals("#request-to-rankup", panel.getRankUpChannel());
		assertEquals(URL, panel.getRankUpUrl());
	}

	@Test
	public void aConfigWithoutThemHasNoRankUpChannelOrLink()
	{
		PanelSettings panel = parser.parse(TestConfigs.VALID_JSON).orElseThrow().getPanel();

		assertEquals("", panel.getRankUpChannel());
		assertNull(panel.getRankUpUrl());
	}

	@Test
	public void aRankUpFieldOfTheWrongTypeIsDroppedAndTheOtherPanelNamesKept()
	{
		PanelSettings panel = panel("\"manualCategory\":\"Staff awards\",\"rankUpChannel\":[\"#a\"],\"rankUpUrl\":{\"href\":\"" + URL + "\"}");

		assertEquals("", panel.getRankUpChannel());
		assertNull(panel.getRankUpUrl());
		assertEquals("Staff awards", panel.getManualCategory());
	}

	@Test
	public void aWrongTypedLinkLeavesTheChannelNameAsWritten()
	{
		PanelSettings panel = panel("\"rankUpChannel\":\"#request-to-rankup\",\"rankUpUrl\":5");

		assertEquals("#request-to-rankup", panel.getRankUpChannel());
		assertNull(panel.getRankUpUrl());
	}

	@Test
	public void theLinkMayAlsoPointAtDiscordsTestBuilds()
	{
		assertEquals("https://ptb.discord.com/channels/1/2", panel("\"rankUpUrl\":\"https://ptb.discord.com/channels/1/2\"").getRankUpUrl());
		assertEquals("https://canary.discord.com/channels/1/2", panel("\"rankUpUrl\":\"https://canary.discord.com/channels/1/2\"").getRankUpUrl());
	}

	@Test
	public void aLinkThatDoesNotLeadToDiscordOverHttpsIsDropped()
	{
		assertNull(panel("\"rankUpUrl\":\"http://discord.com/channels/1/2\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://discord.com.evil.example/channels/1/2\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://discord.com@evil.example/channels/1/2\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://evil.example/discord.com\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://cdn.discord.com/x\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"discord://channels/1/2\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"not a link\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://discord.com:8443/x\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://u:p@discord.com/x\"").getRankUpUrl());
		assertNull(panel("\"rankUpUrl\":\"https://u@discord.com/x\"").getRankUpUrl());
	}

	@Test
	public void theLinkIsKeptInItsPlainFormHoweverItWasWritten()
	{
		assertEquals("https://discord.com/channels/1/2", panel("\"rankUpUrl\":\" HTTPS://Discord.COM:443/channels/1/2 \"").getRankUpUrl());
	}

	@Test
	public void theExampleConfigNamesTheRankUpChannelAndItsLink() throws Exception
	{
		PanelSettings panel = parser.parse(Files.readString(Path.of("docs/example-config.json"))).orElseThrow().getPanel();

		assertEquals("#request-to-rankup", panel.getRankUpChannel());
		assertEquals(URL, panel.getRankUpUrl());
	}

	private PanelSettings panel(String fields)
	{
		return parser.parse(TestConfigs.VALID_JSON.replace("\"tasks\"", "\"panel\":{" + fields + "},\"tasks\"")).orElseThrow().getPanel();
	}
}
