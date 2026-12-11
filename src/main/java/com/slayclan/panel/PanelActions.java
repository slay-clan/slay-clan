package com.slayclan.panel;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
class PanelActions
{
	Runnable opened;
	Runnable closed;
	Consumer<String> openLink;
	Consumer<RankUp> askToRankUp;
	BooleanSupplier hidesDoneTasks;
	Consumer<Boolean> rememberHidesDoneTasks;
	/** The lists and queues folded out on the Staff tab, kept outside the panel so they stay open until the client restarts. */
	@Builder.Default
	Set<String> openStaffRows = new HashSet<>();
}
