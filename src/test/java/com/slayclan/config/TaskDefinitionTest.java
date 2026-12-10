package com.slayclan.config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class TaskDefinitionTest
{
	@Test
	public void pieceTaskWithoutPointsScoresEachPieceByItsShareOfTheFinishedItem()
	{
		assertTrue(vestigeTask(0).scoresPiecesByValue());
	}

	@Test
	public void pieceTaskWithFixedPointsGivesThosePointsInsteadOfTheShare()
	{
		assertFalse(vestigeTask(20).scoresPiecesByValue());
	}

	@Test
	public void taskWithoutAFinishedItemNeverScoresByPieceValue()
	{
		TaskDefinition task = vestigeTask(0);
		task.setValueOf(" ");

		assertFalse(task.scoresPiecesByValue());
	}

	private static TaskDefinition vestigeTask(int points)
	{
		TaskDefinition task = new TaskDefinition();
		task.setTrigger("LOOT");
		task.setValueOf("Ultor ring");
		task.setPieces(1);
		task.setPoints(points);
		return task;
	}
}
