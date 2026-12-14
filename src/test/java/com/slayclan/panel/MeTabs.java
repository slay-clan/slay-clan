package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.RemoteConfigParser;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.function.Consumer;
import static org.mockito.Mockito.mock;

final class MeTabs
{
	static final String NO_TASKS = "{\"clanName\":\"SlayClan\",\"tasks\":{}}";

	private MeTabs()
	{
	}

	static PanelSources.PanelSourcesBuilder sources(MemberPanel member)
	{
		return PanelSources.builder().member(member).clanConfig(clanConfig(NO_TASKS))
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).zone(ZoneOffset.UTC);
	}

	static RemoteConfig clanConfig(String json)
	{
		return new RemoteConfigParser(new Gson()).parse(json).orElseThrow();
	}

	static MeTab showing(PanelSources.PanelSourcesBuilder sources)
	{
		return showing(sources, link -> { });
	}

	static MeTab showing(PanelSources.PanelSourcesBuilder sources, Consumer<String> openLink)
	{
		return showing(sources, openLink, rankUp -> { });
	}

	static MeTab showing(PanelSources.PanelSourcesBuilder sources, Consumer<String> openLink, Consumer<RankUp> askToRankUp)
	{
		MeTab tab = new MeTab(openLink, askToRankUp);
		tab.show(PanelView.of(sources.build()), mock(RankIcons.class));
		return tab;
	}
}
