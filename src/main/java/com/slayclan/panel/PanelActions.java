package com.slayclan.panel;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
class PanelActions
{
	Runnable refresh;
	Runnable opened;
	Runnable closed;
	Consumer<String> openLink;
	Consumer<RankUp> askToRankUp;
	BooleanSupplier hidesDoneTasks;
	Consumer<Boolean> rememberHidesDoneTasks;
}
