# G0133: The railgun spools into a lance

**Status.** accepted

**Trigger.** A gun that fires something different when the trigger is held; a shot built up over time; a
stream of fire that outlives the press; anything wanting the railgun to do more than one slug a pull.

**Enforced by.** `LanceTest` - every row of `combat.md` that names G0133; `SimConfigTest.refusesALanceWhoseGunDoesNotPierce`,
`.refusesALanceLandingLessThanAPointAShot`; `LanceMarkTest` for the look's timing.

**Provisional, for review** - built in an AFK run. **Settled with Mateusz, 2026-12-04** (brief): the words, the input, the slow, the lance's shape, who may, and the
look. The rest below was settled in the AFK run and is provisional, for review.

**Constraint.**

- **Words.** Holding is **spool**, what a full spool fires is a **lance**. Never *charge*, *charged* or *beam*.
- **Input.** Holding fire spools the gun. Let go before it is full, or click, and the ordinary shot fires on release;
  let go full and the lance fires. A dash, going down, a stun, a grip, getting on a turret or opening a crate cuts the
  spool short: nothing fires and nothing is spent. A gun that has overheated cannot start one.
- **Him.** His pace falls linearly from full to nothing over the spool - a slow from the gun he holds, the laser's
  kind, never a stun. His aim is live; it is how he chooses where the lance goes. He stands still while it fires.
- **The lance.** About half a second of the laser's kind of shot along the aim he had at release, frozen there - a
  stream of simulated shots of a gun no man carries (`railgun_lance`), each drawn as a line back to the muzzle,
  piercing everything alive and stopped by scenery and rock (no hitscan). A body in it takes one blow each pierce
  interval; what it lands in all is `lance.damage`. It runs the whole heat bar to overheat, a reload drawn as the arc
  (G0058). The ordinary shot costs what it always has.
- **Who.** The commander. `lance.spoolSeconds` on the gun, zero on every other: "zero means off", and his fire path is
  the one reader, so a railgun in a trooper's hands fires as it always has.
- **Look.** A ball growing at the muzzle with the spool and streaks drawn in towards it from round him; a short flash
  when it is full. The lance at 80 % opacity for its half second, then narrowing and fading for about 0.3 s - all on
  the renderer, from what the simulation publishes (G0003).

**Tuned after play, 2026-12-04** (Mateusz): the lance reaches three times as far - 180, about two thirds of a biome - in the same half second, and the railgun comes back from overheat 30 % sooner (`heat.resumeBelow` 0.4 to 0.58: five seconds to three and a half).

**Settled in the AFK run** (provisional, for review):

- **The lance's damage stops with its half second.** Each of its shots flies no further than the lance has time
  left - its gun's reach, or less - so no shot of it lands after the half second. The cost: a body further off is in
  the lance for less of it and takes less, by the time its shots take to reach it: all thirty shots at the muzzle, twenty-one
  at 60 units, one at the full 180. **The first thing to play-test.** A faster lance gun narrows it, at the cost of
  the pierce window below. *Alternative*: shots fly their whole reach and a body anywhere in the line takes the full damage -
  rejected because then it deals damage for as long as its last shots fly, past the half second the brief gave it.
- **One blow per pierce interval is one shot per pierce interval.** The lance's gun fires a shot every
  `cooldownSeconds`, which is its `pierceIntervalSeconds`, and each shot lands once on each body it crosses (its own
  pierce window, G0019's row). The gun fires every tick at 360 a second - one tick of flight is a brute across - so the
  window covers one body's crossing and still ends before a grunt touching it has been passed. *Alternative*: a slower gun on a longer window - rejected, the
  reach Mateusz asked for after play (180, about two thirds of a biome) could not be crossed inside the half second.
- **The total is split exactly.** Shot *i* of *n* lands `damage·(i+1)/n - damage·i/n` in whole points, so the shots add
  up to `lance.damage` with no rounding at all; the gun's damage upgrades scale the total first (G0127, G0054).
- **A dash is refused while the lance fires**, the press spent as it is when he is held: he stands still. A stun, a
  grip, going down or getting on a turret ends a lance that is firing; its heat is already spent.
- **A spool starts only on a ready gun.** Held while the gun is still on its cooldown, the spool waits for it. Held
  through an interruption, it waits for the trigger to be let go.
- **Each shot's line is one shot's spacing long** - its gun's speed times its cadence - so the stream joins into one
  unbroken line back to the muzzle. *Alternative*: every shot's line all the way back to the muzzle, as the laser's -
  rejected because thirty lines at 80 % lying on each other read as opaque, not as the 80 % the brief gave the lance.
- **The fade is published, not remembered.** The commander's appearance carries where the lance left from, its
  frozen aim, how far its first shot got, and how long ago it ended; the renderer narrows and fades that line by
  `graphic.properties`. Every point on it is on the path a real shot took.

**DO NOT BUILD** - rejected, and likely to be re-proposed.

**No:** *A hitscan ray for the lance.* No hitscan (`combat.md`); the lance is shots like the beam.

**No:** *A spool on the trooper's railgun or an alien's gun.* The brief keeps it the commander's; a trooper would
spool on judgement nobody could read.

**No:** *Shots that keep landing after the lance's half second.* The brief gives the lance half a second of damage;
the fade is cosmetic.

**No:** *A stun while spooling.* A slow, so he can still be pushed, still aim, and still dash out of it.

**Revisit when** a second gun wants a spool, or the far end of the lance plays too weak.
