package com.slayclan.buyin;

import com.slayclan.task.Names;
import java.util.List;
import lombok.Value;

/**
 * Which in-game clan ranks log buy-ins, by the title the clan settings show, and the smallest trade in gp that is
 * asked about. No ranks means the clan has buy-ins switched off.
 */
@Value
public class BuyInSettings
{
	public static final BuyInSettings OFF = new BuyInSettings(List.of(), 0);

	List<String> ranks;
	long minimum;

	public boolean isOn()
	{
		return !ranks.isEmpty();
	}

	public boolean logsBuyIns(String rankTitle)
	{
		return ranks.stream().anyMatch(rank -> Names.same(rank, rankTitle));
	}
}
