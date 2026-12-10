package com.slayclan.discord;

import com.slayclan.discord.AreaLoadWait.Decision;
import net.runelite.api.GameState;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class AreaLoadWaitTest
{
	@Test
	public void aScreenshotInTheGameWorldIsTakenAtOnce()
	{
		assertEquals(Decision.CAPTURE_NOW, AreaLoadWait.decide(GameState.LOGGED_IN, 0));
	}

	@Test
	public void aScreenshotWaitsWhileTheAreaAroundThePlayerLoads()
	{
		assertEquals(Decision.KEEP_WAITING, AreaLoadWait.decide(GameState.LOADING, 0));
		assertEquals(Decision.KEEP_WAITING, AreaLoadWait.decide(GameState.LOADING, AreaLoadWait.LIMIT_MS - 1));
	}

	@Test
	public void aScreenshotWaitsWhileTheGameHopsWorlds()
	{
		assertEquals(Decision.KEEP_WAITING, AreaLoadWait.decide(GameState.HOPPING, 0));
	}

	@Test
	public void aScreenshotIsTakenOnceTheAreaHasLoaded()
	{
		assertEquals(Decision.CAPTURE_NOW, AreaLoadWait.decide(GameState.LOGGED_IN, AreaLoadWait.LIMIT_MS - 1));
	}

	@Test
	public void aScreenshotIsTakenAnywayWhenTheAreaIsStillLoadingAtTheLimit()
	{
		assertEquals(Decision.CAPTURE_ANYWAY, AreaLoadWait.decide(GameState.LOADING, AreaLoadWait.LIMIT_MS));
		assertEquals(Decision.CAPTURE_ANYWAY, AreaLoadWait.decide(GameState.LOADING, AreaLoadWait.LIMIT_MS * 10));
	}

	@Test
	public void aScreenshotOnTheLoginScreenOrAfterLoggingOutIsNotHeldBack()
	{
		assertEquals(Decision.CAPTURE_NOW, AreaLoadWait.decide(GameState.LOGIN_SCREEN, 0));
		assertEquals(Decision.CAPTURE_NOW, AreaLoadWait.decide(GameState.LOGGING_IN, 0));
		assertEquals(Decision.CAPTURE_NOW, AreaLoadWait.decide(GameState.CONNECTION_LOST, 0));
	}
}
