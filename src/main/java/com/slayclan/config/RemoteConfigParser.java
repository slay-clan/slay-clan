package com.slayclan.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.slayclan.task.Names;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * Reads the clan config. "tasks" is either a list of tasks or an object whose keys are tier names and whose
 * values are lists of tasks. In the grouped form a task without its own "tier" gets the group's name.
 */
@Slf4j
public class RemoteConfigParser
{
	private static final int MIN_WILDCARD_PREFIX = 4;

	private final Gson gson;

	public RemoteConfigParser(Gson gson)
	{
		this.gson = gson;
	}

	public Optional<RemoteConfig> parse(String json)
	{
		RemoteConfig config;
		try
		{
			config = toConfig(gson.fromJson(json, JsonObject.class));
		}
		catch (JsonParseException | IllegalStateException | UnsupportedOperationException e)
		{
			log.info("Clan config rejected: it is not JSON the plugin can read ({})", e.getMessage());
			return Optional.empty();
		}
		catch (RuntimeException e)
		{
			log.warn("Clan config could not be read", e);
			return Optional.empty();
		}

		return isUsable(config) ? Optional.of(config) : Optional.empty();
	}

	private static boolean isUsable(RemoteConfig config)
	{
		return config != null && hasRequiredFields(config) && hasUniqueIds(config.getTasks());
	}

	private static boolean hasRequiredFields(RemoteConfig config)
	{
		return !isBlank(config.getClanName()) && config.getTasks() != null;
	}

	/**
	 * One-time memory is keyed by id, so a missing or repeated id would make unrelated tasks share it. RuneLite
	 * refuses config keys containing ':', so such an id could never be remembered.
	 */
	private static boolean hasUniqueIds(List<TaskDefinition> tasks)
	{
		Set<String> seen = new HashSet<>();
		for (TaskDefinition task : tasks)
		{
			if (isBlank(task.getId()))
			{
				log.info("Clan config rejected: task '{}' has no id", task.getName());
				return false;
			}
			if (task.getId().contains(":"))
			{
				log.info("Clan config rejected: task id '{}' contains ':'", task.getId());
				return false;
			}
			if (!seen.add(task.getId().trim()))
			{
				log.info("Clan config rejected: task id '{}' is used more than once", task.getId());
				return false;
			}
		}
		return true;
	}

	private RemoteConfig toConfig(JsonObject root)
	{
		if (root == null)
		{
			return null;
		}
		RemoteConfig config = new RemoteConfig();
		config.setClanName(string(root, "clanName"));
		config.setTasks(tasks(root.get("tasks")));
		config.setIgnoredContent(strings(root.get("ignoredContent")));
		config.setPbSeasonStart(string(root, "pbSeasonStart"));
		config.setRewardContainers(optionalStrings(root, "rewardContainers").stream()
			.filter(RemoteConfigParser::namesFewEnoughObjects)
			.collect(Collectors.toList()));
		config.setCollectionLogFallback(collectionLogFallback(root.get("collectionLogFallback")));
		return config;
	}

	private CollectionLogFallback collectionLogFallback(JsonElement element)
	{
		if (!isWrittenAsAnObject(element))
		{
			return CollectionLogFallback.skippingNothing();
		}
		JsonObject rules = element.getAsJsonObject();
		return new CollectionLogFallback(optionalStrings(rules, "skipContent"), optionalStrings(rules, "skipItems"));
	}

	// An optional drop setting in the wrong shape must not reject the whole config and silence every post
	private List<String> optionalStrings(JsonObject parent, String key)
	{
		JsonElement element = parent.get(key);
		if (isNeitherANameNorAListOfNames(element))
		{
			log.warn("Clan config setting '{}' ignored: it is neither a name nor a list of names", key);
			return List.of();
		}
		return strings(element);
	}

	private static boolean isNeitherANameNorAListOfNames(JsonElement element)
	{
		return isWrittenAsAnObject(element) || holdsSomethingOtherThanNames(element);
	}

	private static boolean holdsSomethingOtherThanNames(JsonElement element)
	{
		if (element == null || !element.isJsonArray())
		{
			return false;
		}
		for (JsonElement entry : element.getAsJsonArray())
		{
			if (entry.isJsonObject() || entry.isJsonArray())
			{
				return true;
			}
		}
		return false;
	}

	private static boolean isWrittenAsAnObject(JsonElement element)
	{
		return element != null && element.isJsonObject();
	}

	// A pattern like "*" or "Ch*" would turn stalls, crates and farming patches into drop posts
	private static boolean namesFewEnoughObjects(String containerPattern)
	{
		if (isTooBroad(containerPattern))
		{
			log.debug("Reward container pattern '{}' ignored: a wildcard needs at least {} letters before it", containerPattern.trim(), MIN_WILDCARD_PREFIX);
			return false;
		}
		return true;
	}

	private static boolean isTooBroad(String containerPattern)
	{
		return Names.wildcardPrefix(containerPattern).map(prefix -> Names.normalize(prefix).length() < MIN_WILDCARD_PREFIX).orElse(false);
	}

	/**
	 * The switch-off list is edited in a hurry, so a single name written without brackets counts as a list of one
	 * instead of rejecting the whole config and silencing every post.
	 */
	private List<String> strings(JsonElement element)
	{
		if (element == null || element.isJsonNull())
		{
			return List.of();
		}
		if (element.isJsonPrimitive())
		{
			return List.of(element.getAsString());
		}
		return Arrays.stream(gson.fromJson(element, String[].class)).filter(Objects::nonNull).collect(Collectors.toList());
	}

	private List<TaskDefinition> tasks(JsonElement element)
	{
		if (element == null || element.isJsonNull())
		{
			return null;
		}
		if (element.isJsonArray())
		{
			return new ArrayList<>(Arrays.asList(gson.fromJson(element, TaskDefinition[].class)));
		}
		List<TaskDefinition> tasks = new ArrayList<>();
		for (Map.Entry<String, JsonElement> group : element.getAsJsonObject().entrySet())
		{
			for (TaskDefinition task : gson.fromJson(group.getValue().getAsJsonArray(), TaskDefinition[].class))
			{
				if (task.getTier() == null)
				{
					task.setTier(group.getKey());
				}
				tasks.add(task);
			}
		}
		return tasks;
	}

	private static String string(JsonObject root, String key)
	{
		JsonElement value = root.get(key);
		return value == null || !value.isJsonPrimitive() ? null : value.getAsString();
	}

	private static boolean isBlank(String value)
	{
		return value == null || value.trim().isEmpty();
	}
}
