# G0134: Burst Fire turns the sidearm into a burst gun

**Status.** accepted

**Trigger.** Burst Fire; a gun firing more than one shot a pull one after another; heat or kick moved by an upgrade;
a card with more effects than it has lines.

**Enforced by.** `BurstFireTest`, `SimConfigTest.stopsTheSidearmOnTheFifthBurstFiredBackToBackAndReloadsIt`,
`.refusesAnEffectThatLowersHeatOrHeatsEveryGunAtOnce`, `CardTextTest.namesTheGunOnceForARunOfEffectsOnItPackedToTheCardsWidth`,
`.hasWordsForEveryShippedUpgradeThatFitACard`; one reader each - `ArchitectureTest.everyStatIsReadInExactlyOnePlace`.

**Settled with Mateusz** (the feature ticket, AFK run 2026-12-04): the upgrade, its shape, numbers moved by `gun sidearm` effects, heat
that only adds, one light kick a burst, the starting numbers, the heat arc, the glossary word. **The implementer's,
in an AFK run - provisional, for review:** the gap is the gun's and no stat; the stats' forms; the reload; the card's
fold; every shooter finishing a burst; the kick's length and the numbers below.

**Constraint.**

- **Burst Fire** is personal, one rank, tier 1: it reaches the sidearm of the chooser's commander and nobody else's -
  never a trooper's - and lasts through a respawn, as everything a slot holds does (G0049).
- **A burst** (glossary) is a number on every gun, `burst.shots`, one - no burst - for all of them, with the gap between
  its shots, `burst.gapSeconds`, the gun's own (the sidearm's 0.06 s). An upgrade moves the count (`BURST_SHOTS`, a
  gun's count); **nothing moves the gap**, Weapon Handling included: it shortens the wait between bursts only.
- **One pull, then the rest.** `Guns.pull` fires the first shot and pays the pull's costs - cooldown, heat, kick;
  `Guns.follow` fires each later shot when its gap has run, paying its heat alone, along the burst's aim, which the
  commander steers to where he aims that tick. Every shooter that pulls calls `follow` once a tick, so a gun that
  bursts bursts in anybody's hands. A started burst finishes, through its own kick and any hold; the next pull waits
  for it (`Guns.ready`); only a man off his feet fires no more of it.
- **As numbers**, on `gun sidearm` effects: `burst_shots` +2 (three a pull), `fire_cooldown` +50 % (0.40 to 0.6 s),
  `shot_speed` +50 % (60 to 90), `heat_per_shot` +13 (% of the bar a shot), `kick` +8 (world units a second). Damage is
  unchanged (50). No class, component or branch asks whether he holds it.
- **Heat only adds.** `heat_per_shot` is a count in whole percent of the bar, moved only by a gun effect naming the
  one gun it heats and never down: `Effect` refuses a plain `count` on any gun's count and a negative heat effect.
  The sidearm's bar cools at 0.35 a second and, stopped, empties before it fires again - a reload, as the shotgun's
  (G0079): the fifth burst fired back to back stops it, the fourth never does. So it is never the gun held down
  instead of the beam.
- **One kick a burst**, at its first shot, for the sidearm's `recoilSeconds` (0.08 s, longer than the gap, so the
  burst goes on through it): 8 a second, lighter than the shotgun's 14 over the same time.
- **The card** names the gun once for a run of gun effects on one gun and packs each effect's short form into the
  card's lines: `OWN SIDEARM BURST +2 WAIT +50%` / `SPEED +50% HEAT +13% KICK +8`. Generated from the effects, as
  every card is (pillar 5). His heat arc shows over the sidearm once it holds any heat, as over every gun.

**DO NOT BUILD** - rejected, and likely to be re-proposed.

**No:** *Firing the burst through the boss's barrage.* A barrage is a creature's phase machine - wind-up, salvos, rest
- aimed at what it hunts and paying nothing (G0048); a burst is a pull that pays. The two share what one shot of
them puts in the air, `Guns.volley`, and nothing else.

**No:** *A burst sidearm as a second gun kind the upgrade swaps in.* An upgrade changes numbers, never what an entity
is made of (ADR 0017); swapping a gun is a pickup's.

**No:** *A gap moved by an upgrade, or by Weapon Handling.* The gap is what makes it a burst; a gap of nothing is a
volley.

**No:** *Heat on every gun at once, or an upgrade that cools.* Weapon Handling stays a rate only while nothing lowers
what a shot costs.

**Revisit when** a second gun bursts, a burst wants its own kick or heat apart from a pull's, or a card's short forms
no longer fit two lines.
