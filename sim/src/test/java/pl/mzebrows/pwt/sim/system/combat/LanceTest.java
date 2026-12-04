package pl.mzebrows.pwt.sim.system.combat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static pl.mzebrows.pwt.sim.AlphaWorlds.count;
import static pl.mzebrows.pwt.sim.AlphaWorlds.ground;
import static pl.mzebrows.pwt.sim.AlphaWorlds.steps;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import org.junit.jupiter.api.Test;
import pl.mzebrows.pwt.sim.CommanderInput;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.Simulation;
import pl.mzebrows.pwt.sim.component.Appearance;
import pl.mzebrows.pwt.sim.component.Crate;
import pl.mzebrows.pwt.sim.component.Damage;
import pl.mzebrows.pwt.sim.component.Health;
import pl.mzebrows.pwt.sim.component.Heat;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Projectile;
import pl.mzebrows.pwt.sim.component.Slowed;
import pl.mzebrows.pwt.sim.component.Stunned;
import pl.mzebrows.pwt.sim.component.Trooper;
import pl.mzebrows.pwt.sim.component.Velocity;
import pl.mzebrows.pwt.sim.component.Weapon;
import pl.mzebrows.pwt.sim.def.Harm;
import pl.mzebrows.pwt.sim.def.LanceDef;
import pl.mzebrows.pwt.sim.def.PickupKind;
import pl.mzebrows.pwt.sim.def.Ticks;
import pl.mzebrows.pwt.sim.def.WeaponDef;
import pl.mzebrows.pwt.sim.def.WeaponKind;

/**
 * The railgun's spool and its lance (G0133): held, the commander's railgun spools and slows him to a standstill; let go
 * short of full it fires its ordinary shot, let go full a lance - half a second of piercing shots along the aim he had
 * at release, none landing after it, running the bar to overheat. At the shipped numbers, which is the gun he plays.
 */
class LanceTest {

    private static final float X = 30f;

    private static final float Y = 50f;

    /** Fire held, aimed along the lane to his right. */
    private static final CommanderInput HOLD = new CommanderInput(0f, 0f, X + 40f, Y, true, false);

    private static final CommanderInput LET_GO = HOLD.notFiring();

    /**
     * More slugs than a trigger held as long as {@link #lanceAndWait} could fire one by one, so damage past it is the
     * lance's.
     */
    private static final int SLUGS_WHILE_HELD = 3;

    /** Fire held while pushing the stick right, aimed the same way. */
    private static final CommanderInput WALK_HOLDING = new CommanderInput(1f, 0f, X + 40f, Y, true, false);

    // ---- release ----

    @Test
    void firesNothingWhileTheTriggerIsHeld() {
        Simulation simulation = world();
        armed(simulation);

        steps(simulation, spool(simulation) + 5, HOLD);

        assertThat(count(simulation, Projectile.class)).isZero();
    }

    @Test
    void firesTheOrdinaryShotOnReleaseBeforeTheSpoolIsFull() {
        Simulation simulation = world();
        armed(simulation);

        steps(simulation, spool(simulation) / 2, HOLD);
        simulation.step(LET_GO);

        assertThat(count(simulation, Projectile.class)).isOne();
        assertThat(onlyShot(simulation).piercing).isTrue();
    }

    @Test
    void firesTheOrdinaryShotOnASingleClick() {
        Simulation simulation = world();
        armed(simulation);

        simulation.step(HOLD);
        simulation.step(LET_GO);

        // Fired on the release, not the press: one tick of flight behind it, not two.
        assertThat(count(simulation, Projectile.class)).isOne();
        assertThat(flown(simulation)).isLessThan(oneTickOf(simulation) * 1.5f);
    }

    @Test
    void costsTheOrdinaryShotWhatItAlwaysHas() {
        Simulation simulation = world();
        Entity commander = armed(simulation);

        simulation.step(HOLD);
        simulation.step(LET_GO);

        float perShot = railgun(simulation).heat().perShot();
        assertThat(commander.getComponent(Heat.class).value).isCloseTo(perShot, within(0.01f));
        assertThat(commander.getComponent(Heat.class).locked).isFalse();
    }

    @Test
    void firesALanceOnReleaseOnceTheSpoolIsFull() {
        Simulation simulation = world();
        armed(simulation);

        fullSpool(simulation);
        simulation.step(LET_GO);
        steps(simulation, cadence(simulation) * 3, LET_GO);

        assertThat(shotsInTheAir(simulation)).isGreaterThanOrEqualTo(3);
    }

    @Test
    void runsTheWholeHeatBarToOverheat() {
        Simulation simulation = world();
        Entity commander = armed(simulation);

        fullSpool(simulation);
        simulation.step(LET_GO);

        assertThat(commander.getComponent(Heat.class).locked).isTrue();
    }

    // ---- him ----

    @Test
    void slowsHimLinearlyToAStandstillOverTheSpool() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        float pace = simulation.config().commander().speed();

        steps(simulation, spool(simulation) / 2, WALK_HOLDING);
        float halfway = commander.getComponent(Velocity.class).x;
        steps(simulation, spool(simulation) / 2 + 2, WALK_HOLDING);
        float full = commander.getComponent(Velocity.class).x;

        assertThat(halfway).isBetween(pace * 0.4f, pace * 0.6f);
        assertThat(full).isCloseTo(0f, within(1e-4f));
    }

    /** Glue or a hit that slows him worse runs its own clock: the spool never cuts it down to its own. */
    @Test
    void leavesAWorseSlowOnHimToRunItsOwnClock() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        int worse = spool(simulation) * 2;
        commander.getComponent(Slowed.class).apply(0.1f, worse);

        steps(simulation, spool(simulation) / 4, HOLD);
        steps(simulation, spool(simulation) / 4, LET_GO);

        assertThat(commander.getComponent(Slowed.class).factor()).isCloseTo(0.1f, within(1e-4f));
    }

    @Test
    void keepsHisAimLiveWhileHeSpools() {
        Simulation simulation = world();
        armed(simulation);

        steps(simulation, spool(simulation) - 1, HOLD);
        CommanderInput up = new CommanderInput(0f, 0f, X, Y + 40f, true, false);
        steps(simulation, 2, up);
        simulation.step(up.notFiring());
        steps(simulation, cadence(simulation) * 2, LET_GO);

        assertThat(shotsInTheAir(simulation)).isGreaterThan(1);
        for (Entity shot : shots(simulation)) {
            Velocity velocity = shot.getComponent(Velocity.class);
            assertThat(Math.abs(velocity.x)).isLessThan(Math.abs(velocity.y) * 0.01f);
            assertThat(velocity.y).isPositive();
        }
    }

    @Test
    void holdsHimStillWhileTheLanceFires() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        fullSpool(simulation);
        float startX = commander.getComponent(Position.class).x;

        simulation.step(LET_GO);
        steps(simulation, lance(simulation) / 2, new CommanderInput(1f, 0f, X + 40f, Y, false, false));

        assertThat(commander.getComponent(Position.class).x).isEqualTo(startX);
    }

    // ---- the lance ----

    @Test
    void keepsTheLanceAlongTheAimHeHadWhenHeLetGo() {
        Simulation simulation = world();
        armed(simulation);
        fullSpool(simulation);
        simulation.step(LET_GO);

        steps(simulation, lance(simulation) / 2, new CommanderInput(0f, 0f, X, Y + 40f, false, false));

        assertThat(shotsInTheAir(simulation)).isGreaterThan(1);
        for (Entity shot : shots(simulation)) {
            assertThat(shot.getComponent(Velocity.class).y).isZero();
            assertThat(shot.getComponent(Velocity.class).x).isPositive();
        }
    }

    @Test
    void piercesEverythingAliveInItsLine() {
        Simulation simulation = world();
        armed(simulation);
        Entity near = tough(simulation, X + 10f);
        Entity far = tough(simulation, X + 20f);

        lanceAndWait(simulation);

        // More than the slugs a held trigger could have fired meanwhile: the lance went through the first into the
        // second.
        int slug = SLUGS_WHILE_HELD * railgun(simulation).damage();
        assertThat(hurt(near)).isGreaterThan(slug);
        assertThat(hurt(far)).isGreaterThan(slug);
    }

    @Test
    void isStoppedByScenery() {
        Simulation simulation = world();
        armed(simulation);
        Entity before = tough(simulation, X + 8f);
        simulation.spawnObstacle(X + 16f, Y);
        Entity behind = tough(simulation, X + 26f);

        lanceAndWait(simulation);

        assertThat(hurt(before))
                .isGreaterThan(SLUGS_WHILE_HELD * railgun(simulation).damage());
        assertThat(hurt(behind)).isZero();
    }

    /** Standing in it at the muzzle, a body takes every shot it fires: the whole of {@code lance.damage}. */
    @Test
    void landsItsWholeDamageOnABodyInItForTheWholeLance() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        float muzzle = simulation.config().commander().radius() + 3f;
        Entity close = tough(simulation, X + muzzle);

        lanceAndWait(simulation);

        assertThat(commander.getComponent(Weapon.class).kind).isEqualTo(WeaponKind.RAILGUN);
        assertThat(hurt(close)).isEqualTo(railgun(simulation).lance().damage());
    }

    @Test
    void leavesNothingOfItInTheAirOnceItsTimeIsUp() {
        Simulation simulation = world();
        armed(simulation);
        fullSpool(simulation);
        simulation.step(LET_GO);

        steps(simulation, lance(simulation) + 1, LET_GO);

        assertThat(count(simulation, Projectile.class)).isZero();
    }

    // ---- cut short ----

    @Test
    void firesNothingAndCostsNothingWhenADashCutsTheSpoolShort() {
        Simulation simulation = world();
        Entity commander = armed(simulation);

        fullSpool(simulation);
        simulation.step(HOLD.dashing(true));
        steps(simulation, 3, LET_GO);

        assertThat(count(simulation, Projectile.class)).isZero();
        assertThat(commander.getComponent(Heat.class).value).isZero();
    }

    @Test
    void firesNothingAndCostsNothingWhenAStunCutsTheSpoolShort() {
        Simulation simulation = world();
        Entity commander = armed(simulation);

        fullSpool(simulation);
        commander.getComponent(Stunned.class).apply(3, 0f);
        steps(simulation, 6, LET_GO);

        assertThat(count(simulation, Projectile.class)).isZero();
        assertThat(commander.getComponent(Heat.class).value).isZero();
    }

    @Test
    void firesNothingAndCostsNothingWhenHeGoesDown() {
        Simulation simulation = world();
        Entity commander = armed(simulation);

        fullSpool(simulation);
        commander.getComponent(Damage.class).land(0, Harm.DOWN);
        // The blow is recorded after his trigger is read this tick, so he goes down still holding it.
        simulation.step(HOLD);
        steps(simulation, 3, LET_GO);

        assertThat(count(simulation, Projectile.class)).isZero();
        assertThat(commander.getComponent(Heat.class).value).isZero();
    }

    @Test
    void firesNothingAndCostsNothingWhenHeOpensACrate() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        Entity crate = simulation.spawnPickup(PickupKind.CRATE, X - 3f, Y);

        steps(simulation, spool(simulation), HOLD);
        simulation.step(HOLD.acting(true));
        steps(simulation, 3, LET_GO);

        assertThat(crate.getComponent(Crate.class).open()).isTrue();
        assertThat(count(simulation, Projectile.class)).isZero();
        assertThat(commander.getComponent(Heat.class).value).isZero();
    }

    @Test
    void spoolsAgainOnlyOnceTheTriggerHasBeenLetGo() {
        Simulation simulation = world();
        armed(simulation);

        fullSpool(simulation);
        simulation.step(HOLD.dashing(true));
        steps(simulation, spool(simulation) + 2, HOLD);
        simulation.step(LET_GO);

        assertThat(count(simulation, Projectile.class)).isZero();

        steps(simulation, spool(simulation) + 2, HOLD);
        simulation.step(LET_GO);
        steps(simulation, cadence(simulation) * 2, LET_GO);

        assertThat(shotsInTheAir(simulation)).isPositive();
    }

    @Test
    void startsNoSpoolOnAGunThatHasOverheated() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        commander.getComponent(Heat.class).spend(1f);
        float pace = simulation.config().commander().speed();

        steps(simulation, spool(simulation) / 2, WALK_HOLDING);

        assertThat(commander.getComponent(Velocity.class).x).isCloseTo(pace, within(1e-4f));
    }

    // ---- who ----

    @Test
    void firesAsItAlwaysHasInATroopersHands() {
        Simulation simulation = world();
        simulation.spawnCommander(X, Y + 40f);
        Entity trooper = simulation.spawnTrooper(X, Y);
        trooper.getComponent(Weapon.class)
                .set(
                        WeaponKind.RAILGUN,
                        railgun(simulation),
                        simulation.config().tickSeconds());
        trooper.getComponent(Trooper.class).look(1f, 0f);
        simulation.spawnEnemy(X + 25f, Y);

        int ticks = 0;
        while (count(simulation, Projectile.class) == 0
                && ticks++ < Ticks.of(4f, simulation.config().tickSeconds())) {
            simulation.step();
        }

        assertThat(count(simulation, Projectile.class)).isOne();
        assertThat(trooper.getComponent(Heat.class).locked).isFalse();
    }

    @Test
    void firesOnThePressForAGunThatNamesNoSpool() {
        SimConfig config = SimConfig.defaults().withWeapon(WeaponKind.RAILGUN, gun -> gun.withLance(LanceDef.off()));
        Simulation simulation = new Simulation(config, ground().build());
        armed(simulation);

        simulation.step(HOLD);

        assertThat(count(simulation, Projectile.class)).isOne();
    }

    // ---- what the renderer reads ----

    @Test
    void publishesHowFarTheSpoolHasGone() {
        Simulation simulation = world();
        Entity commander = armed(simulation);

        steps(simulation, spool(simulation) / 2, HOLD);
        float halfway = commander.getComponent(Appearance.class).spool;
        steps(simulation, spool(simulation), HOLD);

        assertThat(halfway).isBetween(0.4f, 0.6f);
        assertThat(commander.getComponent(Appearance.class).spool).isEqualTo(1f);
    }

    @Test
    void publishesTheLanceWhileItFiresAndHowLongAgoItEnded() {
        Simulation simulation = world();
        Entity commander = armed(simulation);
        fullSpool(simulation);
        simulation.step(LET_GO);
        steps(simulation, lance(simulation) / 2, LET_GO);

        Appearance appearance = commander.getComponent(Appearance.class);
        assertThat(appearance.lancing).isTrue();
        assertThat(appearance.lanceX).isPositive();
        assertThat(appearance.lanceReach).isPositive();

        steps(simulation, lance(simulation), LET_GO);

        assertThat(appearance.lancing).isFalse();
        assertThat(appearance.lanceAgo).isPositive();
        assertThat(appearance.spool).isZero();
    }

    // ---- helpers ----

    private static Simulation world() {
        return new Simulation(SimConfig.defaults(), ground().build());
    }

    private static Entity armed(Simulation simulation) {
        Entity commander = simulation.spawnCommander(X, Y);
        commander
                .getComponent(Weapon.class)
                .set(
                        WeaponKind.RAILGUN,
                        railgun(simulation),
                        simulation.config().tickSeconds());
        return commander;
    }

    private static WeaponDef railgun(Simulation simulation) {
        return simulation.config().weapon(WeaponKind.RAILGUN);
    }

    private static int spool(Simulation simulation) {
        return Ticks.of(
                railgun(simulation).lance().spoolSeconds(), simulation.config().tickSeconds());
    }

    private static int lance(Simulation simulation) {
        return Ticks.of(
                railgun(simulation).lance().seconds(), simulation.config().tickSeconds());
    }

    private static int cadence(Simulation simulation) {
        WeaponDef gun = simulation.config().weapon(railgun(simulation).lance().gun());
        return Ticks.of(gun.cooldownSeconds(), simulation.config().tickSeconds());
    }

    private static void fullSpool(Simulation simulation) {
        steps(simulation, spool(simulation) + 1, HOLD);
    }

    /** A full spool let go, and long enough afterwards that the lance and everything it fired are over. */
    private static void lanceAndWait(Simulation simulation) {
        fullSpool(simulation);
        simulation.step(LET_GO);
        steps(simulation, lance(simulation) * 2, LET_GO);
    }

    /** Something in the lane far too tough for the lance to kill, so all it takes can be read off it. */
    private static Entity tough(Simulation simulation, float x) {
        Entity grunt = simulation.spawnEnemy(x, Y);
        grunt.getComponent(Health.class).set(1_000_000);
        // Rooted, so it stays in the lane while the lance runs.
        grunt.getComponent(Stunned.class).apply(10_000, 0f);
        return grunt;
    }

    private static int hurt(Entity body) {
        Health health = body.getComponent(Health.class);
        return health.max - health.current;
    }

    private static Iterable<Entity> shots(Simulation simulation) {
        return simulation.engine().getEntitiesFor(Family.all(Projectile.class).get());
    }

    private static Projectile onlyShot(Simulation simulation) {
        return shots(simulation).iterator().next().getComponent(Projectile.class);
    }

    /** Every shot in the air: nothing fires but him, so every one of them is his. */
    private static int shotsInTheAir(Simulation simulation) {
        return count(simulation, Projectile.class);
    }

    /** How far the one shot in the air has come from where it left. */
    private static float flown(Simulation simulation) {
        Entity shot = shots(simulation).iterator().next();
        Projectile projectile = shot.getComponent(Projectile.class);
        Position at = shot.getComponent(Position.class);
        return (float) Math.hypot(at.x - projectile.originX, at.y - projectile.originY);
    }

    /** How far a slug flies in one tick. */
    private static float oneTickOf(Simulation simulation) {
        return railgun(simulation).projectileSpeed() * simulation.config().tickSeconds();
    }
}
