# Changelog

What changed in the Slay Clan plugin for members and staff, newest first. Entries before 2026-10-23 are not recorded here.

## Unreleased

Everything below is on main and ships with the next Plugin Hub update. The bot changes it relies on deploy first. Posts made with it show plugin version 1.6.0.

### Added

- Private messages are hidden in posted screenshots when Split friends private chat is on in the game settings, with a setting to turn it off
- Player chat is hidden in the screenshot frame and a collapsed chatbox is opened for it, then your chat is restored (two new options, on by default) (#12)
- Posts one-time tasks you did before installing the plugin when the game remembers the work, such as combat achievements and raid and boss personal bests (#11)
- Loot tasks can be clan only, which needs a full clan team at a raid chest or an instanced boss, and drops from there tell the bot which clan members were in the team (#12)
- Posts send the plugin version and short problem codes so staff can see what went wrong, and you get a red chat line when a screenshot fails (#15)
- A valuable drop that is not posted leaves a line in the RuneLite log saying why (#12)

### Changed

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

### Fixed

- A post the bot refused is no longer treated as delivered, so refused snapshots are sent again and a refused one-time task can post again, for example when a new member is not yet in the clan sheet (#10)
- Tombs of Amascut clan only tasks post nothing when fewer team members can be read than the game's party slots hold (#12)
- Tasks judged at login wait until the welcome screen is closed so the screenshot shows you in the game (#12)
- A mistyped PB season date in the clan config no longer breaks posting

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
