# Slay Clan

Posts your completed Slay Clan tasks to the clan Discord for you. Finish a task from the clan task sheet, like a clan raid, a speed kill, a new collection log item or a valuable drop, and the plugin sends it with a screenshot. Staff approve it as usual.

## Getting started

![The plugin's settings panel](docs/images/settings.png)

1. Install **Slay Clan** from the Plugin Hub.
2. Paste the config URL and the bot URL from the clan Discord into **Clan config URL** and **Clan bot URL**. Ask staff if you cannot find them.
3. Run `/plugin token` in the Slay Clan Discord and paste the answer into **Clan token**. It proves the posts are yours, so keep it to yourself. If it leaks, run the command again and the old one stops working.
4. Turn on **Enable posting**.
5. Log in to RuneLite with a **RuneLite account** (top right of the window) and turn on **Sync** for your profile in the profile panel. The plugin uses it to remember which one-time tasks it already posted, across your main, your alts and other computers.
6. In the game settings, turn on **Collection log - New addition notification**.
7. Keep the built-in **Loot Tracker** plugin on. It is on by default.
8. Open your **collection log** once, so the plugin can post the one-time collection log tasks you already have.

Points go to your main when you play on an alt. Tasks and points are managed by the clan, so there is nothing to update yourself. Using several RuneLite profiles? Fill in the settings in each.

## What gets posted

- **One-time tasks** (Social, PvM, Speed-chaser, Clogging) the first time you complete them.
- **Repeatable tasks** every time.
- **Group tasks** only when everyone in the party is in the clan. Each player with the plugin posts their own, and the post names the clan members in the team.
- **Valuable drops** with the item and its value, and from a raid or an instanced boss also the clan members in the team and whether the whole team was in the clan. The bot asks you in its approval channel who you split with, or press On my own. Only you can answer. The question is an Answer in Discord item, see [Answer in Discord](#answer-in-discord). A drop from an instance where the plugin saw no other clan member since you entered it, such as a solo raid or instanced boss, goes straight to review as on your own, and nobody asks you.
- **Personal bests** with a screenshot, plus your fastest kill per team size, since the game keeps one personal best per boss. The plugin does not post a time the game only remembers from before. The bot decides what makes the board. When the clan starts a PB season, the fastest-kill memory starts over with it.
- **Drops the Loot Tracker does not report**, such as the Grand Hallowed Coffin at the Hallowed Sepulchre. The clan lists those sources, and a new collection log item the Loot Tracker never reported is posted as a drop too. Untradeable pieces are priced from the finished item.
- **Activity**: new collection log items and combat achievements, your overall progress and your stored personal bests, including your Tombs of Amascut total records, for the members hub. These give no points on their own.

Drops are valued at the Grand Exchange guide price, like the in-game broadcast. Stackable items do not count, with one exception the clan can switch on: a single stackable item worth at least the drop minimum, such as a Venator shard, counts when exactly one dropped. A pile never counts. Loot from sources the clan lists as never counting, such as the tarnished items from the Maggot King, is never posted. PvP loot and loot keys never count.

Posts are only sent from main game worlds. Nothing is posted on Deadman, Leagues, Fresh Start, speedrun, tournament or beta worlds. Posts that wait for a retry go out when you are back on a normal world. A drop or post the plugin skipped on purpose shows under Not sent in the side panel with the reason, so you can see why it never reached Discord.

![A clan task awaiting review in the clan Discord](docs/images/review-post.png)

Each post goes straight to the clan's bot with your token, in-game name, the task and a screenshot of your RuneLite window. Staff check the game's own lines in it (kill count, time, personal best, drop), so for that one frame the plugin opens a closed chatbox, or one on another tab, on the All tab (the Game tab while player chat is shown) with **Show game chat in screenshots**, and leaves every message written by a player out of it with **Hide player chat in screenshots**: public, private, friends chat, clan, guest clan and group chat, including your own. Game messages and clan broadcasts stay. Your tab, your closed chatbox and your chat are back right after the frame, so the chat flickers once. That flicker is expected; with **Show game chat in screenshots** off the tab is never switched and only the hidden lines blink. If the game draws no frame in time, the post goes without a screenshot rather than with your chat in it. **Hide private messages** also hides the split private chat above the chatbox, with your friends' login notices, when "Split friends private chat" is on in the game settings. All three are on by default. When something went wrong with a post, it also carries the plugin version and a short fixed code about that post, such as "screenshot failed" or which resend delivered it, so staff can see it on the review post; if the screenshot fails you are told in the chat. These are codes only, never your logs, files or anything about other players. Nothing else is sent. A task judged right after login waits until you close the welcome screen, so its screenshot shows you in the game. The bot answers at once and the plugin tells you in the chat: sent for review, refused and why, or waiting for your answer in Discord. What you are told about a personal best is set with **PB answers**. **All** tells you everything. **Hide too slow** (the default) leaves out only the notes for a personal best that is under the board minimum, not faster than your time already on the board, outside your top three or a time staff already rejected, while the receipt and other notes still show. **None** leaves out the receipts and every note. Whatever you choose, you are always told when a personal best was refused and what to fix, such as a missing screenshot or a name not in the clan sheet, and when the bot waits for your answer in Discord. Tasks, drops and setup problems are always told.

## The side panel

The Slay Clan button in the RuneLite sidebar opens a panel with your numbers from the clan's bot. It has the tabs Me, Tasks and Events, and Staff for clan staff. While the panel is open and you are logged in, the plugin asks the bot for your numbers with your token, at most once a minute. The header counts down to the next update. It needs the same settings as posting and sends nothing but the token. Turn the panel off with **Show side panel**.

### Me

![The Me tab with rank, points and the boxes below](docs/images/panel-me.png)

The Me tab shows, from the top:

- Your rank, your clan points and your place in the clan by points. **Show clan ranking** hides the place for you only.
- Your accounts, with the main and your alts.
- The next rank with a bar for the points you still need, and a note when the rank asks for more, such as EHB or EHP.
- Your posts: what waits for your answer in Discord first, then what waits for staff, then what the plugin still has to send.
- Recent decisions: the last posts staff approved or rejected, with the points each gave.
- Not sent: the last drops and posts the plugin skipped on purpose, each with a short reason such as a stackable drop or a non-clan player in the team.
- Closest to done: the one-time tasks with a goal you are furthest along on, such as skill xp or collection log slots, each with a progress bar.
- Biggest drop of the last 30 days, with where it came from and your share when it was split.
- Points by category.

### Rank up

![The Ready to rank up box with the Ask staff for a rank up button](docs/images/panel-rank-up.png)

When you have the points for the next rank and meet any extra requirement, the bar turns green and a Ready to rank up box appears. Press **Ask staff for a rank up** to send the request to staff through the clan's bot. It is only sent when you press the button. The box then says the request is waiting for staff, and says so if staff rejected it. If the rank asks for EHB or EHP you do not have yet, the box stays away and the panel shows what is missing.

### Answer in Discord

![Your posts with a drop that needs your answer](docs/images/panel-answer-in-discord.png)

Some posts need an answer from you in Discord, such as the form that asks who you split a drop with. Those posts show first under Your posts with a red needs you label. Click one to open it in your browser.

### Tasks

![The Tasks tab with a tier open](docs/images/panel-tasks.png)

The Tasks tab lists every clan task by tier, with what you have done, the points each gives and a progress bar for tasks with a goal. Hover a task name to see it whole. **Hide done tasks** on the tab hides the ones you finished, and the plugin remembers your choice.

### Events

![The Events tab with a running boss of the week and a team event](docs/images/panel-events.png)

The Events tab shows the running clan events, with the top three, your own place, the time left and a link to Wise Old Man. A card says No active while no event of that kind runs. An event that gives a drop bonus says so.

### Staff

![The Staff tab for clan staff](docs/images/panel-staff.png)

Staff see a fourth tab. It shows the buy-ins and payouts you hold or still have to pay, the clan cash each staff member holds, the buy-in and payout lists and the posts that wait for staff. A yellow dot on the tab and on a box means something waits for you. After a gp trade with another clan member, staff are also asked whether the gp was clan cash, unless both accounts are your own.

## Event buy-ins

Only for clan ranks the clan has listed as collecting event buy-ins, and only if the clan uses this. When you accept a trade in which another clan member gave you gp, the plugin asks the clan's bot, with your token, which events take buy-ins right now. If there are any, a small window asks whether the trade was a buy-in. Nothing about the trade is sent unless you pick an event. Then the bot gets your in-game name, the name of the clan member you traded with, the gp you received, the event and the time of the trade, with no screenshot. Other items in the trade are never read, and coins or platinum you gave back as change are taken off the gp you received. Answering No sends nothing and forgets the trade.

![A trade question in the side panel](docs/images/panel-trade-answer.png)

Payouts work the same way in the other direction. When you accept a trade in which you gave gp to another clan member, whatever the amount, the plugin asks the bot which events have a payout list that staff approved. Only if there are any, a small window asks whether the trade was a payout. Nothing is sent unless you pick an event. Then the bot gets your in-game name, the name of the clan member you paid, the gp you gave, the event and the time of the trade, with no screenshot.

A question you close stays in a box at the top of the side panel, whichever tab is open, until you answer it, for at most 14 days. So does a trade made while the clan bot cannot be reached. With **Show side panel** off, the game chat tells you how many trades wait. Until then the plugin keeps the trade partner's name, the gp, your in-game name and the time in its settings in your RuneLite profile, which RuneLite syncs to your RuneLite account like every other plugin setting. It is removed as soon as the bot has the buy-in or you answer No. Like every post, a buy-in is only sent while **Enable posting** is on and you are on a main game world, to the bot address and with the token set at that moment. If it cannot be sent, the bot refuses it, or the bot cannot be reached to say which events are open, the trade stays in the box with the reason.

## Chat colours

The plugin tells you in the game chat what happened to a post.

- The normal chat colour means the bot recorded the post or waits for your answer in Discord.
- Red means the post was not sent or something is wrong, such as a refusal, a missing screenshot, a token the bot does not accept or a bot that cannot be reached. The line says what to fix.

## What the plugin cannot see

- **Tasks done before you installed it**, unless the game remembers them. Collection log tasks are checked against your whole log when you open it, combat achievement tasks against your completed achievements and raid, boss and speed tasks against your stored personal bests when you log in, and tasks for worn or held items, experience and collection log slots the first time the plugin looks. Clan-only tasks need the clan team present, so those count only live. Submit the rest by hand.
- **Tasks outside the game**, like events, SOTW, BOTW, ROTM, recruiting and boosts. Submit those by hand as before.

## Reporting a bug

Report it in the clan's bug report channel. Not in Slay Clan? Open an issue on [GitHub](https://github.com/slay-clan/slay-clan/issues). Include:

- **Task** that should have been posted
- **What happened**: nothing posted, wrong task, wrong points or posted twice
- **When**: date and rough time
- **Screenshot** of the chat from that moment (scroll up if needed)
- **Raid or boss**: team size, mode and who was there
- **Log**: the `SlayClan` lines from `%USERPROFILE%\.runelite\logs\client.log` around that time

The log says why a task was skipped, and a drop worth at least the clan's minimum that was not posted leaves a line naming the item, its value and the reason, such as a stackable item. Submit the task by hand in the meantime.

If the bot cannot be reached, the post is kept and sent again later with its screenshot, which waits in the plugin's folder under `.runelite/plugin-data` until the bot has answered and is then deleted. Each game account keeps its own waiting posts, so two clients on one RuneLite account never send or overwrite each other's. Posts older than a week are dropped, their screenshots are cleared the next time the plugin tidies its folder, and the plugin tells you at login so you can submit them by hand.

## For clan staff

Tasks and points live in a JSON file the clan hosts, so they change without a plugin update. Players pick changes up within about 10 minutes. The bot's address is a plugin setting each player fills in, so the plugin only ever sends to an address the player chose. Nothing is tied to Slay Clan, so another clan can run the plugin with its own file and bot. See [docs/config.md](docs/config.md) and [docs/example-config.json](docs/example-config.json).

The file's `ignoredContent` list switches a boss or raid off within minutes if its game messages ever post the wrong thing.

The file holds no secrets. Staff revoke a member's token with `/plugin revoke`.

## Credits

Built for Slay Clan with help from [Claude Code](https://claude.com/claude-code).
