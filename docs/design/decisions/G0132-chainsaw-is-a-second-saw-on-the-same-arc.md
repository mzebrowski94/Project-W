# G0132: Chainsaw is a second saw on the same arc

**Status.** accepted

**Trigger.** Chainsaw; a melee swing made of more than one body; the reach of the hand strike; the clinch carry.

**Enforced by.** `ChainsawTest`, `SimConfigTest.refusesAnOuterSawCarryThatWouldStopShortOfTheCommander`,
`.carriesAKillByEitherSawIntoHimWithEveryUpgradeAtItsHighestRank`, `SawMarkTest`.

**Settled with Mateusz** (the feature ticket); the shared-blow ring and the outer saw's carry of 34 are the
implementer's, taken in an AFK run - provisional, for review.

**Amends G0014** - *the carry must be able to cross the gap*: there are now two gaps, one a saw, and each saw declares
its own carry (`sim.melee.clinchCarrySpeed`, `sim.melee.outerSawCarrySpeed`, on the one decay). `SimConfig` checks
both, and `SimConfigTest` holds both at every upgrade's highest rank.

**Constraint.**

- **Chainsaw** is a personal upgrade, one rank, tier 2. Cooldown, active time and damage are unchanged.
- **A swing with it is two saws**: the inner where the sweep always was, the outer at `sim.melee.outerSawReach` on the
  same arc, as wide - each an ordinary strike entity with a round body (G0005). Shipped at reach plus twice the
  radius, 5.6, so the two cover 0.8 to 7.2 from his middle without a gap.
- **Still one blow.** The saws of one swing are linked by handle in a ring (`Strike.nextSaw`); the first to land
  spends the rest's contact cooldown in `CollisionSystem`. What the upgrade buys is reach.
- **As numbers.** `outerSawReach` is on the melee definition every swinger carries from spawn; the `outer_saw` stat,
  zero for everybody, is read once where a swing is released (`Modifiers.outerSaw`). No branch on holding it.
- **The look.** Every strike, the plain sweep included, is drawn in `graphic.color.strike` as a polygon of
  `graphic.saw.teeth` teeth turning `spinDegreesPerUnit` per world unit it has travelled along its arc - published as
  `Appearance.spin`, so the renderer reads only the strike's state (G0003).

**DO NOT BUILD** - rejected, and likely to be re-proposed.

**No:** *A saw-shaped collider.* The teeth are a picture; G0005's *Revisit when* - a shape a circle cannot approximate
- is not met by a circle drawn with teeth.

**No:** *A blow for each saw.* Two blows a swing would make the counter mow a pack; the hand strike answers one thing.

**No:** *A Chainsaw component, marker or a branch on holding it.* An upgrade changes numbers (ADR 0017); the outer
saw is off at zero for everybody who does not hold it.

**No:** *Raising the one clinch carry until it crosses the outer saw's gap.* Every ordinary clinch would then shove
him back over twice the distance it needs; the outer saw carries its own.

**Revisit when** a melee weapon needs more than two saws, or saws on different arcs - then the second saw's numbers
become a list on the melee definition, not a third field.
