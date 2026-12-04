package com.slayclan.panel;

import com.slayclan.activity.StoredPersonalBest;
import com.slayclan.task.Names;
import java.util.List;
import java.util.Map;
import lombok.Value;
import lombok.With;

/** What the game and the plugin's own memory say about the account, read once for a whole task list. */
@Value
public class GameProgress
{
	public static final GameProgress UNKNOWN = new GameProgress(Map.of(), 0, List.of(), Map.of());

	Map<String, Integer> experienceBySkill;
	/** 0 until the game has reported the count. */
	int collectionLogSlots;
	@With
	List<StoredPersonalBest> bests;
	/** By task id, for tasks needing several collection log items. */
	Map<String, Integer> loggedItemsByTask;

	/** 0 when the game has not reported the skill. */
	public int experienceIn(String skill)
	{
		return experienceBySkill.entrySet().stream()
			.filter(entry -> Names.same(entry.getKey(), skill))
			.map(Map.Entry::getValue)
			.findFirst()
			.orElse(0);
	}

	public int loggedItems(String taskId)
	{
		return loggedItemsByTask.getOrDefault(taskId, 0);
	}
}
