# Menu layout - agent specification

**Source of truth for every page, modal and HUD slot the player can see.** Written 2026-09-25 from
Mateusz's `menu_layout.md` outline; the architecture behind it is `ui_and_graphics_action_plan.md`
in this folder. Change this file in the same change as the code it describes.

Status words, used in every table: **built** (works today), **planned** (specified, not built),
**placeholder** (built on purpose as an empty page with Back), **blocked** (specified, cannot be
reached until an open question is answered - the question is named).

## 1. How to use this file

- Every page, modal and HUD slot has an **id** of the form `UI:<path>`. The same id appears in the
  code as the javadoc line of the class that implements it and as the `id()` of its constant in
  `UiPage` or `HudSlot` (module `ui`). To find the code for a page:
  `grep -rn "UI:main/campaign" ui/src core/src`.
- Id grammar: `UI:` + lowercase path segments joined by `/`, kebab-case within a segment
  (`UI:main/proving-ground`). The enum constant is the last segment in upper snake case unless that is
  ambiguous (`UiPage.PROVING_GROUND`, `UiPage.ONLINE_JOIN`).
- `UiSpecTest` (module `ui`) reads this file, collects every
  `UI:` id in the tables of section 3 and section 7, and fails if one is missing from
  `UiPage`/`HudSlot` or if an enum constant has no row here. The doc and the enum cannot drift.
- Labels are never literals. Each label column is an i18n key in `assets/i18n/ui.properties`; the
  English copy after the key is the default text for that file.
- A **Do not build** cell is binding. It names the decision record that already rejected it.

Glossary words this file relies on (all in `docs/glossary.md`; the portrait arrives with stage 8 of
the plan): **page**, **modal**, **entry**, **selection**, **modality**, **letterbox**, **UI canvas**,
**top bar**, **bottom bar**, **scrim**, **paused banner**, **reticle**, **player panel**, **status**,
**proving ground**, **setup**; **terminal** and **dispatch** (stage 6), **tally** (7), **portrait** (8).
Words not used: *item* (say entry), *screen* for a page (a libGDX `Screen` is a class), *lobby* or
*match* (say session), *mount* (say crew / get on a turret), *arena* for the training mode (arena is
the rectangle a level is played inside), *focus* for the selected entry (focus is who the camera
keeps in shot).

## 2. Traceability to the original outline

| Outline | Becomes | Note |
|---|---|---|
| 1. MAIN MENU | `UI:main` | |
| 1.1 CAMPAIGN / 1.1.1 current scenarios | `UI:main/campaign` | Lists `Scenarios.ALL`, the whole registry (alpha-phase.md). |
| 1.2 ARENA / 1.2.1 placeholder | `UI:main/proving-ground`, `UI:main/proving-ground/upgrades` | Renamed 2026-09-25: *arena* is taken by the glossary. Built 2026-10-03 (G0060). |
| 1.3 PLAY ONLINE | `UI:main/online` | |
| 1.3.1 JOIN GAME / 1.3.1.1 | `UI:main/online/join` | The existing `JoinScreen`; restyled later. A room on the relay and its password line, G0103 (stage 6). |
| 1.3.2 HOST GAME / 1.3.2.1 | `UI:main/online/host` | WHERE, PASSWORD, OPEN, then the developer's scenario list whose confirm hosts. No lobby (G0038). |
| 1.4 OPTIONS / 1.4.1 placeholder | `UI:main/options` | Settings live in `assets/*.properties` in the alpha. |
| 1.5 EXIT | `UI:main/exit` | A confirm modal, so Back pressed once too often never quits. |
| - | `UI:connecting`, `UI:play`, `UI:play/pause`, `UI:play/leave`, `UI:play/result` | Not in the outline; needed to get into and out of a level. `UI:play/result` was the blocked `UI:play/game-over` until G0066. |
| - | `UI:main/controls` | Not in the outline; added 2026-11-13 by request: what every key and pad button does, shown and not changed. The PROMPTS switch added 2026-11-17 (visibility stage 5) - the one thing on it that changes anything. |
| - | `UI:main/missions`, `UI:briefing` | Built 2026-10-05 (missions ticket 08, G0065, stage 9): the day's three missions, RANDOM and ENTER CODE; the same page is a hosted session's briefing (G0101). Reworked 2026-11-19 by request: every entry writes into the code line and one START MISSION starts it; a refused code said as its last character lands. |
| - | `UI:play/pause/controls` | Not in the outline; added 2026-11-19 by request: `UI:main/controls` reachable from the pause menu. |

## 3. Page and modal table

| Id | Kind | Parent | Code anchor | Implemented by | Status |
|---|---|---|---|---|---|
| `UI:main` | page | - | `UiPage.MAIN` | `MenuScreen` | built |
| `UI:main/missions` | page | `UI:main` | `UiPage.MISSIONS` | `MenuScreen` + `MissionChoices` + `CodePicker` | built |
| `UI:main/campaign` | page | `UI:main` | `UiPage.CAMPAIGN` | `MenuScreen` + scenario list | built - shipped closed, its scenarios not listed (`graphic.ui.page.scenarios`) |
| `UI:main/proving-ground` | page | `UI:main` | `UiPage.PROVING_GROUND` | `MenuScreen` + `ProvingRows` + preview | built |
| `UI:main/proving-ground/upgrades` | page | `UI:main/proving-ground` | `UiPage.PROVING_UPGRADES` | `MenuScreen` + `ProvingRows` | built |
| `UI:main/online` | page | `UI:main` | `UiPage.ONLINE` | `MenuScreen` | built |
| `UI:main/online/join` | page | `UI:main/online` | `UiPage.ONLINE_JOIN` | `JoinScreen` / `JoinChoices` / `CodePicker` | built (on the canvas; the pad's letter picker) |
| `UI:main/online/host` | page | `UI:main/online` | `UiPage.ONLINE_HOST` | `MenuScreen` + scenario list | built |
| `UI:briefing` | page | `UI:main/online/host` | `UiPage.BRIEFING` | `MenuScreen` + `MissionChoices` + `CodePicker` + `Briefing` | built - `UI:main/missions` in host mode, with the room and its players (G0101); a joiner sees it too |
| `UI:briefing/leave` | modal | `UI:briefing` | `UiPage.BRIEFING_LEAVE` | `MenuScreen` | built - the host's Back while somebody has joined |
| `UI:main/controls` | page | `UI:main` | `UiPage.CONTROLS` | `MenuScreen` + `ControlsTable` | built |
| `UI:main/options` | page | `UI:main` | `UiPage.OPTIONS` | `MenuScreen` | placeholder |
| `UI:main/exit` | modal | `UI:main` | `UiPage.EXIT_CONFIRM` | `MenuScreen` | built |
| `UI:connecting` | page | - | `UiPage.CONNECTING` | `PlayMenus` (no world yet) | built (a panel on the canvas; Back leaves) |
| `UI:play` | state | - | `UiPage.PLAY` | `ScenarioScreen` | built |
| `UI:play/pause` | modal | `UI:play` | `UiPage.PAUSE` | `PlayMenus` | built |
| `UI:play/leave` | modal | `UI:play/pause` | `UiPage.LEAVE_CONFIRM` | `PlayMenus` | built |
| `UI:play/pause/controls` | modal | `UI:play/pause` | `UiPage.PAUSE_CONTROLS` | `PlayMenus` + `ControlsTable` | built |
| `UI:play/result` | modal | `UI:play` | `UiPage.RESULT` | `PlayMenus` | built (G0066, G0067) |

`MenuScreen` stays the one libGDX `Screen` for every `UI:main...` page: pages are a stack inside it,
not a `Screen` each. Swapping `Screen`s disposes GL resources (`GameContext.queueScreen`), and a page
change must never cost that. `UI:play...` modals draw over `ScenarioScreen`; hiding that screen would
close the session (`ScenarioScreen.hide` calls `play.close()`).

## 4. Pages in detail

Entry schema, used below: `entry id | label key = default copy | intent on confirm | enabled when`.
Intents are `UiIntent` constants (module `ui`); what an intent does is the transition table in
section 5.

### `UI:main`

Title `ui.main.title = PROJECT-W`. Shows the notice line (`ui.main.notice`, the reason the player is
back here - an online game that ended under him) when there is one; that is today's
`MenuScreen(context, notice)`. In the bottom right corner of the canvas, dim, on this page only:
`ui.main.version = BUILD {version}`, the **build version** (`BuildVersion`) - the words the packaged zip
carries in its name, `dev` for a copy the launcher's build never stamped.

| Entry | Label | Intent | Enabled |
|---|---|---|---|
| `missions` | `ui.main.missions = DAILY MISSIONS` | `OPEN(MISSIONS)` | always - first entry, default selection |
| `campaign` | `ui.main.campaign = CAMPAIGN` | `OPEN(CAMPAIGN)` | always |
| `proving-ground` | `ui.main.provingGround = PROVING GROUND` | `OPEN(PROVING_GROUND)` | always |
| `online` | `ui.main.online = PLAY ONLINE` | `OPEN(ONLINE)` | always |
| `controls` | `ui.main.controls = CONTROLS` | `OPEN(CONTROLS)` | always |
| `options` | `ui.main.options = OPTIONS` | `OPEN(OPTIONS)` | always |
| `exit` | `ui.main.exit = EXIT` | `OPEN(EXIT_CONFIRM)` | always |

Back on this page moves the selection to `exit`; it does not open the confirm and never quits.
Default selection: `missions`, or the entry selected when the player last left this page - missions are the
game's loop, the Adventures one press down.

### `UI:main/campaign`

**Shipped closed** (2026-11-13, provisional, for review): while `graphic.ui.page.scenarios` is off, as it
ships, the page lists no scenario - title, the body `ui.campaign.closed = WORK IN PROGRESS - the campaign is
not open yet. Play the DAILY MISSIONS in the meantime.`, and one entry, `back` (`MenuTree`). `UI:main/online/host`
then lists no scenario either and hosts missions only. The key on, for a developer's copy, the page is as
below.

Title `ui.campaign.title = CAMPAIGN`. One entry per scenario in `Scenarios.all()`, in registry
order: label is `Scenario.name()`, and the selected entry shows `Scenario.description()` under the
list, wrapped to at most two lines (section 8). Confirm: `START(scenarioIndex)`. Number keys `1`-`9`
jump and confirm, as `MenuScreen` does today. The list scrolls when it is taller than the page;
the selection drives the scroll. Selection logic is `MenuSelection`, which already exists and is tested -
reuse it, do not write a second list cursor.

Default selection: the scenario last played this session, else the first. A one-confirm CONTINUE is plan Q25.

Do not build: a separate campaign registry beside `Scenarios.ALL` (alpha-phase.md: "that list is the
whole registry"); a level-select map; progression or unlocks (open questions on progression).

### `UI:main/proving-ground`

Title `ui.provingGround.title = PROVING GROUND`. The page holds one **setup** (`ProvingSetup`, G0060),
remembered for the run and never saved; a first visit's is `ProvingSetup.first()` - three grunts, the
sidearm, no squad, no others, nothing held. Entries, top to bottom:

| Entry | Label | Value | Intent |
|---|---|---|---|
| `strain` | `ui.provingGround.strain = STRAIN` | `ui.strain.*`, every strain | `CHOOSE(0)` |
| `count` | `ui.provingGround.count = COUNT` | 1, 3, 5, 10, `ui.provingGround.nest = NEST`; held at 1 and dimmed for a rooted strain | `CHOOSE(1)` |
| `gun` | `ui.provingGround.gun = GUN` | `ui.weapon.*`, every gun with a weapon type - the ones a man carries | `CHOOSE(2)` |
| `squad` | `ui.provingGround.squad = SQUAD` | `ui.provingGround.on`/`.off` | `CHOOSE(3)` |
| `others` | `ui.provingGround.others = OTHERS` | `ui.provingGround.others.*`: none, 3 turrets, 3 mines, 3 barrels, 3 crates, 3 grenade caches | `CHOOSE(4)` |
| `upgrades` | `ui.provingGround.upgrades = UPGRADES`, with `ui.provingGround.held = {n} TAKEN` as its value | | `OPEN(PROVING_UPGRADES)` |
| `start` | `ui.provingGround.start = START` | | `PROVE` - default selection |
| `back` | `ui.common.back = BACK` | | `BACK` |

A **choice row** draws its value as `< VALUE >` after its label; left and right step it
(`ProvingRows.step`), and so does a click on either arrow; confirm steps it forward. To the right of the
entries, half a page wide, the **preview** - the panel and the window centred on the canvas as one; where
the two do not fit side by side the panel docks left and the window goes under it if there is room. It is
a window onto `Scenarios.preview`,
one of the chosen strain on sand going about its business, drawn by the world's own renderer and built
again when the strain changes; under it `ui.strain.*`, and `ui.provingGround.fromNest = FROM A NEST`
while the count says nest.

Confirm on `start` builds `Scenarios.provingGround(setup)` offline. Leaving it - LEAVE TO MENU, or a
game that ends - comes back to this page with the setup as it was and `start` selected; RESTART builds
the same setup again.

Do not build: the proving ground online; saving a setup; anything chosen here reaching a campaign level
(G0060).

### `UI:main/proving-ground/upgrades`

Two panels side by side, each half a page wide, centred as a pair: `ui.provingUpgrades.title = UPGRADES`
on the left with one choice row per players' upgrade, `ui.provingUpgrades.swarm = ADAPTATIONS` on the
right with one per swarm adaptation and then `back` - all built from the catalogue
(`ProvingRows.upgrades()`, the players' first). One list underneath: up and down run from the bottom of
the left panel into the right one, and the pointer selects in either. Label `ui.upgrade.*`; value its
rank in roman, `ui.provingGround.rankNone = -` for none, stepping from none to the upgrade's most and
round again. Neither panel scrolls - the catalogue fits the canvas.

### `UI:main/missions`

Missions ticket 08 (G0065, G0066), built in missions stage 9; reworked 2026-11-19. Title `ui.missions.title =
DAILY MISSIONS {date} UTC`, the date ISO (`2026-10-05`), read when the page opens (`MissionChoices.open`, a UTC
`Clock`, in `core`); a daily keeps the day it was started on. **Every entry above START MISSION writes into the
code line, and START MISSION starts what it holds** - one way to start, whatever was chosen. What each entry
does is `MissionChoices` (tested); the page is `MenuScreen`'s. Entries, top to bottom:

| Entry | Label | Value | Intent |
|---|---|---|---|
| `easy`, `medium`, `hard` | `ui.tier.*` - one per `TierKind`, in order | `ui.missions.won = ✓ {m:ss.t}`, the best time, once that day's daily is won on this machine (`MissionRecords`, G0067), else nothing | `MISSION(daily)` - that daily's code into the line, in place of what was there; the selection stays |
| `random` | `ui.missions.random = RANDOM` | a choice row `< MEDIUM >`, `ui.tier.*`, left and right step it; remembered for the run, first MEDIUM. Stepping it leaves the line alone | `MISSION(random)` - a seed drawn uniformly from [0, 25^5) with the client's own randomness, at the length row's length, into the line, a new one each confirm; the selection stays |
| `custom` | `ui.missions.custom = CUSTOM` | shows `OFF` (`ui.missions.customOff`, the start) or `ON` (`ui.missions.customOn`) | `MISSION(custom)` - a switch: pressing it turns it ON, and again OFF. On, the code in the line (else the last played, else a fresh draw) becomes custom: `length`, `health` and `count` are enabled and the rows read 100%, until it is turned off or a daily, RANDOM or another code is chosen (G0106). Off puts the length back at `sim.mission.biomes` - the line's code rewritten at it, same tier and seed - and the strength at 100% |
| `length` | `ui.missions.length = LENGTH` | enabled only with CUSTOM on; a choice row `< 6 BIOMES >` (`ui.missions.biomes = {n} BIOMES`), left and right step it from `sim.mission.biomesMin` to `biomesMax` and round; starts at `sim.mission.biomes` (6) and goes back to it when a daily is chosen or the page opens (G0102). Stepping it with a whole code in the line **rewrites the line at the new length** - same tier and seed, so a daily becomes a **custom mission**; with no code in the line it moves the row alone. A code typed, pasted or picked moves the row to its length | `MISSION(length)` - confirm steps it up one; a click on `<` steps it down, anywhere else on the row up. Offline and in host mode alike |
| `health` | `ui.missions.health = ENEMY HEALTH` | enabled only with CUSTOM on; a choice row `< 85% >` (`ui.missions.percent`) showing the tier's own percentage, times the strength once stepped, left and right step it from `sim.mission.strengthMinPercent` to `strengthMaxPercent` by `strengthStepPercent` and round; back at a hundred when the page opens, a daily or RANDOM is chosen (G0106). Beside the code: never written into it | `MISSION(health)` - confirm steps it up; a click on `<` steps it down. Offline and in host mode alike |
| `count` | `ui.missions.count = ENEMY COUNT` | enabled only with CUSTOM on; the same, for how many creatures a mission deals (G0106) | `MISSION(count)` - as `health` |
| `code` | `ui.missions.code = ENTER CODE` | the code line in a code's shape, `MJGF-6___` - the dash there from the start, never typed - and once it names a mission, `ui.missions.origin = {tier}  {n} BIOMES  {origin}`: `MEDIUM  6 BIOMES  DAILY`, `HARD  4 BIOMES  RANDOM`, `EASY  9 BIOMES  CUSTOM` - the length said in words wherever a code is shown: here, the picker, the pause page, the result and the top bar | opens the picker on the line - editing - from any device; the picker's own confirm takes the code |
| `start` | `ui.missions.start = START MISSION` | | `MISSION(start)` - plays what the line names; dimmed and passed over while it names none |
| `back` | `ui.common.back = BACK` | | `BACK` |

**Where the code came from** (`MissionChoices.Origin`), said beside it: `ui.missions.DAILY` when it is one of
the page's day's three, however it arrived; `ui.missions.RANDOM` when it is RANDOM's last draw untouched;
`ui.missions.CUSTOM` for anything else - typed, pasted, picked, or a daily or a draw changed by hand (a
**custom mission**). Opened from the menu, the line is empty and `medium` selected - nothing chosen yet. Back
from a mission started here, the line holds what was played and START MISSION is selected, so playing it
again is one confirm (`MissionChoices.reopen`).

**ENTER CODE** works as join's code line: a keyboard (and the Steam keyboard, STEAM+X) types into it at any
time, forgiven as the room code is - any case, spaces and dashes ignored - into a code's eight places, no more (a code whose length character is none a mission may have is refused like a failed check):
a key typed over a whole line - a daily's, a draw's - starts a new code in its place. `Ctrl+V` pastes a whole code in the line's place. **The first place takes only a tier's letter**: any
other, typed or starting a paste, is refused as it arrives and the line says `ui.missions.badTier = A MISSION CODE
STARTS WITH {E/M/H}` - the tiers, never the check (`MissionChoices`); over a whole line the line is kept. Confirm on
the line, from any device, always opens an eight-slot `CodePicker` - editing - a dash drawn after the fourth, and
a second confirm takes what it shows: **slot one cycles only the tiers' letters** (an alphabet per slot), **slot two only the characters of the lengths a mission may be** (`MissionCode.alphabets`), the rest the room code's
alphabet. It opens on what the line holds, the places not typed yet at their alphabet's first, else the last
code played this run, else today's MEDIUM daily, so a code close to a known one is a few presses. Beside it, the tier's name once the first slot holds one; under the page `ui.missions.pickHint =
{confirm}: DONE  {back}: CANCEL  D-PAD: EDIT` - confirm puts what it shows in the line and closes it, back
closes it with the line as it was. Typing a character, or a paste, moves the selection to the code line and
closes the picker. **A code that fails its check is refused the moment its eighth character lands** - typed,
pasted, or put there by the picker's DONE: `ui.missions.badCode = NOT A MISSION CODE` on the line under the list,
and START MISSION dimmed, until the line changes. Nothing is checked while the picker is open, and nothing says
which character is wrong - a check shown as each slot turns, or the right check, would correct a typo (G0065).

**A code is a daily when it equals one of the three dailies of the day the page opened**, however it
arrived - typed, pasted or picked; a machine that joined one, or never opened the page, looks on its own day and
the day either side (`MissionCode.dailyNear`). What is remembered of it is missions ticket 09.

In a hosted session the same page is **`UI:briefing`** (below): the same entries, START MISSION the session's start.

Do not build: a daily's code on every row; a countdown to the next day; "this mission on another tier"
(deferred, G0066); a hint at which character of a refused code is wrong; correcting a refused code (G0065).

### `UI:main/online`

Title `ui.online.title = PLAY ONLINE`.

| Entry | Label | Intent | Enabled |
|---|---|---|---|
| `nickname` | `ui.online.nickname = NICKNAME` | `CHOOSE(0)` | always; a line a keyboard types into (the machine id's alphabet, 16), kept on leaving the page |
| `serverIp` | `ui.online.serverIp = SERVER IP` | `CHOOSE(1)` | always; a line (host name or address), from `net.relay.host` until the player changes it, then kept in settings |
| `serverPort` | `ui.online.serverPort = SERVER PORT` | `CHOOSE(2)` | always; digits, from `net.relay.port` likewise; empty or not a port keeps the property's |
| `join` | `ui.online.join = JOIN GAME` | `OPEN(ONLINE_JOIN)` | always |
| `host` | `ui.online.host = HOST GAME` | `OPEN(ONLINE_HOST)` | always |
| `back` | `ui.common.back = BACK` | `BACK` | always |

### `UI:main/online/join`

Today's `JoinScreen`: sessions heard on this network (LAN or Hamachi), and a room code or an address
typed in; what Enter joins is `JoinChoices` (tested). Confirm: `JOIN(choice)`, which leads to
`UI:connecting`. Title `ui.join.title = JOIN GAME`; one entry per session heard, then the code line.
`JoinScreen` is its own libGDX `Screen` (it listens on the network while open) but draws on the canvas
with the same painter and selection as the other pages; Back returns to `UI:main/online`.

With only a pad, the sessions heard are one press away, and the room code is entered with a
four-slot letter picker (`CodePicker`, module `ui`) - confirm on the code line opens it, up/down
changes the letter, left/right the slot, confirm joins, Back closes it (plan Q6). Valve's Steam Deck
review fails a game whose text entry needs a keyboard. A keyboard types straight into the code line;
while it does, only the arrows move the selection and only `Esc` goes back.

A machine that joins lands on `UI:briefing` when the session is on its briefing, and drops into the level when a mission is
under way (G0101, G0038).

**Through the relay** (G0103; `net.relay.host` set - without it a code not heard here says so, as before). A code
typed or picked that a session heard on this network carries joins that session; a roomed one (the announcement says
`roomed`) joins through the relay with the password the announcement carries, never typed. Any other four characters go to
the relay, with no password. The page then waits - `ui.join.connecting`, Back gives it up - for the relay's door
(`OnlineSession.joinThroughRelay`): let in, the player goes on as from any join; `refused by the relay: room ACDE has a
password` adds a **PASSWORD line** under the code line (`ui.join.password = PASSWORD: {0}`, `ui.join.passwordAsked` in the
foot, selection on it), entered as the code line is - a keyboard types into it, a pad's `CodePicker` opens on confirm, the same
forgiving read (`PasswordLine`) - and confirming asks again, **once**: a refusal after a password was given, and every other
refusal, leaves the page for `UI:main` showing `refused by the relay: <reason>` (`MenuScreen`'s notice); `THE RELAY CANNOT BE
REACHED` the same. Back on the password line goes back to the code line. The password is held for the attempt only: not stored,
not kept for the machine run (coming back is a token's, G0105).

Do not build: a ready button, choosing a slot, colour or character (G0038, G0101); a list of rooms, typing the relay's address
here (G0103).

### `UI:main/online/host`

While `graphic.ui.page.scenarios` is off, as it ships, only the first entry below is listed.

Title `ui.host.title = HOST GAME`. Three entries first (G0101, G0103; `HostChoices`, tested):

| Entry | Label | Intent | Enabled |
|---|---|---|---|
| `where` | `ui.host.where = WHERE`, a choice row `< THIS NETWORK >` / `< INTERNET >` (`ui.host.thisNetwork`, `ui.host.internet`) | `CHOOSE(0)`: confirm, left or right flips it; a click anywhere on the row | always. **INTERNET cannot be picked while `net.relay.host` is empty**: the row stays on THIS NETWORK and says `ui.host.noRelay = INTERNET: NO RELAY SET` after its value. Opens on THIS NETWORK |
| `password` | `ui.host.password = PASSWORD`, then the line: `ui.host.passwordNone = NONE` while blank, else its characters; `ui.host.passwordOff = -` on this network | `CHOOSE(1)`: confirm opens the pad's `CodePicker` on it (up/down the letter, left/right the slot, confirm sets it, Back closes it); a keyboard types straight into it at any time; left or right (outside the picker) clears it | on the internet only; dim and passed over on this network. Four characters of the room code's alphabet, read the forgiving way (any case, spaces and dashes ignored), or none; remembered in local preferences (`LocalSettings.hostPassword`), shown again when the page next opens |
| `open` | `ui.host.open = OPEN` | `HOST(-1)` | always; selected on opening |

OPEN on this network opens the session on this network - the host listening, announcing, its own peer in, no world and no
mission yet - and shows `UI:briefing` (G0101); on failure the page stays and shows the notice. OPEN on the internet connects to
the relay as the host (`OnlineSession.openThroughRelay`: the door's OPEN, the password, the session config) and waits for its code,
the page up and `ui.host.connecting` under the rows (Back gives it up; nothing else is chosen meanwhile). Let in, the briefing opens
with the relay's code - and the password - at its head, and the session is announced to this network too, under the relay's code
with its password, so a machine on the host's network joins through the relay without typing it. **Failure leaves HOST GAME up** with the
reason under the rows - `THE RELAY CANNOT BE REACHED`, or `refused by the relay: <reason>` - and no fallback to the LAN (G0103). A
password half typed is told (`a password is four characters of the room code's alphabet, or none`) and nothing is asked. Then the
same scenario list widget as `UI:main/campaign` with a different
confirm - its number keys still jump to the scenarios: `HOST(scenarioIndex)`, which calls `OnlineSession.host(...)` and goes
straight to `UI:play` - the developer's list, the one hosted session with no briefing. The host is playing from the first
frame; friends drop in (G0038). The room code reaches the player as a terminal dispatch when hosting starts (plan section
8.3) and on `UI:play/pause`, not only in the dev overlay (retires the alpha-phase scaffolding row about the room code).

Do not build: a ready screen, kicking a player, a slot, colour or character choice (G0028, G0038, G0101); capacity as a
setting (G0038). (G0101 retired the host start button and the player list: they are the briefing's.)

### `UI:briefing`

G0101. A hosted session opens on it, before its first tick and again after every mission; it is the missions page in host
mode. Title `ui.briefing.title = MISSION BRIEFING`, then `ui.briefing.room = ROOM {code}` on the host's machine (the room
code the session is announced under; in a session with a room on the relay, the relay's code, and on every machine in it, a joiner's
too - `ui.briefing.roomPassword = ROOM {code}   PASSWORD {password}` when it has one, G0103); the entries are `UI:main/missions`' exactly (a daily per tier, RANDOM, the length row,
ENTER CODE, START MISSION, BACK), each writing into the code line, and **START MISSION is the host's start**: enabled whenever
the line names a mission (`Briefing.startEnabled`), it sends the mission as a `SessionSetup` - world config text, scenario,
seed - with the tick rate of that config, and every seated slot is on the field at the first tick (`Sequencer`'s START; not
through the join). BACK ends the session, through `UI:briefing/leave` (`ui.leave.bodyHost`) when another machine is in it. The
host's code line is shown to every machine as it changes (`PeerSession.note`).

Under the entries, **the players**, one row per slot in its commander's colour - `ui.briefing.player = P{n}  {machine}`, the
host's machine first, then by slot, `ui.briefing.offline = OFFLINE` (dim) while its link is gone and the slot kept (`Briefing.rows`,
`PeerSession.players`). A row is never an entry: nothing on it can be selected.

**A joiner sees the same page and changes nothing**: its entries are only BACK (`MenuTree.briefing(false)`), its head the title,
under the list the host's code line as `ui.briefing.line = {code}  {tier}  {n} BIOMES` (`ui.briefing.none` before he has
one), `ui.briefing.waiting = WAITING FOR THE HOST`, then the players. His BACK or MENU leaves only him. A pad plugged in on
the briefing takes its slot once a mission is under way, as it does anywhere (drop-in); the briefing seats the keyboard only.

After a mission the session goes back to this page: the host's MENU on the result (`UiEffect.TO_BRIEFING`) takes every machine
back, the session kept; RETRY stays the same setup straight into play (G0066). Leaving through the pause menu still ends the
session for the host (`UI:play/leave`).

Do not build: a ready button, kicking a player, a joiner choosing a slot, colour or character, a vote on the mission, a
second page after this one, a briefing offline (G0101).

### `UI:briefing/leave` - modal

Body `ui.leave.bodyHost = Leaving ends the session for everyone.`; entries `stay` (default, `BACK`) and `leave` (`LEAVE`). Opened by
the host's BACK from the briefing when another machine is in the session; alone, BACK ends it at once.

### `UI:main/controls`

Title `ui.controls.title = CONTROLS`. Entries, top to bottom:

| Entry | Label | Intent | Enabled |
|---|---|---|---|
| `prompts` | `ui.controls.prompts = PROMPTS: {state}`, the state `ui.controls.on = ON` or `ui.controls.off = OFF` | `CHOOSE(0)` - flips it; left/right flip it too | always - first entry, default selection |
| `playerOne` | `ui.controls.playerOne = PLAYER 1: {device}`, the device `ui.controls.playerOne.KEYBOARD = KEYBOARD` or `ui.controls.playerOne.PAD = GAMEPAD` | `CHOOSE(1)` - flips it; left/right flip it too | here; greyed on `UI:play/pause/controls` (`MenuTree.enabled`) - a level seats him as it starts |
| `back` | `ui.common.back = BACK` | `BACK` | always |

**PROMPTS** says whether the in-world **prompts** show on this computer - the chips over the subject saying
which button and what it does (visibility stage 2). Only the prompts: never the brackets, never a status. On
by default, one for the machine and never one a seat. Kept at once in libGDX preferences of their own,
`pl.mzebrows.pwt.settings` (`LocalSettings`, `GameContext.settings()`), beside the mission records'. **The
first player setting kept in a user file**, which answers the plan's Q4 for a switch with no shipped default to
override: `Preferences`, never the shipped `assets/*.properties`. Where a setting that does override a shipped
default goes - rebinding, Options' - is still open.

**PLAYER 1** (added 2026-11-24 by request) says what player one plays with on this computer: the keyboard and mouse,
or a pad - then the first pad seated takes seat zero, up to four pads play, and the keyboard drives the menus, the
view and the harness but no commander. Shipped as `controls.playerOne=KEYBOARD`; the switch is kept in the same
`Preferences` and overrides it, the first setting there that does. Read as a level starts (`InputReader`), so it is
locked - shown, greyed - over a running one. The two switches are the only things this page changes.

Under the entries, the table, a line an action, three columns each as wide as its longest heading or binding
(`ControlsTable`, tested): `ui.controls.action = ACTION`, `ui.controls.keyboard = KEYBOARD`,
`ui.controls.pad = GAMEPAD`. Under the headings a note, dim: `ui.controls.keyboard.note = PLAYER 1` under
KEYBOARD and `ui.controls.pad.note = PLAYERS 2+` under GAMEPAD - the keyboard is player one's and every other
player is a pad (alpha-phase 1.a); with PLAYER 1 on a pad, `ui.controls.keyboard.notePad = MENUS ONLY` and
`ui.controls.pad.notePad = PLAYERS 1+`, written again as the switch flips. Each note is cut to its column and never widens it. The headings and the
action column are drawn in the bright text colour (`graphic.hud.color.text`), the bindings and the note in the
dim one (`textDim`), so the eye runs down the actions and stops at a binding. Every row is read from the
bindings (`ControlsConfig`), so a key rebound in `controls.properties` shows as what it now is; a pad's buttons
are called what the pad last pressed calls them (`PadLabels`), Xbox's where none was. Rows, in order: move (two
lines - the keys, then their aliases), aim, fire, strike, grenade, act, dash (its button, then its alias), redeploy, the four orders, upgrades
(the draft), shut a crate, zoom out, pause - `ui.controls.*`, mouse buttons as `ui.controls.mouse.*`. It fits a
page in the pseudo-locale (section 8).

Not on it: the roll call's key (a placeholder), taking hold of a load (the keyboard's `F` alone, off the pad since
G0107; its row taken off 2026-11-24 for room), what the order keys do while a draft or a crate is open (the
top bar's own hints say), the harness keys, and how a page is driven (every page's hint line says).

Do not build: rebinding from this page - where a player's bindings would be kept, over the shipped ones, is not
decided, as Options' settings are not.

### `UI:main/options` - placeholder

Title `ui.options.title = OPTIONS`. Body `ui.options.body = Settings live in assets/*.properties
during the alpha.` One entry, `back`.

Do not build now: widgets that write to `assets/*.properties` - those are shipped defaults, and a
player's settings belong in a user file (open question in the plan, Q4; partly answered by `UI:main/controls`'s
PROMPTS, kept in `Preferences`).

### `UI:main/exit` - modal

Body `ui.exit.body = Quit Project-W?` Entries `stay` (`ui.common.no = NO`, intent `BACK`, default
selection) and `quit` (`ui.common.yes = YES`, intent `QUIT_APP`). Default selection is `stay` so a repeated
confirm press cannot quit by accident.

### `UI:connecting`

Shown while an online `ScenarioPlay` has no world: `ui.connecting.body = {connection}` - the line
`ScenarioPlay.connection()` already produces - and a hint `ui.hint.back`. Back: `LEAVE` to
`UI:main`. Today this is `DebugOverlay.renderWaiting`.

### `UI:play`

The level. The HUD fills the letterbox (section 7); no page is open; the mouse aims, the system
cursor is hidden and the reticle drawn (`UI:hud/view/reticle`). `Esc` or pad `START` opens
`UI:play/pause`. Paused by somebody else - another machine, or the harness's `P` - with no menu open
here: the paused banner (`UI:hud/view/paused`), no page, no selection taken.

### `UI:play/pause` - modal

**The pause is shared; this menu is not.** `Esc` or `START` opens it on this machine at once and asks
for the pause if the session is not already paused; online the world stops when the command lands a
few ticks later, under the scrim, with this machine's commanders on neutral input meanwhile. It closes
on RESUME or BACK here, and whenever `ScenarioPlay.paused()` turns false, whoever resumed. Other
machines show the paused banner, not this menu (alpha-phase.md: a pause is anybody's and pauses every
machine). Drawn docked to the left third of the view over a scrim (plan 6.5); the bars stay.

| Entry | Label | Intent | Enabled |
|---|---|---|---|
| `resume` | `ui.pause.resume = RESUME` | `RESUME` (sends `HarnessCommand.PAUSE` through `ScenarioPlay.apply`) | always |
| `restart` | `ui.pause.restart = RESTART` | `RESTART` (`HarnessCommand.RESTART`) | offline, or this machine is the host |
| `controls` | `ui.main.controls = CONTROLS` | `OPEN(PAUSE_CONTROLS)` | always |
| `leave` | `ui.pause.leave = LEAVE TO MENU` | `OPEN(LEAVE_CONFIRM)` | always |

Beside it, docked to the right of the view over the same scrim (`MenuLayout.beside`,
`HeldUpgradesPainter`): `ui.pause.upgrades = UPGRADES` and every upgrade the side holds, one a row -
`ui.upgrade.*` and its rank in words, a personal one prefixed `P{n}` and in his colour, rank pips at
the right - or `ui.pause.upgradesNone = NONE TAKEN YET`. The top bar's aside has room for a few; a
paused player has time for all of them. As wide as its longest row and never wider than the room right
of the pause panel, so the two never overlap; under the pause panel where there is no room beside it.
More rows than it has lines for scroll (`ScrollList`) - the mouse wheel over it, any pad's right stick
at `controls.ui.nav.scrollLinesPerSecond` - with a scrollbar down its right edge. Built (G0049).

Under the entries, one line per local player with his tally in words - `P1  KILL COUNT: 1234  MISSION
GOALS: 2  UNITS HEALED: 2` - the labelled form the panel has no room for, and whole numbers.
In a mission, one more line, `ui.pause.mission = {code}  {tier}  TIME {m:ss.t}` - the only place the code and
the time are seen during play; the HUD's mission line says `ui.hud.missionDaily = DAILY {tier}` or `{tier}`, never
the code or the time (missions stage 9).
Online it also shows `ui.pause.room = ROOM {code}` and the addresses, from `Invitation`, while this
machine hosts. Back = `RESUME`. The press that resumes is spent: it does not fire, act or throw on
the first tick of play (plan 6.2, `ReleaseLatch`).

### `UI:play/pause/controls` - modal

`UI:main/controls` over the pause menu: the same title, entries (PROMPTS, PLAYER 1 greyed, BACK), table and words (`MenuTree`,
`ControlsTable`), and the same PROMPTS switch, kept at once (`LocalSettings`) - the bindings where the player is
stuck on one. **Centred on the whole UI canvas, over the bars**, not docked over the view as the pause menu is:
the table is taller than the view between the bars. The upgrades list beside the pause menu is not drawn under
it. BACK returns to the pause menu; the pad's pause button resumes from it, as from the leave confirm; it closes
with the pause menu whenever anybody resumes. Do not build: rebinding here, as on `UI:main/controls`.

### `UI:play/leave` - modal

Body `ui.leave.body = Leave the mission?`, and online as host `ui.leave.bodyHost = Leaving ends the
session for everyone.` Entries `stay` (default selection, `BACK`) and `leave` (`LEAVE`). Also opened over
`UI:play/result` by the host's MENU; `stay` goes back to the result there.

### `UI:play/result` - modal

G0066, for every level with an objective. **The first outcome is final**: the tick the objective is met
wins, the tick G0055 loses the level loses, and nothing after it changes either. The world runs on; the
goal line pulses; after `graphic.ui.resultHoldSeconds` (3), the same for both and not skipped by a press,
this opens over the scrim, docked as the pause menu is. Every machine shows its own. The hold is the
world's time since the outcome (`Readout.resultDue`), so a pause holds it too; a pause menu open when it
runs out is left alone and the result opens once it closes. A level that names no objective has no result:
its loss is the goal line's alone. Built for every such level, the time with it; a mission's lines and COPY
CODE built with the DAILY MISSIONS page (stage 9); NEW BEST with the record (stage 10, G0067).

Title `ui.result.won = MISSION COMPLETE` or `ui.result.lost = MISSION FAILED`. Under it, on a win only and
for every level, `ui.result.time = TIME {m:ss.t}` (`LevelTime`, the tenths cut; compared in ticks). In a
mission, also: `ui.result.points = POINTS {taken}/{all}`; on a win only `ui.result.best = NEW BEST` when it
beats the remembered one, or is that daily's first win on this machine (G0067); `ui.result.code = {code}  {tier}`, and `ui.result.daily = DAILY {date}` for a daily.

| Entry | Label | Intent | Enabled |
|---|---|---|---|
| `retry` | `ui.result.retry = RETRY` | `RESTART` - the same scenario and seed | offline, or this machine is the host - default selection |
| `copy` | `ui.result.copy = COPY CODE` | `COPY_CODE` - the code to the clipboard (libGDX `Clipboard`) | a mission only (`MenuTree.result`) |
| `menu` | `ui.result.menu = MENU` | `LEAVE`; as host through `UI:play/leave` | always |

Beside it, the side's upgrades and the swarm's adaptations, as beside the pause menu - the same list, scroll and
placing (`HeldUpgradesPainter`): what the level was won or lost with.

Back does nothing here - a lost level does not close by an accidental press. MENU returns to the page the
level was started from (section 5). It closes on RETRY, and on its own when the world it judged is replaced
- the host's RETRY seen from a joined machine.

Do not build: pausing the world under it; a time after a loss; skipping the hold; another tier from here
(G0066).

## 5. Transition table

`UiFlow` (module `ui`, pure, tested) owns this. `(page, intent) -> (next page, effect)`. Effects are
carried out by the screen that owns the page, through `GameContext.queueScreen` or `ScenarioPlay`.

| From | Intent | To | Effect |
|---|---|---|---|
| any `UI:main...` page | `OPEN(p)` | `p` pushed | - |
| any `UI:main...` page except `UI:main` | `BACK` | pop | - |
| `UI:main` | `BACK` | `UI:main` | the selection moves to `exit` |
| `UI:main/exit` | `QUIT_APP` | - | `Gdx.app.exit()` |
| `UI:main/campaign` | `START(i)` | `UI:play` | `queueScreen(new ScenarioScreen(ctx, new ScenarioSession(...)))` |
| `UI:main/proving-ground`, `.../upgrades` | `CHOOSE(r)` | - | the screen steps row `r` of its setup forward |
| `UI:main/proving-ground` | `PROVE` | `UI:play` | `queueScreen(new ScenarioScreen(ctx, new ScenarioSession(Scenarios.provingGround(setup), ...)))`; leaving comes back to `UI:main/proving-ground` |
| `UI:main/online/host` | `CHOOSE(0)`, `CHOOSE(1)` | stay | WHERE flipped, or the password's picker opened (`MenuScreen.chooseHost`) |
| `UI:main/online/host` | `HOST(-1)` (OPEN), THIS NETWORK | `UI:briefing` pushed | `OnlineSession.open(...)`; on failure stay and show the notice |
| `UI:main/online/host` | `HOST(-1)` (OPEN), INTERNET | stay while the relay answers, then `UI:briefing` pushed | `OnlineSession.openThroughRelay(...)`; refused or unreachable: stay and say why under the rows |
| `UI:main/online/host` | `HOST(i)` | `UI:play` | `queueScreen(new ScenarioScreen(ctx, OnlineSession.host(...)))` - the developer's list, no briefing; on failure stay and show the notice |
| `UI:main/online/join` | `JOIN(c)`, an address or a session heard | `UI:connecting` | `OnlineSession.join(...)` |
| `UI:main/online/join` | `JOIN(c)`, a room (heard and roomed, or any other code with a relay set) | stay while the relay answers, then `UI:connecting` | `OnlineSession.joinThroughRelay(...)`; `room X has a password`: the PASSWORD line opens and stays; any other refusal, `UI:main` with its text |
| `UI:connecting` | the session is on its briefing | `UI:briefing` | `queueScreen(new MenuScreen(ctx, "", session))`; the session is kept |
| `UI:briefing` | the host starts a mission | `UI:play` | `queueScreen(new ScenarioScreen(ctx, session, ...))` - on every machine on it |
| `UI:briefing` | `LEAVE` (BACK; the host's after `UI:briefing/leave` if another machine is in) | `UI:main/online/host` as host, `UI:main` as joiner | the session closed |
| `UI:play/result` | `TO_BRIEFING` (the host's MENU) | `UI:briefing`, on every machine | `play.toBriefing()`; the others follow the session |
| `UI:connecting` | world arrives | `UI:play` | - |
| `UI:connecting` | `BACK` / ended | `UI:main` | `queueScreen(new MenuScreen(ctx, reason))` |
| `UI:play` | `PAUSE` (Esc, pad START) | `UI:play/pause` at once | `play.setPaused(true)` unless already paused; this machine's commanders on neutral input until it lands |
| `UI:play` | somebody paused (another machine, or `P`) | `UI:play`, paused banner shown | - (derived; no page, no selection taken) |
| `UI:play/pause` | `RESUME` / `BACK` | `UI:play` at once | `play.setPaused(false)` - also for a pause still on its way; the press is spent (`ReleaseLatch`) |
| `UI:play/pause`, `UI:play/leave` | anybody resumed | `UI:play` | - (derived) |
| `UI:play/pause` | `RESTART` | `UI:play` | `play.apply(HarnessCommand.RESTART, ...)` |
| `UI:play/pause` | `OPEN(LEAVE_CONFIRM)` | `UI:play/leave` | - |
| `UI:play/pause` | `OPEN(PAUSE_CONTROLS)` | `UI:play/pause/controls` | - |
| `UI:play/pause/controls` | `CHOOSE(0)` | stay | PROMPTS flipped, kept at once |
| `UI:play/pause/controls` | `BACK` | `UI:play/pause` | - |
| `UI:play/pause/controls` | `RESUME` (pad pause button) | `UI:play` at once | `play.setPaused(false)` |
| `UI:play/leave` | `LEAVE` | the page the level was started from, as `UI:play/result`'s MENU | `queueScreen(new MenuScreen(ctx, "", back))`; the screen's `hide()` closes the play |
| `UI:play` | `play.ended() != null` | `UI:main` | `queueScreen(new MenuScreen(ctx, reason))` - built today |
| `UI:main/online/host` | `OPEN(BRIEFING)` | `UI:briefing` pushed | after `OnlineSession.open` |
| `UI:main/missions`, `UI:briefing` | `MISSION(daily)`, `MISSION(random)` | stay | the daily's code, or a fresh draw, into the code line |
| `UI:main/missions`, `UI:briefing` | `MISSION(length)` | stay | the row stepped; the line rewritten at the new length if it holds a code |
| `UI:main/missions`, `UI:briefing` | `MISSION(code)` | stay | the picker opened on the line |
| `UI:main/missions` | `MISSION(start)`, the line naming a mission | `UI:play` | `queueScreen(new ScenarioScreen(ctx, new ScenarioSession(Scenarios.mission(tier), seed), MISSIONS))` |
| `UI:briefing` | `BRIEFED_MISSION(start)`, the host, the line naming a mission | stay, then `UI:play` when the world is built | `OnlineSession.startMission` with `SessionSetup("mission <tier> <length> [h<health>] [c<count>]", seed)` (strength parts only when not a hundred, G0106) |
| `UI:main/missions`, `UI:briefing` | the line's eighth character lands and the code fails its check | stay | `ui.missions.badCode` under the list, START MISSION dimmed |
| `UI:play` | first outcome + `graphic.ui.resultHoldSeconds` | `UI:play/result` | - (derived, `UiFlow.observeResult`) |
| `UI:play/result` | `RESTART` | `UI:play` | `play.apply(HarnessCommand.RESTART, ...)` - host or offline |
| `UI:play/result` | `COPY_CODE` | stay | the mission code to the clipboard |
| `UI:play/result` | `LEAVE` | the page the level was started from - `UI:main/missions`, `UI:main/campaign`, `UI:main/online/host`, `UI:main/proving-ground` - with what was played selected; a joined machine `UI:main` | `queueScreen(new MenuScreen(ctx, "", back))`; as host via `UI:play/leave` |

A screen never switches itself mid-frame: every `queueScreen` in this table is already the deferred
swap (`PwtGame.queueScreen`).

## 6. Input per context

Bindings are read from `assets/controls.properties` (menu keys proposed in the plan, section 11). Pad
buttons are named by position (ADR 0011); what the player is told to press comes from `PadLabels`.

| Semantic | Keyboard | Mouse | Pad | Context |
|---|---|---|---|---|
| Move the selection | arrows, `W`/`S` (lists), `A`/`D` (rows) | hover | d-pad, left stick (threshold, repeat) | pages, modals |
| Confirm | `Enter`, `Space` | left click on an entry | `SOUTH` (A / Cross) | pages, modals |
| Back | `Esc`, `Backspace` | right click | `EAST` (B / Circle) | pages, modals |
| Jump to entry | `1`-`9` | - | - | scenario lists |
| Paste a code | `Ctrl+V` | - | - | the code line of `UI:main/missions` (built); of `UI:main/online/join` (planned) |
| Step a choice row | `A`/`D`, left/right arrows | left click on `<` or `>` | d-pad left/right, left stick | `UI:main/proving-ground`, `.../upgrades`, `UI:main/missions` (RANDOM's tier), `UI:main/controls` and `UI:play/pause/controls` (PROMPTS - a click on it flips it, as confirm does) |
| Page tabs (future Options) | `Q` / `E` | - | `L1` / `R1` | pages with tabs |
| Swap panels / roll call | `` ` `` | - | - | `UI:play` |
| Pause | `Esc` | - | `START` | `UI:play` |
| Open his oldest upgrade draft; with it open, take the highlighted card | `C` | - | `NORTH` (Y / Triangle) | `UI:play`, `UI:hud/top/draft` |
| Choose a card | `1`-`3` | - | d-pad right / left | `UI:hud/top/draft`, the seat that opened it only |
| Close the draft and keep it | `4` | - | d-pad down | `UI:hud/top/draft` |
| Open the crate in reach | `E` | - | `SOUTH` (A / Cross) | `UI:play`, then `UI:hud/top/crate` - not sent while this machine's top bar is taken |
| Highlight a card of the crate | `1`-`4` | - | d-pad right / left | `UI:hud/top/crate`, its opener's seat only |
| Take the highlighted card | `E` | - | `SOUTH` (A / Cross) | `UI:hud/top/crate` |
| Shut the crate, taking nothing | `X` (`controls.key.crateClose`) | - | d-pad down | `UI:hud/top/crate` |

While a draft is open its seat's order inputs work it and give no order; his move, aim, fire, strike,
grenade and action stay live (G0049), and every other seat plays on (`DraftKeys`). A menu opening closes
it.

`Esc` in `UI:play` changes meaning: today it is the harness's "back to the scenario menu"
(alpha-phase.md). The same change edits that harness table and the input map in
`docs/design/README.md`. `P` stays the harness pause and opens no menu - the paused banner shows, so
single-stepping with `.` still sees the world.

**A press that changes context is spent** (plan 6.2). Every key, button and trigger held when a menu
opens or closes, a level starts or a page swaps is ignored by the game until it has been released
once - otherwise clicking RESUME fires, `SOUTH` on RESUME acts, and the `Enter` that started a level
reaches its first tick. Pages are not affected: a held direction still repeats.

**Modality** (`InputModality`, module `ui`, pure): the last device that did something meaningful owns
the look of the selection.

- Pointer mode: entered on a mouse move of at least `ui.nav.pointerWakePixels` or any mouse button.
  Cursor shown, the hovered entry is selected, no selection ring when nothing is hovered, `Enter` still
  confirms the last selected entry.
- Digital mode: entered on any navigation key or pad input past the stick threshold. Cursor hidden,
  selection ring shown; if nothing is selected, the page's remembered entry, else its default.
- Footer hints follow the mode and the last pad's label family: keyboard text in pointer mode or after
  a key, `PadLabels.of(button, playStation)` after a pad.
- Any seated pad may drive a page or modal; online, only this machine's devices do.
- In `UI:play` the mouse is the keyboard player's aim and modality is not consulted; opening a modal
  switches to pointer or digital by whichever device opened it.

## 7. HUD slots

| Id | Code anchor | Where | Shows | Status |
|---|---|---|---|---|
| `UI:hud/top/mission` | `HudSlot.MISSION` | top bar, left, line 1, dim | `ui.hud.planet = PLANET:` `{planet}` `ui.hud.mission = MISSION:` `{scenario name}` - a mission's `ui.hud.missionDaily = DAILY {tier}` or `{tier}`, never its code or time; the planet half hidden while `Scenario.planet()` is empty, and the line cut short of the army, which is centred on the bar's span on the same line, bright: `ui.hud.army = ARMY {on field}/{most} RES {reserve}` (G0055) | built |
| `UI:hud/top/goal` | `HudSlot.GOAL` | top bar, left, line 2, bright | `ui.hud.goal = CURRENT GOAL:` `{goal}` - first unmet required objective, or `ui.hud.goal.complete = MISSION COMPLETED`, pulsing twice when it becomes true; over everything else `ui.hud.goal.failed = MISSION FAILED` once the level is lost (G0055); `ui.goal.REGROUP` with how many of how many are in place while a lair waits on some of the players (B.1); on a level whose post is not stood yet - its waves still held back, a mission's march - `ui.goal.CAPTURE_POINTS` over every point, the finale's among them, then `ui.goal.HOLD_POINT` once it is taken (G0064) | built |
| `UI:hud/top/terminal` | `HudSlot.TERMINAL` | top bar, left, lines 3-4 | the last two dispatches - the battlefield's voice, narrative only, nothing the goal line or a panel shows (plan 8.3) - older dimmed, newest typing with a cursor (a high one appears at once) | built (`Terminal`, the reporters, `TopBarPainter`) |
| `UI:hud/top/aside` | `HudSlot.ASIDE` | top bar, right: the block beside the goal, `graphic.hud.overlay.widthShare` of the view's span | what the side holds, one upgrade a row, `ui.upgrade.*` name - a personal one prefixed `P{n}` and in his colour - and its rank as pips, filled to its ranks out of its most; a last row `ui.hud.aside.more = +{n} MORE` when more is held than fits. A first answer to plan Q30; the aliens' adaptations are in it too, prefixed `ui.hud.swarm = SWARM` and written in `graphic.hud.color.swarm` (upgrades S10), as they are in the pause menu's list. The dev overlay's panel takes it while F1 steps it on | built (upgrades S5) |
| `UI:hud/top/overlay` | `HudSlot.OVERLAY` | top bar, right, inside `UI:hud/top/aside` | the F1 dev overlay (`DebugOverlay`), clipped to its panel; off when a level starts | built (F1 steps off / panel / expanded) |
| `UI:hud/top/draft` | `HudSlot.DRAFT` | the whole top bar, instead of mission, goal, terminal and aside, while a draft is open (G0049) - one per machine, opened by `controls.key.draft` / `controls.pad.draft` | on the left the chooser's portrait block and `ui.hud.player`, with `ui.draft.count = {n}/{m}` under it while he holds more than one; across the rest his cards (`DraftLayout`), each framed - the highlighted one in his colour - with `ui.upgrade.*` and the rank it will have once taken, up to two effect lines generated from its definition (`ui.effect.*`), and a hint (`ui.draft.take`, `ui.draft.choose`). Opening pauses a solo game with no banner, closing resumes (D2); the terminal holds its queue while it is open | built (upgrades S5) |
| `UI:hud/top/crate` | `HudSlot.CRATE` | the whole top bar, instead of mission, goal, terminal and aside, while a crate is open (G0056) - one crate or one draft per machine; opened by the action key on a crate within reach, in the world, and followed here (`CrateBar`) | on the left the opener's portrait block and `ui.hud.player`; across the rest the crate's cards (`DraftLayout`, up to four), each framed - the highlighted one in his colour - with the gun's `ui.weapon.*` or `ui.crate.*`, what taking it does (`ui.crate.effect.*`) or, for one he would be turned down for, dimmed with `ui.crate.refused.*` (why: no wound, grenades full), and a hint (`ui.crate.take`, `ui.draft.choose`). Opening pauses a solo game with no banner, as a draft does (D2); the terminal holds its queue while it is open | built (G0056) |
| `UI:hud/bottom/panel` | `HudSlot.PLAYER_PANEL` | bottom bar: four fixed quarters of the view's span. With four players or fewer in the game, local and online, everybody has one - this machine's seats first, then the rest by slot; with more, this machine's seats only, each in its seat's quarter (`PanelAssignment`). A player keeps his quarter while he is in the game; a quarter nobody holds stays black | frame in that player's commander colour, with `ui.hud.player = P{n}` in it; grey with `ui.hud.offline = OFFLINE` while his pad is unplugged or his link is gone (the host seals a dropped link as away, G0052) | built |
| `UI:hud/bottom/portrait` | `HudSlot.PORTRAIT` | inside each player panel, left; dropped in a quarter under 160 UI px (4:3) | animated portrait (plan section 10.5), 32 x 32; a block in his colour until stage 8 | built as a block in his colour; frames planned (stage 8) |
| `UI:hud/bottom/status` | `HudSlot.STATUS` | inside each player panel, row 1, after the label | while he stands: a narrow diamond per wound he can carry, filled in `graphic.hud.color.wound` for each he carries, hollow and dim for the rest (G0053), then his shield. Otherwise one word, worst news first (`PanelStatus`): `ui.hud.redeploy = REDEPLOY {seconds}` - the word alone while he is dying, and while his wait is over and he has still to confirm his return point (G0131) - or `ui.hud.noReserve = NO RESERVE` while nobody is in reserve to bring him back (G0055); `ui.hud.down = DOWN` with his bleed-out as a draining bar; `ui.hud.pinned = PINNED` while an ant's jaws hold him (G0045), the `STRIKE` chip over him its prompt - a leech's cling shows nothing, here or over him; `ui.hud.stunned = STUNNED` with what is left of a declared stun (G0053) as a draining bar in `graphic.hud.color.text` - a stagger shows nothing; `ui.hud.aboard = ABOARD`. Each replaces his wounds and shield. `REDEPLOY`, `NO RESERVE`, `DOWN` and `PINNED` in alert, and entering one fires the panel alarm; `STUNNED` passes by itself and does not. Widths: `P8 REDEPLOY 9.9`, and `P8 STUNNED` with a 4-column bar, fit the 19-column text with every word 30% longer (`TextFitTest`). No health bar: an outcome is non-lethal (DOWN) or lethal (REDEPLOY) (plan D11) | built |
| `UI:hud/bottom/weapon` | `HudSlot.WEAPON` | inside each player panel, row 2 | `ui.weapon.*` name (≤ 7 characters) and a heat bar in the world's heat colours; while overheated `ui.hud.overheat = OVERHEAT` in alert in the bar's place. At the row's right end a grenade per one he can carry, filled in `graphic.color.grenade` for each he has, hollow and dim for the rest, all dim while he is down (G0077); while he holds Engineer each is a sentry (`TallyIcon.SENTRY`) in `graphic.color.sentry`, the count the same (G0129) - the heat bar shortens for them and `OVERHEAT` is cut to what is left. While he chooses where he comes back (G0131), down or gone, the row is his **return point** instead, in his colour: `ui.hud.returnStart = START`, `ui.hud.returnPoint = POINT {n}` (the n-th taken) or `ui.hud.returnHold = HOLD`, inside `ui.hud.returnArrows = < {0} >` while he can still step it and there is more than one place. The same choice is marked in the world, on his own machine only: a `<` and a `>` in his colour either side of the place, beating outward and towards white (`graphic.returnArrows.*`, `ReturnArrows`), over the trees, never behind the PROMPTS switch - he chooses with them | built |
| `UI:hud/bottom/tally` | `HudSlot.TALLY` | inside each player panel, row 3, dim | three icons and per-life numbers - kills, goals, stabilised - `999+` above 999; the labelled form (`ui.hud.kills = KILL COUNT:`, `ui.hud.goals = MISSION GOALS:`, `ui.hud.stabilised = UNITS HEALED:`) is on `UI:play/pause` | built in the panel (`TallyIcon`, G0044); the pause menu's labelled form planned |
| `UI:hud/bottom/upgrade` | `HudSlot.UPGRADE_TELL` | inside each player panel, row 1, right end, in his colour | while his slot holds drafts: `ui.hud.upgrade = UPGRADE {key}`, `ui.hud.upgrades = UPGRADE x{n} {key}`, or beside a status `ui.hud.upgradeBrief = +{n} {key}` (`UpgradeTell`), lit so it is not overlooked - a backing in his colour at `graphic.hud.upgrade.glow`, text breathing towards white by `.lift` at `.pulseHz`, held still with flashes off; never over the status, and a bleed-out bar shortens for it | built (upgrades S5) |
| `UI:hud/view/paused` | `HudSlot.PAUSED` | over the view, top, over a light scrim | `ui.hud.paused = PAUSED` and `ui.hud.pausedHint = {key}: MENU`, while paused with no menu open on this machine | built |
| `UI:hud/view/toast` | `HudSlot.TOAST` | over the view, top, where the paused banner goes; held and not drawn while a menu or the banner is up here | an upgrade earned, passed on or taken, or the swarm adapting - the terminal's own words (`ui.dispatch.DRAFT_EARNED`, `.DRAFT_PASSED`, `.UPGRADE_TAKEN`, `.SWARM_ADAPTS`) - framed and written in that player's colour (the text colour while he is the only player) or `graphic.hud.color.swarm`, typed with a cursor at `graphic.hud.toast.charsPerSecond`, held `.holdSeconds` once typed, then gone; one at a time, `.queue` waiting (`Toast`, `ToastPainter`) | built |
| `UI:hud/view/prompt` | `HudSlot.PROMPT` | over the view, on the UI canvas, `graphic.action.chip.lift` UI px above the brackets of what it is about, kept inside the view; for this machine's players only | one **prompt** per local commander, chosen by `Prompts` (G0098) in this order: the strike, over him, while he is pinned (an ant's pin; a leech's cling gets none); else what the action key would do, over its **subject** - the readout's `subject` handle, the simulation's own choice; else `UPGRADE`, over him, for `graphic.hud.upgrade.promptSeconds` after he earns a draft - `ui.action.UPGRADES = UPGRADE x{n}` once he holds more than one, as his panel's tell counts them; while he is down, nothing but `ui.action.REDEPLOY = REDEPLOY` (the redeploy key, `[F]` / `[B]`), over him above his **down mark**, once his window is open (G0109); while he chooses where he comes back and has not confirmed it, down or gone, at his **return point** above its arrows instead (G0131) - over him while that place is out of view and he has a body, and stacked by place. `ui.prompt.press = [{key}] {verb}` or, for a hold (stabilise, a door), `ui.prompt.hold = HOLD [{key}] {verb}` with a one-pixel fill along its foot in `graphic.color.actionMark` as the work is done; the verb is `ui.action.*`; the key in his seat's words (`PromptKeys`: seat 0 the keyboard, its mouse buttons `LMB`/`RMB`; every other seat a pad, through `PadLabels`). Neutral text on a backing in the bars' colour at `graphic.action.chip.alpha`, easing to `.occludedAlpha` over `.fadeSeconds` while an alien body is under it - one a tree's foliage hides does not count (G0072). `LEAVE`, while he is aboard, smaller and dim. Framed in his colour while more than one player is in the game; several over one thing stack, lowest slot nearest it. Hidden while a menu covers the view. In the world beneath, drawn under the trees (G0072): corner **brackets** in `graphic.color.actionMark` on each local commander's subject - round a doorway's rectangle for a door, never a ring - faint ones (`graphic.action.faintAlpha`) on what else the key could act on within `graphic.action.noticeDistance` of a commander free to act (`Reach.offers`), and smaller ticks in `graphic.color.pickupMark` on a touch pickup worth something to such a commander near it (`Grants.worthTo`) | built (G0098 stage 2) |
| `UI:hud/bottom/roll-call` | `HudSlot.ROLL_CALL` | bottom bar, instead of the panels, swapped by `controls.key.rollCall` (`` ` ``); `graphic.hud.rollCall` opens a level on it | one compact row per player - colour, status, tally - for games of more than four. `ui.hud.rollCall = ROLL CALL - PLACEHOLDER` for now | placeholder; design open (plan section 19) |
| `UI:hud/view/reticle` | `HudSlot.RETICLE` | over everything: the keyboard player's at the pointer's screen position, a pad player's `graphic.hud.reticle.padDistance` world units along his aim | the player's reticle, in his colour, outlined (plan 7.5). Each off by default (`graphic.hud.reticle.keyboard`, `.pads`); with the keyboard's off, the system pointer shows | built |

Four panels always fit: a quarter is 160 UI px on every 16:9 and 16:10 screen, and the plan's pixel
budget (7.2) holds label, status, weapon and tally in a 19-character text column. A quarter under 160
(4:3) drops the portrait and nothing else. Panels never move when a player joins or leaves
(`PanelLayout`, plan 7.2).

Do not build: a minimap anywhere (G0008); the action prompt in the terminal (it belongs beside the
commander - G0021 and the alpha-phase row); anything drawn over the view in `UI:play` except modals,
the scrim, the paused banner, the toast, the prompts, the reticle and world-space marks; a prompt or a bracket
in red, a ring as the action's highlight, or a subject chosen by facing (G0098); a full-screen effect for one
player's state - the screen may be shared (plan section 2).

## 8. Text rules (all pages and slots)

- One monospace pixel font, drawn at integer scale on the UI canvas; widths are `chars x advance`, so
  every fit check is arithmetic and testable without GL.
- Legibility floor: capitals ≥ 6 UI px, digits and lowercase ≥ 5, so at `s = 2` (720p, 768p, the
  Steam Deck) nothing is under 10 screen px. The font must also cover Latin Extended-A (plan Q3).
- Single-line slots truncate; the argument is shortened before the template, and the cut ends in
  `...` (ASCII - a pixel font may lack the ellipsis glyph).
- Scenario descriptions wrap on words to two lines, then truncate.
- Numbers in tallies are right-aligned in a fixed width; in the panel, above 999 they show `999+`.
- A glyph the font does not have draws as `?`; a missing i18n key draws as `#key` and is logged once.
- Every template is also checked in a pseudo-locale 30 % longer with diacritics; slots degrade, never
  overflow. HUD and menu labels are capitals, as in the mock-ups.

## 9. Placeholder assets

All paths are constants in `Assets` (nothing else names an asset by string). Sources go in
`assets-raw/` and `./gradlew :core:packTextures` packs them into `assets/atlas/game.atlas`; the region
name is the source path without `.png`.

| Source (`assets-raw/`) | Region | Used by | Size (UI px or texels) |
|---|---|---|---|
| `ui/pixel.png` | `ui/pixel` | bars, fills, lines | 1 x 1 white |
| `ui/panel.9.png` | `ui/panel` | page and modal frames | nine-patch, 12 x 12 |
| `ui/overlay.9.png` | `ui/overlay` | dev overlay border (red, as the mock-up) | nine-patch, 8 x 8 |
| `ui/selection.9.png` | `ui/selection` | selection ring | nine-patch, 8 x 8 |
| `ui/cursor.png` | `ui/cursor` | pointer in pages | 8 x 8 |
| `ui/portrait/commander_<pose>.png` | `ui/portrait/commander_<pose>` | portrait; poses `idle blink fire strain down kia` | 32 x 32, greyscale, tinted per player |
| `ui/reticle.png` | `ui/reticle` | the keyboard player's aim point | 9 x 9, white with a one-texel dark outline, tinted |
| `ui/icon/kills.png`, `goals.png`, `healed.png` | `ui/icon/...` | the tally's compact form - a skull, a flag, a green plus (never a red cross) | 7 x 7 |
| `puppet/commander/...` | see plan section 10.6 | the commander in the world | 32 x 32 per frame |

Not in the atlas: `assets/ui/fonts/monogram/monogram-bitmap.json` (monogram by Vinícius Menézio,
CC0, credits beside it; built into a font at start-up by `UiFont`, falling back to the hand-drawn
`PixelFont`), `assets/ui/skin.json` (scene2d skin naming the regions above),
`assets/i18n/ui.properties` (every label key in this file). Every one of them has a programmatic
fallback, so a missing file degrades the look and never stops the game (plan section 13).

## 10. Motion, feedback and accessibility (all pages and slots)

The rules are the plan's (sections 6.4, 6.5, 7.0, 7.4); what every page and slot must honour:

- Motion says that something changed or it is not built. Pages move within 0.12 s, the scrim within
  0.08 s, the selection instantly - and a press during any of it finishes it and is applied. Nothing moves
  in the bars when nothing changed.
- Everything that moves or flashes reads `graphic.ui.motionScale` / `graphic.ui.flashScale`; 0 turns
  it off. Nothing flashes more than three times a second.
- HUD text is neutral. A player's colour marks only him (his frame, his label, his reticle). Alert red
  is for DOWN, OVERHEAT, REDEPLOY and PINNED, inside the bars, as black text on red. Nothing UI-red over the view -
  but one thing: the **down mark** over a commander who is down (G0109), a black disc with a red X, drawn in the world
  for every player (`graphic.downMark.*`). A saltire, never a red cross.
- Never colour alone: every state has a word or a shape as well.
- Hints show the glyphs of the device the player last used. A prompt shows its seat's (G0098): seat 0 is the keyboard and
  every other seat its pad, with no switching while a level runs.
- The in-world prompts can be switched off (`UI:main/controls`, PROMPTS); nothing else that shows state can.
