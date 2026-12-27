# Changelog

What changed in the Slay Clan plugin for members and staff, newest first. Entries before 2026-10-23 are not recorded here.

## Unreleased

Everything below is on main and ships with the next Plugin Hub update. The bot changes it relies on deploy first. Posts made with it show plugin version 1.6.0.

### Added

- A Slay Clan side panel in the RuneLite sidebar with your rank, points, the next rank, clan tasks, events and your posts, with a setting to turn it off (#24)
- The Me tab shows Your posts, Recent decisions, Not sent, Closest to done, Biggest drop of the last 30 days and your place in the clan, with a setting to hide the place (#37, #38, #39, #40, #41, #42, #46, #56)
- Ask staff for a rank up from the side panel once you have the points, with the EHB or EHP you have shown under the requirement (#45, #50, #54, #57, #63)
- Drops you must answer in Discord, such as who you split with, show first under Your posts with a link to the post (#37)
- The Events tab shows running events with the top three, your place and the time left, and a card says when no event of a kind runs (#53)
- A question after a gp trade asks whether it was an event buy-in, or a payout when you gave gp, for clan ranks the clan lists, and a trade you do not answer waits in a box in the side panel (#47, #49)
- Staff get a Staff tab with their buy-ins, clan cash, buy-in and payout lists and waiting posts, and a question whether a gp trade was clan cash (#58, #59, #60, #61, #62, #64)
- A setting for which personal best answers show in the chat, with too slow ones hidden by default (#21, #48)
- Drops from sources the Loot Tracker never reports, such as the Grand Hallowed Coffin, are posted from new collection log items and from reward containers the clan lists (#22)
- A single stackable drop worth the minimum counts when the clan switches it on (#43)
- Yama contracts are posted from the game's fulfilled message (#26)
- A drop from an instance where you saw no other clan member is sent as on your own without a question (#44)
- A drop outside an instance, such as from the Barrows chest, is also sent as on your own without a question when no clan member was near you in the last 5 minutes and nobody else hurt your monster (#72)
- Private messages are hidden in posted screenshots when Split friends private chat is on in the game settings, with a setting to turn it off
- Player chat is hidden in the screenshot frame and a collapsed chatbox is opened for it, then your chat is restored (two new options, on by default) (#12)
- Posts one-time tasks you did before installing the plugin when the game remembers the work, such as combat achievements and raid and boss personal bests (#11)
- Loot tasks can be clan only, which needs a full clan team at a raid chest or an instanced boss, and drops from there tell the bot which clan members were in the team (#12)
- Posts send the plugin version and short problem codes so staff can see what went wrong, and you get a red chat line when a screenshot fails (#15)
- A valuable drop that is not posted leaves a line in the RuneLite log saying why (#12)

### Changed

- Task descriptions, order and the clan ranks come from the clan config (#23)
- Untradeable pieces are priced from the finished item (#25)
- A new collection log item takes its id from the item received with it (#27)
- Loot from sources the clan config lists, such as tarnished items, is never posted (#51)
- Screenshot uploads to the clan bot get a minute before they time out (#20)
- Recorded answers from the bot show in the normal chat colour and problems in red (#65)
- Threshold tasks such as equip, hold, XP and collection log count post on the first check after login (#11)
- The collection log is captured slot for slot, so items that share a name such as Graceful pieces, Ancient pages and Chompy hats are counted separately (#13)
- Each collection log snapshot says whether it matches the game's own count, and an incomplete capture is tried again at the next openings (#13)
- Tombs of Amascut total times are sent per mode and team size instead of the challenge time (#12)
- Drops are priced at the Grand Exchange guide price, like the in-game broadcast (#12)
- Retried posts keep their screenshot (#12)
- The retry queue is kept per game account, so two clients on one RuneLite profile no longer resend each other's posts (#14)
- A personal best time the game only remembers from before is no longer posted as a new personal best (#12)
- Posts are no longer sent on Deadman, Leagues, Fresh Start, speedrun, tournament and beta worlds, and posts waiting for a retry go out when you are back on a normal world
- Your fastest kill record starts over when the clan starts a new PB season
- Posts include the game's own account id, which stays the same after a rename, so the bot can tell a main from its alts
- The RuneLite log names who was not found in the clan list when a clan only task is not posted (#71)

### Fixed

- Gauntlet personal bests no longer come out black, since the plugin waits for the area to load before the screenshot (#52)
- A post the bot refused is no longer treated as delivered, so refused snapshots are sent again and a refused one-time task can post again, for example when a new member is not yet in the clan sheet (#10)
- Tombs of Amascut clan only tasks post nothing when fewer team members can be read than the game's party slots hold (#12)
- Tasks judged at login wait until the welcome screen is closed so the screenshot shows you in the game (#12)
- A mistyped PB season date in the clan config no longer breaks posting
- Clan members whose name the game stores with a different kind of space are found in the clan list, so raids and personal bests with them post for the whole team (#71)

## 2026-11-16 (8ae27cb)

Plugin Hub release (runelite/plugin-hub#19662). Covers everything on main up to commit 8ae27cb. Posts from this release carry no plugin version.

### Added

- First release of the Slay Clan plugin with clan tasks, drops, personal bests, collection log and combat achievements posted to the clan bot for review
- Posts go to the clan bot over HTTPS with a personal token instead of Discord webhooks
- The bot address is a plugin setting and posts are never sent anywhere else
- Raid and boss task posts name the clan members in the team and every group task is clan only
- One-time collection log tasks are judged on the whole log when it is opened, and single item tasks name the item
- Posts carry the in game name of the account that made them

### Changed

- The plugin waits a minute for the bot's answer since the bot writes the sheet before answering
- The current best reported for the board is kept out of the chat
- A post whose screenshot is too large is dropped instead of being sent without one

### Fixed

- A Fractured Archive run posts nothing when fewer names are read than the game's party slots hold
- You get one chat warning per login when the token is not accepted
