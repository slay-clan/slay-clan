# Slay Clan

Posts your completed Slay Clan tasks to the clan Discord for you. Finish a clan task, like a clan raid, a speed kill, a new collection log item or a valuable drop, and the plugin sends it with a screenshot. Staff approve it as usual.

## Getting started

![The plugin's settings panel](docs/images/settings.png)

1. Install **Slay Clan** from the Plugin Hub.
2. Paste the config URL and the bot URL from the clan Discord into **Clan config URL** and **Clan bot URL**. Ask staff if you cannot find them.
3. Run `/plugin token` in the Slay Clan Discord and paste the answer into **Clan token**. Keep it to yourself. If it leaks, run the command again and the old one stops working.
4. Turn on **Enable posting**.
5. Log in to RuneLite with a **RuneLite account** and turn on **Sync** for your profile, so the plugin remembers which one-time tasks it already posted across your accounts and computers.
6. In the game settings, turn on **Collection log - New addition notification**.
7. Keep the built-in **Loot Tracker** plugin on.
8. Open your **collection log** once, so the plugin can post the collection log tasks you already have.

Points go to your main when you play on an alt. Using several RuneLite profiles? Fill in the settings in each.

## What gets posted

- **One-time tasks** the first time you complete them, and **repeatable tasks** every time.
- **Group tasks** only when everyone in the party is in the clan. Each player with the plugin posts their own.
- **Valuable drops** at the Grand Exchange guide price. The bot asks you in Discord who you split with. When no clan member was near you and nobody else helped with the kill, the drop goes straight to review as received on your own.
- **Drops the Loot Tracker misses**, such as the Grand Hallowed Coffin, and untradeable pieces priced from the finished item.
- **Personal bests** with a screenshot. The bot decides what makes the board.
- **Activity** such as new collection log items, combat achievements and your progress, for the members hub. These give no points on their own.

Stackable items, PvP loot and loot keys never count. A single stackable item such as a Venator shard can count if the clan switches it on. Nothing is posted on Deadman, Leagues, Fresh Start, speedrun, tournament or beta worlds.

![A clan task awaiting review in the clan Discord](docs/images/review-post.png)

## What is sent

Each post goes to the clan's bot with your token, your in-game name, the task and a screenshot of your RuneLite window. For that screenshot the plugin shows the game chat, so staff can see the kill count, time or drop, and hides every message written by a player. Your chat comes back right after, so it flickers once. **Hide private messages** also hides the split private chat. If something went wrong with a post, it also carries the plugin version and a short code such as "screenshot failed". Nothing else is sent.

If the bot cannot be reached, the post waits in `.runelite/plugin-data` and is sent later. Posts older than a week are dropped and the plugin tells you at login.

## In the chat

The bot answers at once and the plugin tells you in the game chat.

- The normal chat colour means the post was recorded or waits for your answer in Discord.
- Red means it was not sent or something needs fixing. The line says what.

**PB answers** decides how much you hear about personal bests. **Hide too slow** (the default) leaves out notes about times that would not count. You are always told when something needs fixing.

## The side panel

The Slay Clan button in the RuneLite sidebar opens your numbers from the clan's bot. While it is open, the plugin asks the bot for them with your token at most once a minute. Turn it off with **Show side panel**.

### Me

![The Me tab with rank, points and the boxes below](docs/images/panel-me.png)

Your rank, points and place in the clan, the next rank, your posts, recent decisions by staff, posts the plugin skipped and why, the tasks you are closest to finishing and your biggest drop of the last 30 days. **Show clan ranking** hides your place.

### Rank up

![The Ready to rank up box with the Ask staff for a rank up button](docs/images/panel-rank-up.png)

When you reach the next rank, press **Ask staff for a rank up**. The box shows when staff are looking at it and their answer.

### Answer in Discord

![Your posts with a drop that needs your answer](docs/images/panel-answer-in-discord.png)

A post that needs your answer in Discord, such as who you split a drop with, shows first with a red needs you label. Click it to open it.

### Tasks

![The Tasks tab with a tier open](docs/images/panel-tasks.png)

Every clan task by tier, what you have done and your progress. **Hide done tasks** hides the ones you finished.

### Events

![The Events tab with a running boss of the week and a team event](docs/images/panel-events.png)

The running clan events with the top three, your place, the time left and a link to Wise Old Man.

### Staff

![The Staff tab for clan staff](docs/images/panel-staff.png)

Staff see a fourth tab with buy-ins and payouts, clan cash, the buy-in and payout lists and what waits for staff. A yellow dot means something waits for you.

## Event buy-ins

Only for ranks the clan has picked, and only if the clan uses it. When another clan member trades you gp, the plugin asks the bot which events take buy-ins. If any do, it asks you whether the trade was a buy-in. When you give gp to a clan member, it asks the same about payouts.

![A trade question in the side panel](docs/images/panel-trade-answer.png)

Nothing about the trade is sent unless you pick an event. Then the bot gets your name, the other member's name, the gp, the event and the time. Other items are never read. Answering No forgets the trade. An unanswered question stays at the top of the side panel for up to 14 days.

## What the plugin cannot see

- **Tasks done before you installed it**, unless the game remembers them in your collection log, combat achievements, personal bests, levels or worn items.
- **Tasks outside the game**, like events, SOTW, BOTW, recruiting and boosts.

Submit those by hand as before.

## Reporting a bug

Report it in the clan's bug report channel, or open an issue on [GitHub](https://github.com/slay-clan/slay-clan/issues). Include the task, what happened, when, a screenshot of the chat and the `SlayClan` lines from `%USERPROFILE%\.runelite\logs\client.log` around that time.

## For clan staff

Tasks and points live in a JSON file the clan hosts, so they change without a plugin update. Players pick changes up within about 10 minutes. Another clan can run the plugin with its own file and bot. See [docs/config.md](docs/config.md) and [docs/example-config.json](docs/example-config.json). The file holds no secrets. Staff revoke a member's token with `/plugin revoke`.

## Credits

Built for Slay Clan with help from [Claude Code](https://claude.com/claude-code).
