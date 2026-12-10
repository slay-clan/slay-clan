package com.slayclan.discord;

import java.util.function.LongSupplier;
import net.runelite.api.Client;
import net.runelite.api.GameState;

final class AreaLoadWait
{
	// Area loads finish within a second or two; a load still running after this must not hold the post back any longer
	static final long LIMIT_MS = 5000;

	enum Decision
	{
		CAPTURE_NOW,
		KEEP_WAITING,
		CAPTURE_ANYWAY
	}

	private final Client client;
	private final LongSupplier clockMs;

	AreaLoadWait(Client client, LongSupplier clockMs)
	{
		this.client = client;
		this.clockMs = clockMs;
	}

	long nowMs()
	{
		return clockMs.getAsLong();
	}

	long waitedMs(long askedAtMs)
	{
		return nowMs() - askedAtMs;
	}

	Decision decide(long askedAtMs)
	{
		return decide(client.getGameState(), waitedMs(askedAtMs));
	}

	static Decision decide(GameState state, long waitedMs)
	{
		if (!isLoadingAnArea(state))
		{
			return Decision.CAPTURE_NOW;
		}
		return waitedMs < LIMIT_MS ? Decision.KEEP_WAITING : Decision.CAPTURE_ANYWAY;
	}

	private static boolean isLoadingAnArea(GameState state)
	{
		return state == GameState.LOADING || state == GameState.HOPPING;
	}
}
