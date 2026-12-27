package com.slayclan.config;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import static com.slayclan.config.Text.isBlank;
import com.slayclan.buyin.BuyInSettings;
import com.slayclan.task.Names;
import com.slayclan.trigger.Triggers;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import okhttp3.HttpUrl;

/**
 * Reads the clan config. "tasks" is either a list of tasks or an object whose keys are tier names and whose
 * values are lists of tasks. In the grouped form a task without its own "tier" gets the group's name.
 * "botTasks" has the same two forms and holds the tasks the bot hands out. It is a list of its own because
 * plugin versions from before it existed read every entry of "tasks" as theirs to detect and reject the whole
 * config over one bad entry there, while they never look at a key they do not know.
 */
@Slf4j
public class RemoteConfigParser
{
	private static final int MIN_WILDCARD_PREFIX = 4;
	private static final String TRIGGER = "trigger";
	private static final String DESCRIPTION = "description";
	private static final String ORDER = "order";
	private static final String ONCE = "once";
	private static final List<String> PIECE_FIELDS = List.of("valueOf", "pieces");
	private static final Pattern WHOLE_NUMBER = Pattern.compile("-?\\d{1,9}");
	private static final Pattern GP_AMOUNT = Pattern.compile("\\d{1,13}");

	private final Gson gson;

	public RemoteConfigParser(Gson gson)
	{
		this.gson = gson;
	}

	public Optional<RemoteConfig> parse(String json)
	{
		try
		{
			return Optional.ofNullable(toConfig(gson.fromJson(json, JsonObject.class)));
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
	}

	private RemoteConfig toConfig(JsonObject root)
	{
		if (root == null)
		{
			return null;
		}
		String clanName = string(root, "clanName");
		List<TaskDefinition> written = tasks(root.get("tasks"), false);
		if (!isUsable(clanName, written))
		{
			return null;
		}
		List<TaskDefinition> handedOutByBot = botTasks(root.get("botTasks"), written);
		List<TaskDefinition> everyTask = Stream.concat(written.stream(), handedOutByBot.stream()).collect(Collectors.toList());

		RemoteConfig config = new RemoteConfig();
		config.setClanName(clanName);
		config.setTasks(written.stream().filter(RemoteConfigParser::isDetectedByPlugin).collect(Collectors.toList()));
		logTasksOnlyListed(written);
		config.setListedOnlyTasks(everyTask.stream().filter(task -> !isDetectedByPlugin(task)).collect(Collectors.toList()));
		config.setTiers(tiers(everyTask));
		config.setAllTasks(inListOrder(everyTask, config.getTiers()));
		config.setRanks(ranks(root.get("ranks")));
		config.setPanel(panelSettings(root.get("panel")));
		config.setPieceDrops(pieceDrops(root.get("pieceDrops"), everyTask));
		config.setIgnoredContent(strings(root.get("ignoredContent")));
		config.setIgnoredLootSources(strings(root.get("ignoredLootSources")));
		config.setPbSeasonStart(string(root, "pbSeasonStart"));
		config.setRewardContainers(optionalStrings(root, "rewardContainers").stream()
			.filter(RemoteConfigParser::namesFewEnoughObjects)
			.collect(Collectors.toList()));
		config.setCollectionLogFallback(collectionLogFallback(root.get("collectionLogFallback")));
		config.setBuyIns(buyIns(root.get("buyIns")));
		config.setSameFightMinutes(minutesOr(RemoteConfig.DEFAULT_SAME_FIGHT_MINUTES, root.get("sameFightMinutes")));
		config.setClanMemberNearbyMinutes(minutesOr(RemoteConfig.DEFAULT_CLAN_MEMBER_NEARBY_MINUTES, root.get("clanMemberNearbyMinutes")));
		return config;
	}

	private static boolean isUsable(String clanName, List<TaskDefinition> written)
	{
		return !isBlank(clanName) && written != null && hasUniqueIds(written);
	}

	private static boolean isDetectedByPlugin(TaskDefinition task)
	{
		return !task.isHandledByBot() && Triggers.isDetectable(task.getTrigger());
	}

	private static void logTasksOnlyListed(List<TaskDefinition> written)
	{
		written.stream()
			.filter(task -> !isDetectedByPlugin(task))
			.forEach(task -> log.debug("Clan config: task '{}' is only listed, it is handled by the bot or this plugin version cannot detect trigger '{}'",
				task.getId(), task.getTrigger()));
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
		if (isMissing(element))
		{
			return List.of();
		}
		if (element.isJsonPrimitive())
		{
			return List.of(element.getAsString());
		}
		return Arrays.stream(gson.fromJson(element, String[].class)).filter(Objects::nonNull).collect(Collectors.toList());
	}

	/**
	 * @param onlyListed true for the tasks the plugin shows and never posts; a mistake in one of those may cost
	 * that task a field, never the tasks around it
	 */
	private List<TaskDefinition> tasks(JsonElement element, boolean onlyListed)
	{
		if (isMissing(element))
		{
			return null;
		}
		if (element.isJsonArray())
		{
			return tasksIn(element.getAsJsonArray(), null, onlyListed);
		}
		List<TaskDefinition> tasks = new ArrayList<>();
		for (Map.Entry<String, JsonElement> group : element.getAsJsonObject().entrySet())
		{
			tasks.addAll(tasksIn(group.getValue().getAsJsonArray(), group.getKey(), onlyListed));
		}
		return tasks;
	}

	private List<TaskDefinition> tasksIn(JsonArray group, String groupTier, boolean onlyListed)
	{
		List<TaskDefinition> tasks = new ArrayList<>();
		for (JsonElement element : group)
		{
			JsonElement readable = withoutPieceFields(withoutFieldsThatCannotBeRead(element));
			if (onlyListed)
			{
				dropOnceThatIsNotTrueOrFalse(readable);
			}
			TaskDefinition task = gson.fromJson(readable, TaskDefinition.class);
			if (task == null)
			{
				// Gson reads a trailing comma as one more, empty entry
				throw new JsonParseException("Empty entry in a task list");
			}
			if (task.getTier() == null)
			{
				task.setTier(groupTier);
			}
			task.setOnceWritten(saysOnceOrNot(element));
			tasks.add(task);
		}
		return tasks;
	}

	/**
	 * Gson throws on a field of the wrong shape, which would take every other task down with it, so the field is
	 * dropped instead: a task whose trigger is not text is kept without a trigger and only listed, and a
	 * description or number that cannot be read is left off the task. Older plugin versions skip description and
	 * order whatever they hold, but they read every trigger as text and reject the whole config when one is not,
	 * so a trigger must stay text for as long as they are in use.
	 */
	private static JsonElement withoutFieldsThatCannotBeRead(JsonElement task)
	{
		if (!task.isJsonObject())
		{
			return task;
		}
		JsonObject fields = task.getAsJsonObject();
		if (hasFieldThatIsNotText(fields, TRIGGER))
		{
			fields.remove(TRIGGER);
		}
		if (hasFieldThatIsNotText(fields, DESCRIPTION))
		{
			fields.remove(DESCRIPTION);
		}
		if (hasOrderThatIsNotAWholeNumber(fields))
		{
			fields.remove(ORDER);
		}
		return task;
	}

	private static JsonElement withoutPieceFields(JsonElement task)
	{
		if (isObject(task))
		{
			PIECE_FIELDS.forEach(task.getAsJsonObject()::remove);
		}
		return task;
	}

	/**
	 * "pieceDrops" has the same two forms as "tasks" and is a list of its own, which plugin versions from before it
	 * never read: they would take a DROP task with a finished item for one more DROP task and post every valuable
	 * drop twice. A piece drop is only priced and posted, never listed or remembered as done, so one that cannot
	 * be read is left out on its own instead of rejecting the config.
	 */
	private List<TaskDefinition> pieceDrops(JsonElement element, List<TaskDefinition> everyTask)
	{
		Set<String> taken = everyTask.stream().map(task -> task.getId().trim()).collect(Collectors.toSet());
		List<TaskDefinition> pieceDrops = new ArrayList<>();
		if (isList(element))
		{
			pieceDrops.addAll(pieceDropsIn(element.getAsJsonArray(), null, taken));
		}
		else if (isObject(element))
		{
			element.getAsJsonObject().entrySet().stream()
				.filter(group -> isList(group.getValue()))
				.forEach(group -> pieceDrops.addAll(pieceDropsIn(group.getValue().getAsJsonArray(), group.getKey(), taken)));
		}
		logSharedItems(pieceDrops);
		return pieceDrops;
	}

	private List<TaskDefinition> pieceDropsIn(JsonArray group, String groupTier, Set<String> taken)
	{
		List<TaskDefinition> pieceDrops = new ArrayList<>();
		for (JsonElement entry : group)
		{
			Optional<TaskDefinition> read = readPieceDrop(entry);
			if (read.isEmpty())
			{
				continue;
			}
			TaskDefinition pieceDrop = read.get();
			if (pieceDrop.getTier() == null)
			{
				pieceDrop.setTier(groupTier);
			}
			if (!isUsablePieceDrop(pieceDrop, taken))
			{
				log.debug("Clan config: piece drop '{}' left out, it needs a new id without ':', items, and either points with"
					+ " a name and tier or valueOf, pieces and valuePerPoint", pieceDrop.getId());
				continue;
			}
			pieceDrop.setOnce(false);
			pieceDrops.add(pieceDrop);
		}
		return pieceDrops;
	}

	private Optional<TaskDefinition> readPieceDrop(JsonElement entry)
	{
		if (!isObject(entry))
		{
			log.debug("Clan config: piece drop {} left out, it is not an object", entry);
			return Optional.empty();
		}
		try
		{
			return Optional.of(gson.fromJson(entry, TaskDefinition.class));
		}
		catch (JsonParseException | IllegalStateException | UnsupportedOperationException e)
		{
			log.debug("Clan config: piece drop left out, a field of it cannot be read", e);
			return Optional.empty();
		}
	}

	// The id is claimed last, so an entry left out for another reason never takes it
	private static boolean isUsablePieceDrop(TaskDefinition pieceDrop, Set<String> taken)
	{
		return namesItems(pieceDrop) && saysHowItScores(pieceDrop) && claimIdIfUsable(pieceDrop, taken);
	}

	private static boolean saysHowItScores(TaskDefinition pieceDrop)
	{
		return pieceDrop.getPoints() > 0 ? namesItsTask(pieceDrop) : isValuedPiece(pieceDrop);
	}

	private static boolean namesItsTask(TaskDefinition pieceDrop)
	{
		return !isBlank(pieceDrop.getName()) && !isBlank(pieceDrop.getTier());
	}

	private static boolean isValuedPiece(TaskDefinition pieceDrop)
	{
		return pieceDrop.isPricedAsPiece() && pieceDrop.getValuePerPoint() > 0;
	}

	private static boolean namesItems(TaskDefinition task)
	{
		return task.getItems() != null && !task.getItems().isEmpty();
	}

	// The first entry naming an item claims it, so a later entry naming it too never sees it
	private static void logSharedItems(List<TaskDefinition> pieceDrops)
	{
		for (int later = 1; later < pieceDrops.size(); later++)
		{
			for (TaskDefinition earlier : pieceDrops.subList(0, later))
			{
				TaskDefinition laterEntry = pieceDrops.get(later);
				laterEntry.getItems().stream()
					.filter(item -> earlier.getItems().stream().anyMatch(claimed -> Names.same(claimed, item)))
					.forEach(item -> log.debug("Clan config: piece drop '{}' names '{}', which '{}' claims first",
						laterEntry.getId(), item, earlier.getId()));
			}
		}
	}

	/**
	 * On a detected task "once" decides whether it is posted again, so one that cannot be read rejects the config
	 * like any other broken task. On a listed task it only decides how the panel draws it.
	 */
	private static void dropOnceThatIsNotTrueOrFalse(JsonElement task)
	{
		if (isTaskWithoutATrueOrFalseOnce(task))
		{
			task.getAsJsonObject().remove(ONCE);
		}
	}

	private static boolean isTaskWithoutATrueOrFalseOnce(JsonElement task)
	{
		return isObject(task) && !saysOnceOrNot(task);
	}

	private static boolean saysOnceOrNot(JsonElement task)
	{
		return isObject(task) && isOfKind(task.getAsJsonObject().get(ONCE), JsonPrimitive::isBoolean);
	}

	private static boolean hasFieldThatIsNotText(JsonObject fields, String key)
	{
		JsonElement value = fields.get(key);
		return value != null && !value.isJsonPrimitive();
	}

	private static boolean hasOrderThatIsNotAWholeNumber(JsonObject fields)
	{
		JsonElement value = fields.get(ORDER);
		return value != null && !isWholeNumber(value);
	}

	/**
	 * Zero or less would switch the rule off and count a drop as on the member's own right after a clan member was
	 * there, so it reads as a mistake like any other unusable value.
	 */
	private static int minutesOr(int fallback, JsonElement value)
	{
		if (!isWrittenAsAWholeNumber(value))
		{
			return fallback;
		}
		int minutes = Integer.parseInt(value.getAsString());
		return minutes > 0 ? minutes : fallback;
	}

	private static boolean isWrittenAsAWholeNumber(JsonElement value)
	{
		return value != null && isWholeNumber(value);
	}

	private static boolean isWholeNumber(JsonElement value)
	{
		return value.isJsonPrimitive() && WHOLE_NUMBER.matcher(value.getAsString()).matches();
	}

	/**
	 * Bot tasks are only shown, never detected, so a mistake among them leaves entries out instead of rejecting
	 * the config and silencing every post.
	 */
	private List<TaskDefinition> botTasks(JsonElement element, List<TaskDefinition> written)
	{
		List<TaskDefinition> parsed;
		try
		{
			parsed = tasks(element, true);
		}
		catch (JsonParseException | IllegalStateException | UnsupportedOperationException e)
		{
			log.debug("Clan config: bot tasks left out, the list cannot be read", e);
			return List.of();
		}
		if (parsed == null)
		{
			return List.of();
		}
		Set<String> taken = written.stream().map(task -> task.getId().trim()).collect(Collectors.toSet());
		List<TaskDefinition> handedOutByBot = new ArrayList<>();
		for (TaskDefinition task : parsed)
		{
			if (!claimIdIfUsable(task, taken))
			{
				log.debug("Clan config: bot task '{}' left out, its id is missing, contains ':' or is already used",
					task.getName());
				continue;
			}
			task.setHandledBy(TaskDefinition.HANDLED_BY_BOT);
			handedOutByBot.add(task);
		}
		return handedOutByBot;
	}

	/** Adds the task's id to taken and says whether it could; the same id rules as {@link #hasUniqueIds}. */
	private static boolean claimIdIfUsable(TaskDefinition task, Set<String> taken)
	{
		return isUsableId(task.getId()) && taken.add(task.getId().trim());
	}

	private static boolean isUsableId(String id)
	{
		return !isBlank(id) && !id.contains(":");
	}

	private static List<String> tiers(List<TaskDefinition> tasks)
	{
		List<String> tiers = new ArrayList<>();
		tasks.stream().map(TaskDefinition::getTier)
			.filter(tier -> !isBlank(tier))
			.filter(tier -> tiers.stream().noneMatch(known -> Names.same(known, tier)))
			.forEach(tiers::add);
		return tiers;
	}

	/**
	 * Tier by tier, within a tier by the clan's number, tasks without a number last. The sort keeps equal tasks
	 * as given, so tasks sharing a number, or having none, stay in the order written with "tasks" before
	 * "botTasks".
	 */
	private static List<TaskDefinition> inListOrder(List<TaskDefinition> asWritten, List<String> tiers)
	{
		return asWritten.stream()
			.sorted(Comparator.comparingInt((TaskDefinition task) -> tierPosition(tiers, task))
				.thenComparingInt(RemoteConfigParser::numberInTier))
			.collect(Collectors.toList());
	}

	private static int tierPosition(List<String> tiers, TaskDefinition task)
	{
		return IntStream.range(0, tiers.size())
			.filter(position -> Names.same(tiers.get(position), task.getTier()))
			.findFirst()
			.orElse(Integer.MAX_VALUE);
	}

	private static int numberInTier(TaskDefinition task)
	{
		return task.getOrder() > 0 ? task.getOrder() : Integer.MAX_VALUE;
	}

	/** Ranks are only shown, so an entry that cannot be read is left out instead of rejecting the config. */
	private static List<ClanRankDefinition> ranks(JsonElement element)
	{
		if (!(element instanceof JsonArray))
		{
			return List.of();
		}
		List<ClanRankDefinition> ranks = new ArrayList<>();
		for (JsonElement entry : element.getAsJsonArray())
		{
			String name = entry.isJsonObject() ? string(entry.getAsJsonObject(), "name") : null;
			if (isBlank(name))
			{
				continue;
			}
			ClanRankDefinition rank = new ClanRankDefinition();
			rank.setName(name.trim());
			rank.setIcon(string(entry.getAsJsonObject(), "icon"));
			rank.setAlt(isTrue(entry.getAsJsonObject().get("alt")));
			ranks.add(rank);
		}
		return ranks;
	}

	private static boolean isTrue(JsonElement value)
	{
		return isOfKind(value, JsonPrimitive::isBoolean) && value.getAsBoolean();
	}

	/**
	 * The panel names are only used for drawing, so one that is missing or cannot be read falls back to the name
	 * from before the setting existed instead of rejecting the config.
	 */
	private static PanelSettings panelSettings(JsonElement element)
	{
		if (!isObject(element))
		{
			return PanelSettings.DEFAULTS;
		}
		JsonObject written = element.getAsJsonObject();
		JsonElement manualCategory = written.get("manualCategory");
		JsonElement oneOffEventKinds = written.get("oneOffEventKinds");
		JsonElement rankUpChannel = written.get("rankUpChannel");
		JsonElement rankUpUrl = written.get("rankUpUrl");
		JsonElement eventIcons = written.get("eventIcons");
		return new PanelSettings(
			textOr(manualCategory, PanelSettings.DEFAULTS.getManualCategory()),
			isList(oneOffEventKinds) ? textEntries(oneOffEventKinds.getAsJsonArray()) : PanelSettings.DEFAULTS.getOneOffEventKinds(),
			textOr(rankUpChannel, PanelSettings.DEFAULTS.getRankUpChannel()),
			linkToDiscordOr(rankUpUrl, PanelSettings.DEFAULTS.getRankUpUrl()),
			isObject(eventIcons) ? textsByKind(eventIcons.getAsJsonObject()) : PanelSettings.DEFAULTS.getEventIcons());
	}

	private static Map<String, String> textsByKind(JsonObject written)
	{
		return written.entrySet().stream()
			.filter(entry -> isText(entry.getValue()))
			.collect(Collectors.toUnmodifiableMap(entry -> PanelSettings.kindKey(entry.getKey()), entry -> entry.getValue().getAsString().trim(),
				(first, second) -> first));
	}

	private static String textOr(JsonElement value, String fallback)
	{
		return isText(value) ? value.getAsString().trim() : fallback;
	}

	/**
	 * The panel opens this link in the member's browser, so a config can only send them to Discord itself. The
	 * link is kept as OkHttp writes it back, never as typed, so what opens is exactly what was checked.
	 */
	private static String linkToDiscordOr(JsonElement value, String fallback)
	{
		if (value == null)
		{
			return fallback;
		}
		HttpUrl link = isText(value) ? HttpUrl.parse(value.getAsString().trim()) : null;
		if (DiscordLink.leadsOnlyToDiscord(link))
		{
			return link.toString();
		}
		log.debug("Clan config: rankUpUrl left out, it is not a plain https link to Discord");
		return fallback;
	}

	/**
	 * Buy-ins only add a question after a trade, so a mistake in them switches buy-ins off or asks about every
	 * trade instead of rejecting the config.
	 */
	private static BuyInSettings buyIns(JsonElement element)
	{
		if (!isObject(element))
		{
			return BuyInSettings.OFF;
		}
		JsonObject written = element.getAsJsonObject();
		JsonElement ranks = written.get("ranks");
		List<String> ranksThatLog = isList(ranks) ? textEntries(ranks.getAsJsonArray()) : List.of();
		return new BuyInSettings(ranksThatLog, gpOrZero(written.get("minimum")));
	}

	private static long gpOrZero(JsonElement value)
	{
		return isGpAmount(value) ? Long.parseLong(value.getAsString()) : 0;
	}

	private static boolean isGpAmount(JsonElement value)
	{
		return value != null && value.isJsonPrimitive() && GP_AMOUNT.matcher(value.getAsString()).matches();
	}

	private static List<String> textEntries(JsonArray entries)
	{
		List<String> texts = new ArrayList<>();
		for (JsonElement entry : entries)
		{
			if (isText(entry))
			{
				texts.add(entry.getAsString().trim());
			}
		}
		return List.copyOf(texts);
	}

	private static boolean isText(JsonElement value)
	{
		return isOfKind(value, JsonPrimitive::isString) && !isBlank(value.getAsString());
	}

	private static boolean isObject(JsonElement value)
	{
		return value != null && value.isJsonObject();
	}

	private static boolean isList(JsonElement value)
	{
		return value != null && value.isJsonArray();
	}

	private static boolean isOfKind(JsonElement value, Predicate<JsonPrimitive> kind)
	{
		return value != null && value.isJsonPrimitive() && kind.test(value.getAsJsonPrimitive());
	}

	private static String string(JsonObject root, String key)
	{
		JsonElement value = root.get(key);
		return value instanceof JsonPrimitive ? value.getAsString() : null;
	}

	private static boolean isMissing(JsonElement element)
	{
		return element == null || element.isJsonNull();
	}
}
