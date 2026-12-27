# Clan config reference

The plugin reads its tasks from a JSON file hosted by the clan, for example as a secret GitHub Gist (use the URL without a commit hash, so it always points at the latest version). Players paste that URL into the plugin settings, together with the address of the clan's bot in **Clan bot URL**. The bot address is never read from this file, so staff hand out both links.

```json
{
  "clanName": "Slay Clan",
  "tasks": {
    "Social": [ ... ],
    "PvM": [ ... ]
  }
}
```

| Field | Meaning |
|---|---|
| `clanName` | The exact in-game clan name. Players logged into another clan never post |
| `tasks` | Either a plain list of tasks, or an object grouping tasks by tier. In the grouped form a task without its own `tier` uses the group name |
| `botTasks` | Optional. The tasks the bot hands out, in the same two forms as `tasks`, see [Tasks the plugin only lists](#tasks-the-plugin-only-lists) |
| `pieceDrops` | Optional. Untradeable pieces priced as a share of the finished item, in the same two forms as `tasks`, see [Untradeable pieces](#untradeable-pieces) |
| `ranks` | Optional. The clan ranks from the lowest to the highest, see [Ranks](#ranks) |
| `panel` | Optional. The names the side panel has to recognise in what the bot sends, see [Panel names](#panel-names) |
| `ignoredContent` | Optional. Boss and raid names the plugin must stay silent about, for example `["Fractured Archive"]`. The name is matched against the kill count or completion message, so it silences every `KILL:` and `RAID:` task, every `CONTRACT:` task and every personal best for that content; `CA:`, `CLOG` and `DELVE` tasks are not affected, since their messages do not name the boss. Names match like triggers, ignoring case and apostrophes, and a trailing `*` matches every name starting with the rest, so `Chambers of Xeric*` also covers Challenge Mode. A single name may be written without brackets. Use it to switch new content off within minutes when its game messages turn out to post things they should not, such as a practice mode, until a plugin release handles it |
| `ignoredLootSources` | Optional. Loot Tracker sources whose loot is never posted, neither as a drop nor for a `LOOT` task, for example the nine tarnished items from the Maggot King: `["Tarnished 2h sword", "Tarnished amulet", "Tarnished battleaxe", "Tarnished halberd", "Tarnished longsword", "Tarnished necklace", "Tarnished ring", "Tarnished spear", "Tarnished bracelet"]`. Polishing one makes the Loot Tracker count the member's next inventory change as its loot, so swapping gear right after would post their own gear as a drop. A drop worth the minimum from such a source shows under Not sent in the side panel. Names match the source the way `ignoredContent` matches content names, and a single name may be written without brackets. Left out, loot from every source counts |
| `sameFightMinutes` | Optional. How many minutes after leaving an instance where a clan member was seen a newly entered instance may still be the same fight, for example `15`. A drop there is posted without `Without clan members`, so the bot asks who it was split with instead of sending it to review as received alone. A longer time means members who fight with a clan mate and then go alone are asked more often; a shorter time risks a member who died and came back being counted as alone. A whole number of 1 or more. Missing, zero, negative or anything else that is not a whole number counts as 10 and never stops the config from loading. Members pick a change up at their next login or within 10 minutes |
| `clanMemberNearbyMinutes` | Optional. How many minutes after a clan member was last in view, or after somebody else last hurt a monster the member hurt, a drop may still have been shared, for example `3`. A drop within that time is posted without `Without clan members`, so the bot asks who it was split with. A longer time means members are asked more often, for example after passing a clan mate at a bank; a shorter time risks a shared drop being counted as received alone. A whole number of 1 or more. Missing, zero, negative or anything else that is not a whole number counts as 5 and never stops the config from loading |
| `pbSeasonStart` | Optional. The first day of the current PB season as `yyyy-mm-dd`, the same date staff set in the bot with `/config pb season-start`. The plugin reports a kill when it is the member's fastest at that team size since they installed the plugin; with a season set, that memory starts over at the season, so the first kill of a season is reported even when an earlier season was faster. Any change of the value starts the memory over again, so set it once per season and put an empty string between seasons, which goes back to the memory since install. Members pick a change up at their next login or within 10 minutes. The plugin does not check the format, so a mistyped date is simply a season of its own |
| `buyIns` | Optional. Which clan ranks log event buy-ins, see [Event buy-ins](#event-buy-ins). Left out, buy-ins are off |
| `rewardContainers` | Optional. Names of objects whose reward the Loot Tracker never reports, for example `["Grand Hallowed Coffin"]`. Items that land in the inventory within 25 game ticks after the member clicks one, before any other click that could bring items in, count as a drop from it, except an item taken off at the same moment, such as the weapon a wield swapped out. A trailing `*` matches every name starting with the rest and needs at least 4 letters before it; a shorter pattern is ignored. The drop carries the object's name as its Source. List the object's full name: a short name such as `Coffin` also matches every other object called that, including ones the Loot Tracker reports. Never list a container the Loot Tracker already reports, such as `Reward Chest`. The plugin only merges the two when the Loot Tracker reports the same item within 2 game ticks of the inventory change, and the Loot Tracker's post is then the one sent; a report that comes later is posted as a second drop. A container drop waits those 2 ticks before it is posted, and is lost if the member hops, logs out or loses the connection in between. A value that is neither a name nor a list of names is ignored |
| `collectionLogFallback` | Optional. A new collection log item that the Loot Tracker has not reported this login, and does not report within 10 game ticks after the log line, is posted as a drop with the Source `Collection log` and no team, when it is worth the drop minimum (a `LOOT:` task with `sources` therefore never matches it). This setting names what that fallback must leave alone, as an object with two optional lists: `{"skipContent": ["Magic Training Arena", "Last Man Standing"], "skipItems": ["Swift blade"]}`. `skipContent` holds collection log page names, written as the log shows them; no item listed on such a page is posted from the log line, and an item on several pages is skipped when any one of them is listed. Use it for pages whose items are bought or claimed instead of dropped, such as shop and minigame rewards, and for content whose chest the Loot Tracker reports more than 10 ticks after the log line, where the drop would otherwise be posted twice. `skipItems` holds item names for single items. Both match like triggers, ignoring case and apostrophes, with a trailing `*` wildcard, and a single name may be written without brackets. `"skipItems": "*"` switches the whole fallback off. Skipping only silences the log line: a drop the Loot Tracker reports, or one from a listed reward container, is still posted. Chambers of Xeric, Theatre of Blood and Tombs of Amascut are always left to their chests while the member is inside, whatever the lists say. Page names come from the game cache; if the plugin cannot read them, `skipContent` has no effect until it can, while `skipItems` always works. A log item still waiting out its 10 ticks when the member hops, logs out or loses the connection is not posted. A list written as anything other than a name or a list of names is ignored |

The plugin refreshes the file at login, every 10 minutes and when its settings change. Lines starting with `//` are ignored, but most JSON editors flag them as errors, so the grouped form is the better way to organise tasks.

## Task fields

| Field | Meaning |
|---|---|
| `id` | Unique identifier, required. The whole config is rejected when an id is missing or used twice. One-time tasks are remembered by this id, so do not reuse or rename ids |
| `name` | Shown in the Discord post |
| `description` | Optional. What the member has to do, in the clan's own words. Shown under the task name in the side panel; never sent. A number or `true`/`false` is read as its text, a list or object is ignored |
| `order` | Optional. The task's number within its tier on the clan's task list, a whole number; anything else is ignored. The side panel lists a tier by this number, whichever of `tasks` and `botTasks` a task sits in. Tasks sharing a number, or having none (those come last), keep the order written, `tasks` before `botTasks` |
| `trigger` | What completes the task, see below |
| `tier` | Shown in the Discord post. Defaults to the group name |
| `points` | Shown in the Discord post |
| `once` | `true` posts the task at most once per account. Use it for every task that is not repeatable. A one-time task is also judged from what the game remembers, see [Tasks done before the plugin](#tasks-done-before-the-plugin) |
| `minPlayers` | Minimum number of players for raid and boss tasks. Defaults to 1. Outside raids this counts everyone around you, so only use it with `clanOnly` |
| `clanOnly` | Everyone in the party must be a clan member, see below. Defaults to `false` |

## Triggers

Names in triggers and item lists ignore case and apostrophes. A trigger or item ending in `*` matches everything starting with it, so `RAID:*` covers every raid. Several triggers can be combined with `|`, for example `KILL:TzKal-Zuk|KILL:Sol Heredit`.

| Trigger | Fires when | Extra fields |
|---|---|---|
| `RAID:<raid>` | A raid is completed, for example `RAID:Chambers of Xeric`, `RAID:Chambers of Xeric Challenge Mode`, `RAID:Theatre of Blood`, `RAID:Theatre of Blood: Hard Mode`, `RAID:Tombs of Amascut`, `RAID:Tombs of Amascut: Expert Mode` or `RAID:Fractured Archive`. A one-time task is also judged from the stored personal bests after login | `minPlayers`, `maxTime`, `timeType`, `teamSize`, `minKillCount` |
| `KILL:<boss>` | The game prints a kill count for that boss, for example `KILL:Yama` or `KILL:Vardorvis (Awakened)`. A one-time task is also judged from the stored personal bests after login | `minPlayers`, `maxTime`, `timeType`, `teamSize`, `minKillCount` |
| `CA:<task>` | A combat achievement is completed, for example `CA:Perfect Olm (Trio)`. The game only announces this once. `CA:#<id>` matches the game's own id instead, which the plugin logs at each completion, so `CA:Perfect Olm (Trio)|CA:#512` survives a rename. A one-time task is also judged from the completed achievements after login | `clanOnly` |
| `CLOG` | A new item is added to the collection log | `items`, `required` |
| `LOOT` | The Loot Tracker reports one of the items. A raid's reward chest is reported under the raid's name whatever the mode: `Chambers of Xeric` (Challenge Mode too), `Theatre of Blood` (Entry and Hard Mode too), `Tombs of Amascut` (Entry and Expert too) and `Fractured Archive`. With `clanOnly` the task is a "with clan mates" task, see [How group tasks are checked](#how-group-tasks-are-checked) | `items`, `sources`, `clanOnly` |
| `DROP` | A single item worth at least `minValue` is dropped. A drop from a raid chest or an instanced boss also names the team, see [How group tasks are checked](#how-group-tasks-are-checked) | `minValue`, `valuePerPoint`, `includeStackable`, `singleStackableCounts` |
| `PET_DUPLICATE` | The game says you would have been followed by a pet you already own | |
| `DELVE` | A Doom of Mokhaiotl delve level is completed | `minLevel` |
| `CONTRACT:<contract>` | A Yama contract is used and Yama dies without the player dying or leaving the instance, within 15 minutes. `CONTRACT:*` matches any contract | |
| `EQUIP` | The listed items are worn | `items`, `required` |
| `HOLD` | The listed items are worn or in the inventory | `items`, `required` |
| `XP:<skill>` | Experience in that skill reaches `minXp`, for example `XP:Slayer` | `minXp` |
| `CLOG_COUNT` | The collection log reaches `minCount` slots | `minCount` |

## Tasks the plugin only lists

Some tasks cannot be seen in the game, such as joining a clan event, recruiting a member or boosting the Discord server. The bot hands those out. They go in `botTasks`, with `id`, `name`, `description`, `order`, `points` and `once`, so the side panel can list every task of the clan. Write `"once": true` on a bot task a member gets one time and `"once": false` on one that repeats: the panel has no trigger to tell them apart, and a bot task without `once` is shown as one-time. It never detects or posts a task from `botTasks`, whatever else is written on it.

```json
"botTasks": {
  "Social": [
    { "id": "one-of-us", "name": "One of Us", "description": "Join your first clan event", "order": 6, "points": 50, "once": true }
  ]
}
```

Keep these tasks out of `tasks`. Plugin versions from before `botTasks` existed read every entry of `tasks` and reject the whole config when one of them has a missing or repeated id, while they skip `botTasks` entirely. A mistake inside `botTasks` only leaves bot tasks out of the list: an entry without an id, with a `:` in its id or with an id that is already used, is skipped, and a list that cannot be read is skipped as a whole.

A task in `tasks` whose trigger this plugin version does not know, for example a trigger type added for a newer version, is kept for the list the same way and never detected or posted, and the other tasks keep working. The same goes for a task without a trigger.

A `trigger` must always be text. Older plugin versions reject the whole config when any trigger is an object or a list.

A task in `tasks` marked `"handledBy": "bot"` is treated like a bot task only by plugin versions that know the field. Every older version ignores the mark and still detects and posts the task when its trigger matches. So `botTasks` is the safe place for a bot task, and `handledBy` must not be relied on while older versions are in use.

## Ranks

`ranks` lists the clan ranks from the lowest to the highest, each with the in-game clan title whose picture it uses. The side panel looks the picture up in the game by the title's name, ignoring case, so a rank or a picture changes here without a plugin release, and a title the game does not have shows no picture. The rank name must match the name the bot gives the member. The rank marked `"alt": true` is the one shown while the member is logged in on an alt, and a rank whose initials spell an event kind, such as `Boss of the Week` for `botw`, lends its picture to that event in the Events tab.

```json
"ranks": [
  { "name": "Pathfinder", "icon": "Corporal" },
  { "name": "Alt Account", "icon": "Serenist", "alt": true }
]
```

| Field | Meaning |
|---|---|
| `name` | The rank as the bot names it. An entry without a name is skipped |
| `icon` | Optional. The name of an in-game clan title as shown in the clan settings, for example `Serenist`, `Paladin` or `Maxed` |
| `alt` | Optional. `true` on the rank the clan gives alt accounts. Only `true` and `false` are read, anything else counts as not marked. When no rank is marked, an alt shows the main's rank with "on main" beside it |

## Panel names

The side panel recognises a few things by the name the bot gives them. They are written here so the clan can rename them in the bot without a plugin release. Every field is optional, and one that is missing or has the wrong type falls back to the value shown, without touching the rest of the config.

```json
"panel": {
  "manualCategory": "Manual",
  "oneOffEventKinds": ["unique", "none"],
  "rankUpChannel": "#request-to-rankup",
  "rankUpUrl": "https://discord.com/channels/1049805003453386822/1059059296521949255",
  "eventIcons": { "rotm": "Raider", "unique": "Wizard" }
}
```

| Field | Meaning |
|---|---|
| `manualCategory` | The bot's point category for points staff award by hand. The panel shows it as "Manual awards", greyed and last. Defaults to `Manual` |
| `oneOffEventKinds` | A list of the bot's event kinds that are no recurring event. Such an event is shown under its own Wise Old Man title, while every other kind is shown as the kind in capitals, such as BOTW, with the rest of the title beside it. Names ignore case and entries that are not text are skipped. Defaults to `["unique", "none"]` |
| `rankUpChannel` | The Discord channel where members ask staff for a rank up, written as members know it. The game chat names it when the bot is too old to take a rank-up request and there is no `rankUpUrl`. Without it the chat says "Ask staff for a rank up" instead. No default |
| `rankUpUrl` | The rank up channel the button opens in the member's browser when the bot is too old to take a rank-up request. It must be an `https` link to `discord.com`, `ptb.discord.com` or `canary.discord.com`, anything else is dropped. Without it the game chat names `rankUpChannel` instead. The button shows either way. No default |
| `eventIcons` | The in-game clan title whose picture an event card on the Events tab shows, by the bot's event kind. Kinds ignore case, and entries that are not text are skipped. A kind without an entry takes the picture of the clan rank whose name it abbreviates, such as BOTW for "Boss of the Week", and a kind with neither shows a gold trophy. No default |

A rank changes only when staff approve it, so the panel always shows the rank the bot gives. When the bot says the points for the next rank are reached, the bar turns green and a "Ready to rank up" box appears with the button "Ask staff for a rank up", which sends the request to staff through the bot (see the side panel section below). When the bot sends a note for the next rank, such as "Also 150 EHB or 450 EHP" from the clan's rank sheet, the panel shows it as written, followed by where to ask. The bot can also send a finished line about the member's own progress on that note, such as "You have 120 EHB and 300 EHP" from Wise Old Man, and the panel shows it under the note as written. The plugin does not know what the line is about, so a new kind of requirement needs no plugin update. Beside the line the bot can send `met` in `wiseOldMan`: with `true`, or without `met` (an older bot, or one that cannot tell), reaching the points is enough for the green bar and the "Ready to rank up" box. With `false` the bar is full but stays in the climbing colour, no points to go show, there is no box and no button, and under the bar the panel shows the note followed by where to ask, or "The next rank has a requirement you do not meet yet." when the bot sends no note, with the progress line below it.

## The side panel

The panel has three tabs. **Me** shows the member's rank, points, the next rank, the member's posts, where the points come from and the member's accounts. Your posts lists the drops the member still has to answer in Discord first, then the posts waiting for staff, then the posts still waiting in the plugin; the first five show, the rest behind Show all. Recent decisions lists the last five posts staff approved or rejected for the member, with the points each gave. Not sent lists the last three drops or posts the plugin itself decided not to send, newest first, each with a short reason (a stackable drop, or more than one of a stackable item while only single stackables count, drop points not set up by staff, a piece whose finished item has no GE price, a non-clan player in the team, a team that could not be checked, or the wrong world type for a drop, task or new personal best on a seasonal, Deadman or other non main game world); the same thing skipped again for the same reason keeps its one row and moves to the top, and several items left out of one loot for the same reason share one row that names the first two and counts the rest; setup problems such as a missing clan token add no row, since the chat already asks to fix them. It is kept in memory only, emptied at logout and when the plugin is turned off, and says every drop and post went out while it is empty. Closest to done lists the three one-time tasks with a number to reach (skill xp, collection log slots, several collection log items, or a time limit, where the bar is the limit over the member's fastest stored time and a task without a stored time or with a stored time already within the limit is left out; a task needing several collection log items shows from 0 once the collection log has been opened with the plugin on; a collection log item task without `once` counts as repeatable and is left out) that the member is furthest along on, each with a progress bar, in the clan's task order when tied; it says there are no tasks with a goal when the clan has none, asks the member to finish a timed task when only timed tasks without a stored time are left, asks the member to log in and open the collection log while the plugin knows no other progress and a collection log task is among the goals left (only to log in when the goals left are skill xp), says a timed task is done once staff approve a posted run when only timed tasks with a stored time within the limit are left, and says the rest are on the Tasks tab once every such task is done. Biggest drop shows the member's most valuable approved drop of the last 30 days with the boss or activity it came from (left out when the bot sends none) and its date, the whole value in the GE-style short form (such as 1.1b) and, only for a split drop, the member's own share; it says there was no drop worth points when the bot sends none, and is left out when the bot is too old to send the field. Clan ranking under the points shows the member's place by points as "Clan ranking #14 of 182" with a trophy, says "Clan ranking after your first points." while the member has no points, and is left out when the bot is too old to send the field; the **Show clan ranking** setting (on by default) hides the row for that member only, on their own computer. Right after the bot records one of the member's posts that waits for staff, the open panel asks the bot again with `?fresh=1`, so the post shows once the bot's next read of the sheet has it, usually within seconds. **Tasks** lists every task of the clan per tier in the order of `order`, from both `tasks` and `botTasks`. **Events** shows the running Wise Old Man competitions, and a "No active" card for BOTW, SOTW or ROTM while none runs; that card is left out while a running event has the kind or is titled after it, such as "BOTW - Obor". Standings the bot has not read yet say "Standings are loading", and say "Standings could not be fetched" when the bot sends `resultsFailed` (Wise Old Man could not be read) or the bot itself cannot be reached.

The numbers come from the bot: while the panel is open and the member is logged in, the plugin sends a `GET` request to `/api/v1/me` beside the address in **Clan bot URL**, with the header `Authorization: Bearer <clan token>` and nothing else. It asks when the panel opens and its last answer is a minute old and then every minute while it stays open. The panel header counts down to the next update ("Updates in 35s"), says "Updating..." while the bot answers and "Not updating" when the bot cannot be asked. Nothing is asked while **Enable posting** is off, without a token or a usable bot URL, or while logged out. A bot from before the panel answers `404`, and the panel then says the bot does not support it yet.

Pressing **Ask staff for a rank up** sends one `POST` request to `/api/v1/rankup` beside the address in **Clan bot URL**, with the header `Authorization: Bearer <clan token>` and the body `{}`. It is only sent when the member presses the button, under the same conditions as the requests above, and never a second time while the first is on its way. The bot answers JSON with `status` (`sent` or `refused`) and a `message`. A `sent` message goes to the game chat; a refusal, and the message of a `401`, `429`, `500` or `503`, goes to the chat in red. A bot from before rank-up requests answers `404`, and the panel then opens `rankUpUrl` instead, or names `rankUpChannel` in the chat without one. A bot that cannot be reached or an answer that cannot be read is said in the chat in red. Redirects are never followed.

What the Tasks tab shows for a task follows from its fields, so a new task or tier needs no plugin release:

| In the config | What the panel shows |
|---|---|
| The tier | Which tier button the task is under |
| `description` | The line under the name |
| `once`, or an `EQUIP`, `HOLD`, `XP:` or `CLOG_COUNT` trigger | A one-time task with its points |
| None of those | A repeatable task with how many times the bot approved it. A task in `botTasks`, or one whose trigger this plugin version does not know, is repeatable only with `"once": false` written on it and one-time otherwise |
| `maxTime` | The stored best time against the limit |
| `minXp` | An experience bar |
| `minCount` | A collection log slots bar |
| `items` with `required` above 1 on a `CLOG` task | How many of the items are logged |
| A `DROP` trigger | Not listed, since drops are paid by value and show under the member's point categories |

A tick always comes from the bot's approved posts, matched by tier and task name, so a task submitted by hand ticks too, and so does a task whose trigger this plugin version does not know.

## Extra fields

| Field | Meaning |
|---|---|
| `maxTime` | Only counts when the time is at or under this, for example `"1:00"` |
| `timeType` | `"total"` (default) uses the total completion time in ToB, ToA and the Fractured Archive, `"challenge"` uses the time inside the rooms in ToB and ToA. The Fractured Archive prints only a total time. Other content prints a single time, which is used either way |
| `teamSize` | Only counts with exactly this many players |
| `minKillCount` | Only counts from this kill count on, for example `2` for a second Infernal cape |
| `clanOnly` | For `RAID:`, `KILL:`, `CA:` and `LOOT` tasks. `true` requires everyone in the party, or everyone around you outside raids, to be a clan member. A `LOOT` task only counts at a raid chest or an instanced boss, never on an open world. Otherwise being in the clan yourself is enough. A clan-only task is only judged live, never from the game's records, since who was in the team cannot be told afterwards |
| `items` | Item names for `CLOG`, `LOOT`, `EQUIP` and `HOLD` |
| `required` | How many different items from `items` are needed. Defaults to 1, meaning any one of them. Every one-time task (`once: true`) is also judged on the whole collection log each time the player opens it, so items owned before the plugin was installed count, which is how `Pet Hoarder` and an already owned cape or pet are detected. A task completed by a single item is posted with that item named. A repeatable task is only judged per new item, since the whole log would complete it again at every opening |
| `sources` | For `LOOT`. Loot sources that count, as named by the Loot Tracker. Leave out to accept any source |
| `minValue` | For `DROP`. Minimum value of a single item in gp, at Jagex's Grand Exchange guide price (the price source the in-game drop broadcast uses, whatever the member set in RuneLite) |
| `valuePerPoint` | For `DROP`. Points are the item value divided by this, rounded to the nearest whole number with .5 rounding up, so 4.4M gives 4 and 4.5M gives 5 points |
| `includeStackable` | For `DROP`. `true` also counts stackable items, valued as the whole stack. Defaults to `false` |
| `singleStackableCounts` | For `DROP`. `true` counts a stackable item when exactly one dropped and that one is worth at least `minValue`, such as a Venator shard; a pile of more than one still never counts, also when it lands as several stacks of the same item from one kill. Works for every stackable item without a list. A single noted item is stackable too, so it counts the same way: one item worth at least `minValue` is one drop. `includeStackable: true` wins and counts piles too. Defaults to `false` |
| `minLevel` | For `DELVE`. Minimum delve level |
| `minXp` | For `XP:`. Experience needed |
| `minCount` | For `CLOG_COUNT`. Collection log slots needed |

## Event buy-ins

```json
"buyIns": { "ranks": ["Captain", "General"], "minimum": 10000000 }
```

`ranks` are in-game clan titles, matched like names (ignoring case). A member whose title is listed is asked after a trade when the other side is in the clan and gave more than 0 and at least `minimum` gp in coins and platinum tokens (platinum counts 1,000 gp each), less any coins and platinum the member gave back as change in the same trade. The bot checks the member's rank again against its own minimum rank for buy-ins and refuses a buy-in from a lower rank, so the bot's setting decides; list the titles of that rank and higher here, or members are asked about buy-ins the bot then refuses. An empty list, or no `buyIns` at all, switches buy-ins off. A `minimum` that is not a whole number counts as 0, so every trade with a clan member is asked about.

The plugin first asks the bot which events collect buy-ins right now (`GET` the address beside **Clan bot URL** ending in `buy-in-events`, with the clan token). No events or an old bot that answers `404` means no question. When the bot cannot be reached, answers with another error or with something that is not a list, no window opens either, but the trade is kept in the box at the top of the side panel with the reason, so it can be answered once the bot is back. The reason names a `401` as the token not accepted and a `429` as the bot being busy. Gp given away has no minimum of its own, so while the bot cannot say whether a payout list is open it is only kept from the clan's buy-in `minimum` up. Otherwise a small window asks "Muse gave you 100m. Was this a buy-in?" with one button per event, and No. When the partner's own title is also listed, each event has two buttons: the buy-ins they were holding (passed on to you) or their own buy-in. Closing the window without an answer keeps the trade in a box at the top of the side panel with an Answer button. With **Show side panel** off, the game chat says how many trades wait whenever one is left waiting and once after each login from the login screen (not after a world hop or a reconnect), since only the panel can answer them. Answer asks the bot for the events again, so the buttons are the events taking buy-ins at that moment; when the bot answers that none does, the window says so and only offers No. When the bot cannot be reached or does not answer with a list, no window opens: the trade stays in the box with the reason, so a real buy-in is never dismissed with No only because the bot was away. Unanswered trades are kept in the plugin settings of the RuneLite profile, so they survive a restart, and are forgotten after 14 days. Each account's trades sit under their own keys (`unansweredTrades.<account hash>`, and `unansweredTradesGivenAway.<account hash>` for gp given away), and a client only rewrites the keys of the account the trade was made on. RuneLite never reloads what another client on the same profile wrote, so this is what keeps a main and an alt open side by side from removing each other's trades. Trades kept under the single `unansweredTrades` and `unansweredTradesGivenAway` keys of an earlier version move to their accounts' keys at the first start. Only the partner's name, the gp, whether the partner's title is listed, the member's account and the time of the trade are kept there, never the token or the events. The window never takes the keyboard from the game.

An answer is sent as a post of kind `buy-in` with the fields `Member` (the trade partner), `Gp`, `Event` (the bot's event id) and `Kind` (`buy-in` or `passed-on`). `at` is when the trade was accepted, also when the answer comes days later, and the `nonce` is derived from the trade, so every answer to one trade carries the same one. The bot adds it to the event's buy-in list in Discord, where staff approve it.

A buy-in follows the same rules as every post: it is only sent while **Enable posting** is on, the token and a usable **Clan bot URL** are set, the profile syncs and the member is on a main game world, and it goes to the address and token set when the answer is given. Unlike other posts it is never kept for an automatic retry. The trade leaves the side panel when the bot answers `recorded` or `duplicate`, or the member answers No. When posting is off, the bot cannot be reached or the bot refuses (for example a list that closed in the meantime), the trade stays in the panel with the reason in red, and the member answers again later; the reason goes away when that trade leaves the panel. The bot recognises a buy-in it already has by the nonce. That also means that when the first answer reached the bot but its reply was lost, a second answer that picks another event is answered `duplicate` and the buy-in stays under the first event; staff move it in Discord if that was wrong.

## Activity feed and personal bests

Besides tasks and drops, the plugin sends the bot an activity feed: one post per new collection log item (`clog`), one per combat achievement (`ca`), a `status` post whenever progress changes (combat achievement counts per tier, points and tier status, collection log slots in total and per category), a `ca-snapshot` with every completed combat achievement, and a `clog-snapshot` with every owned item when the player opens their collection log. New personal bests are posted with a screenshot, and every boss kill faster than the plugin has seen for that team size is posted the same way (the game keeps one PB per boss, the plugin keeps one per scale). The plugin does not post a time the game only remembers from before. A `pb-snapshot` carries every personal best RuneLite has stored for the account, for the members hub, except the Tombs of Amascut: RuneLite stores the challenge time there while the clan ranks the total, so the plugin leaves those out and sends the total record the game prints after each raid instead, remembered per account, mode and team size (read from the game's party slots, as RuneLite does) and only on main game worlds and keyed like RuneLite's keys with ` total` added, for example `tombs of amascut expert mode 3 players total` or `tombs of amascut solo total`. Each entry is `boss`, `seconds` and `time`. Status and snapshots are checked at every login, including world hops, but only sent when their content differs from what the bot last accepted for that account, so a quiet account produces nothing. Personal best posts carry the team size and, in a `Party` field, the clan members in the team, so the bot can seed one leaderboard row per member; nobody outside the clan is ever named.

## What a post looks like

Every post is a `multipart/form-data` request to the address in the member's **Clan bot URL** setting (https, or http only to `localhost` or `127.0.0.1` for testing) with the header `Authorization: Bearer <clan token>`, a JSON part named `post` and, for tasks, drops and new personal bests, a PNG part named `screenshot`. The JSON carries `kind` (`task`, `drop`, `pb`, `clog`, `ca`, `status`, `clog-snapshot`, `ca-snapshot`, `pb-snapshot` or `buy-in`), a `nonce` of 16 hex characters that makes a retry safe, the `account` the post was made on, `at` (when it happened, ISO 8601), `accountHash` (the game's own id for the account, the same after a rename; left out of a post made in the first ticks after login, before the game has reported it), the `fields` of that kind (`Task`, `Tier`, `Points`, `Item`, `Source`, `Party`, `Clan team`, `Without clan members`, `Value in M`, `Boss`, `Time`, `Time type`, `Team size`, `New`, `Stored best` and so on) and, for snapshots, the `entries`. The bot answers with JSON: `status` is `recorded`, `awaiting` (the bot asked the member something in Discord), `duplicate` or `refused`, with a `message` the plugin shows in the game chat. A `refused` answer also carries the bot's `reason`. A `recorded` answer to a `pb` post that the bot kept off the board may carry `noteKind`: `under-minimum`, `not-faster`, `outside-top-three` or `already-rejected` keep its message out of the chat when the member's **PB answers** setting is **Hide too slow** (the default, stored as `SENT_FOR_REVIEW_ONLY`), and any other value, or none, shows it. Under **Hide too slow** only those too-slow notes are hidden: the receipt for a PB sent for review and every other note still show. **All** shows every answer to a `pb` post. **None** hides the receipt and every note for a `pb` post. Whatever the setting, a `refused` answer (including the notice for a `413`, which asks the member to submit by hand), an `awaiting` answer and the setup warnings (token, address, unreachable bot) always show. Answers to other kinds of posts always show. A refused snapshot or status is sent again the next time it is due. A refused post of a one-time task only closes the task when the reason is that the member already holds it (`you already have it approved.` or `it is already awaiting review.`); any other refusal, such as a name not listed in the clan sheet or a rank too low, reopens the task so it posts again once the member's setup is fixed, at the earliest after the next login (a collection log task from its next new item, or when the log is next opened). A `401` means the token is not accepted: the post is kept, the member is told once per login, and the retries resume when a new token is pasted. A `413` means the screenshot is too large: the post is dropped and the member is told to submit it by hand, since a review without the screenshot is no review; a one-time task is reopened like after any other refusal. A `429` or `5xx` keeps the post for a retry later, and the retry carries the same screenshot. A `404`, a redirect or a host that cannot be reached also keeps the post, and the member is told once per login to check the Clan bot URL; redirects are never followed. Any other `4xx` drops the post and shows the bot's message, since sending it again would fail the same way, and reopens a one-time task in the same way.

The screenshot is the RuneLite window as it was when the task completed, with three member settings applied for that one frame, all on by default. **Show game chat in screenshots** opens a closed chatbox, or one on a tab other than All or Game, on the All tab (the Game tab when player chat is shown), so the game's kill count, time, personal best and drop lines are in the picture. **Hide player chat in screenshots** leaves every line written by a player out of the chatbox and the split private chat (public, private, friends chat, clan, guest clan and group chat, the member's own included) the way RuneLite's Chat Filter does, while game messages, clan broadcasts such as drops and the plugin's own messages stay. **Hide private messages** hides the split private chat above the chatbox as a whole, which also covers friends' login notices. Right after the frame the chat is rebuilt and the member's tab or closed chatbox is put back, so the member sees the chat change for that one frame, a short flicker, most visible when the tab is switched. This is expected; turning **Show game chat in screenshots** off leaves the tab alone and only the player lines blink; if no frame comes within a second, it is put back anyway and a frame drawn after that is not used, since it may show the chat. The plugin then prepares the chat again for another frame, and after three tries the post goes without a screenshot. Nothing is changed while logged out, a logout or world hop during the frame leaves the chat to the game, and turning the plugin off puts the chat back at once. A task judged from the game's own records (the whole collection log, the completed combat achievements, a stored personal best, or a threshold such as worn items, experience or collection log slots) is posted with the frame as captured, like any other post, and several tasks judged at once share one frame. Tasks judged at login wait until the welcome screen is closed, so the frame shows the game rather than that screen.

A post kept for a retry keeps its screenshot as a PNG file in the plugin's data folder (`.runelite/plugin-data/slay-clan/pending-screenshots`), named after the post's `nonce`. The file is deleted when the bot has answered the post or the post is pushed out of the full queue. The folder is shared by every RuneLite client and profile on the computer, so the plugin never deletes a file just because it does not know the post. At startup and whenever a screenshot is kept, files older than a week are removed, and when the folder holds more than 64 MB the oldest files go first. If the file is missing when the post is retried, the post is sent without a screenshot.

## How group tasks are checked

Tasks with `clanOnly` require that everyone in the party is a clan member. Raids read the whole party, including members who died or stand far away: Chambers of Xeric from the raid side panel, Theatre of Blood, Tombs of Amascut and the Fractured Archive from the party list. When the party cannot be read, the players currently visible are used. Chambers of Xeric additionally compares the names with the team size from the completion message, and the Tombs of Amascut and the Fractured Archive with the party slots the game keeps; fewer names than that and nothing is posted, since the missing players cannot be checked against the clan. Outside raids there is no party, so every player around you counts. A `clanOnly` boss task therefore only works at instanced bosses. A raid or boss task done in an instance also names the clan members in the team in a `Party` field, so staff see who was there; outsiders are never named, and nobody is named outside an instance, where the players around are bystanders. Each player with the plugin still posts their own completion with their own token, so a raid with two plugin users produces two posts, one per person.

Loot is judged by the team the same way personal bests are. At a raid's reward chest the team is the raid party, read and checked as above: Chambers of Xeric keeps the team size from its completion message until the raid is left, and the Tombs of Amascut and the Fractured Archive count their party slots. The Theatre of Blood keeps no count of its own, so there the party list is taken as read. A party where nobody could be found is never a known team. At any other source it is the players in the instance, or the member alone when the Nightmare's team size says solo. On an open world nobody can tell the team from bystanders, so there is no team.

- A `LOOT` task with `clanOnly` posts only when the team is known and everyone in it is a clan member, so a solo kill in an instance counts and open world loot never does. When the party cannot be read in full, as far as the game's own count shows, nothing is posted. The post names the clan members in a `Party` field like a raid task post. A `LOOT` task without `clanOnly` posts whoever was in the team, with no `Party`.
- A `DROP` post is always made. When the team is known it carries `Party`, the clan members in the team including the member themselves (also when alone, and left out only when no clan member could be named), and `Clan team`, `yes` when everyone in the team is a clan member and `no` otherwise. When the team is not known both fields are left out. Outsiders are never named.
- A `DROP` post with a known team in an instance also carries `Without clan members`: `yes` when no clan member besides the member was seen in the instance since the plugin saw the member enter it (also one who died or left before the kill) and the team's clan members are the member alone, `no` otherwise. Players outside the clan do not count, except when one of them hurt the same monster as the member within `clanMemberNearbyMinutes`: that may be a clan mate on an account outside the clan, so `yes` is then left out. A raid chest is exempt from that, since teammates always hurt the same monsters there; its party list alone decides, and a clan mate on an account outside the clan then counts as a stranger. Clan members are recognised from the clan's member list in the game, the same way as for `Clan team`, and only `yes` or `no` is sent, never who was seen. With `yes` the bot sends the drop to review as received on the member's own, without asking for splitters. The field is left out when the member logged in, hopped or turned the plugin on while already inside one, when a player there could not be checked against the clan, and in the first game tick inside, before the players already standing there have been read, since the players seen before are then unknown; the bot then asks as before. It is also left out in an instance entered within `sameFightMinutes` (10 unless the clan config says otherwise) of leaving (or logging out of) one where a clan member, or a player who could not be checked, was seen: that may be the same fight after a death, and what happened in it meanwhile is unknown. Otherwise leaving the instance forgets it. Going straight from one instance into another, such as from a player owned house into a boss instance, counts as one instance: a clan member seen in the first still gives `no` in the second. After a lost connection the field is also left out for the rest of that instance, since players who came and went meanwhile were never seen; the lost connection alone does not hold back the next instance for `sameFightMinutes`. A clan member who was in the kill but never in view is added by staff on the review post with Edit splitters.
- A `DROP` post from outside an instance names no team, except a Nightmare kill the game counted as solo, but carries `Without clan members`: `yes` when the plugin has watched for `clanMemberNearbyMinutes` (5 unless the clan config says otherwise), no clan member was in view during that time and nobody else hurt a monster the member hurt. Otherwise the field is left out and the bot asks; `no` is never sent from there. The watching starts over when the plugin is turned on, after logging out and after a lost connection, not after a world hop. A raid chest opened outside the raid never says `yes` this way. A reward opened long after the kill, such as an unsired, is judged by who was near when it was opened. A drop known only from the collection log leaves the field out too, since its source is unknown.

Loot from other players (PvP) and from loot keys is never counted for `DROP` or `LOOT` tasks.

An item worth at least `minValue` that is not posted, for example a stackable item while `includeStackable` is `false`, or a pile of a stackable item while only `singleStackableCounts` is `true`, leaves a line with the item, its value and the reason in RuneLite's `client.log`.

## Untradeable pieces

Many valuable items drop as untradeable pieces without a Grand Exchange price, such as the Noxious halberd's point, blade and pommel or the Desert Treasure II vestiges, so a `DROP` task never posts them. Each entry in `pieceDrops` names such pieces and the finished item they become. A piece is priced at the moment of the drop as the Grand Exchange guide price of the finished item divided by `pieces`, then judged with the entry's `minValue` and `valuePerPoint` exactly like a tradeable drop and sent as a `drop` post with that value in `Value in M`, so the bot scores it like any other drop.

`pieceDrops` is a list of its own, in the same two forms as `tasks`, because plugin versions from before it never read it: publishing it cannot make an older plugin post a drop twice or send a task post the bot refuses. Those versions simply do not post pieces.

| Field | Meaning |
|---|---|
| `id` | Required, and not used by any task, bot task or other piece drop |
| `items` | Required. The pieces, matched like a `LOOT` task's items |
| `sources` | Optional. Loot sources that count, as for `LOOT` |
| `valueOf` | Required without `points`. The tradeable item the pieces make, for example `"Noxious halberd"`. It must be the item's whole name as RuneLite knows it; only case and apostrophes may differ, so `"Ultor ring"` never matches `Ultor ring (i)`. When several items share the name, the one with the lowest id is used |
| `pieces` | Required without `points`. How many pieces make that item, a whole number of 1 or more |
| `valuePerPoint` | Required without `points`, above 0. As for `DROP`, applied to the piece's share |
| `minValue`, `includeStackable`, `singleStackableCounts` | Optional, as for `DROP`, applied to the piece's share |
| `points` | Optional. Above 0 the piece is posted as a task worth these points, like a `LOOT` task, instead of as a drop, for pieces whose share would be uneven. `valueOf`, `pieces` and `valuePerPoint` are then not needed |
| `name`, `tier` | Required with `points`, as for a task; the bot needs that name and tier in SC Clan Tasks. In the grouped form the group name is the tier |

- A piece is an item without a Grand Exchange price, which is exactly what a `DROP` task can never post. An item in `items` that has a price is left to the `DROP` task, so the two never post the same item.
- Each piece is claimed by the first entry that names it. A later entry naming the same item never sees it, whether it posts drops or a task, and RuneLite's debug log names such overlaps when the config is read.
- A `LOOT` task and a piece drop naming the same piece both act on it: the member gets a task post from the `LOOT` task and a drop post from the piece drop.
- `clanOnly` is ignored on a piece drop without `points`; the drop post names the team like any other drop.
- Every piece needs a row in the bot's SC Items sheet, since the bot refuses a drop whose item is not listed there.
- When the finished item has no Grand Exchange price, usually a misspelled `valueOf`, the piece is not posted and RuneLite's `client.log` names the `valueOf` to check.
- An entry that cannot be read or lacks a required field is left out on its own; the rest of the config still loads. Piece drops are always repeatable, so `once` is ignored.
- `valueOf` and `pieces` written on an entry of `tasks` or `botTasks` are ignored.
- Piece drops are not clan tasks: the side panel does not list them and they are never judged from the game's records.

```json
"pieceDrops": [
  {
    "id": "noxious-halberd-piece",
    "name": "Noxious halberd piece",
    "items": ["Noxious point", "Noxious blade", "Noxious pommel"],
    "valueOf": "Noxious halberd",
    "pieces": 3,
    "minValue": 1000000,
    "valuePerPoint": 1000000
  },
  {
    "id": "ultor-vestige",
    "name": "Ultor vestige",
    "items": ["Ultor vestige"],
    "valueOf": "Ultor ring",
    "pieces": 1,
    "minValue": 1000000,
    "valuePerPoint": 1000000
  }
]
```

A vestige is valued at the whole ring, although the ring also takes an icon and three Chromium ingots. The Bellator, Magus and Venator vestiges follow the same pattern with their own rings.

## Thresholds and equipment

An `EQUIP`, `HOLD`, `XP:` or `CLOG_COUNT` task is posted as soon as the plugin sees the condition met, also when the player reached it before installing the plugin. These tasks are always posted at most once.

## Tasks done before the plugin

A one-time task is posted for work done before the plugin was installed whenever the game itself remembers it, so a member who installs the plugin late still gets the tasks the clan can verify:

- Collection log tasks (`CLOG`) are judged on the whole log each time the player opens it.
- Combat achievement tasks (`CA:`) are judged on the game's list of completed achievements after login.
- Raid and boss tasks (`RAID:` and `KILL:`) are judged on the personal bests RuneLite stores after login; a stored best proves the kill, and a task with `maxTime` needs the best within it. RuneLite stores the time the game prints without a "total" prefix: the room time in the Theatre of Blood and the Tombs of Amascut, so only a `timeType: "challenge"` task is judged there, the one duration in the Chambers of Xeric, and the total time in the Fractured Archive. A raid best is stored per team size, so a task with `teamSize` is only judged by a best stored for exactly that size; a best stored for a range like "11-15 players" or a boss best, which carries no team size, only matches a task without `teamSize`. A task with `minKillCount` is left to the live run.
- Threshold tasks are posted at the first check, see above.

A `clanOnly` task is never judged this way. Repeatable tasks, `LOOT`, `DROP`, `PET_DUPLICATE`, `DELVE` and `CONTRACT:` tasks come only from the live game.

The judgement runs a few seconds after login, once the game has reported the clan, and the first judgement of an account's achievements or personal bests counts every satisfied task, also one the plugin had already marked done, so a member whose earlier post was refused gets it posted again. The bot refuses a task the member already holds, which the plugin reports once in the chat and then remembers. A task posted or refused earlier in the same login is not posted again. Later judgements only post tasks that are still open.
