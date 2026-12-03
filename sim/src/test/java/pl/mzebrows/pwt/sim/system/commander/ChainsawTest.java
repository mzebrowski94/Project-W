package pl.mzebrows.pwt.sim.system.commander;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.mzebrows.pwt.sim.AlphaWorlds.COMMANDER_RADIUS;
import static pl.mzebrows.pwt.sim.AlphaWorlds.ENEMY_RADIUS;
import static pl.mzebrows.pwt.sim.AlphaWorlds.MELEE_ACTIVE;
import static pl.mzebrows.pwt.sim.AlphaWorlds.MELEE_OUTER_SAW_REACH;
import static pl.mzebrows.pwt.sim.AlphaWorlds.MELEE_RADIUS;
import static pl.mzebrows.pwt.sim.AlphaWorlds.MELEE_REACH;
import static pl.mzebrows.pwt.sim.AlphaWorlds.MELEE_SAW_ACTIVE;
import static pl.mzebrows.pwt.sim.AlphaWorlds.MELEE_SAW_RADIUS;
import static pl.mzebrows.pwt.sim.AlphaWorlds.countLiving;
import static pl.mzebrows.pwt.sim.AlphaWorlds.harmless;
import static pl.mzebrows.pwt.sim.AlphaWorlds.harmlessLeaping;
import static pl.mzebrows.pwt.sim.AlphaWorlds.killed;
import static pl.mzebrows.pwt.sim.AlphaWorlds.simulation;
import static pl.mzebrows.pwt.sim.AlphaWorlds.steps;
import static pl.mzebrows.pwt.sim.AlphaWorlds.ticksIn;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import pl.mzebrows.pwt.sim.CommanderInput;
import pl.mzebrows.pwt.sim.PlayerInputs;
import pl.mzebrows.pwt.sim.Simulation;
import pl.mzebrows.pwt.sim.component.Body;
import pl.mzebrows.pwt.sim.component.Enemy;
import pl.mzebrows.pwt.sim.component.Leap;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Strike;
import pl.mzebrows.pwt.sim.component.Upgrades;
import pl.mzebrows.pwt.sim.def.UnitKind;
import pl.mzebrows.pwt.sim.system.upgrade.UpgradeKind;

/**
 * Chainsaw: a swing of two saws on one arc, the inner one where the hand strike always was and an outer one
 * further out. Each is an ordinary strike body (G0005); they share the swing's one blow, so what the upgrade
 * buys is reach.
 */
class ChainsawTest {

    private static final CommanderInput SWING_EAST = new CommanderInput(0f, 0f, 60f, 50f, false, true);

    /** East of a commander at (50, 50): past anything the inner saw reaches, inside the outer saw's path. */
    private static final float ONLY_THE_OUTER_SAW_X = 54.5f;

    @Test
    void swingsASecondSawFurtherOutOnTheSameArc() {
        Simulation simulation = simulation();
        Entity commander = simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);

        simulation.step(SWING_EAST);

        ImmutableArray<Entity> saws = saws(simulation);
        assertThat(saws).hasSize(2);
        float inner = Math.min(distanceBetween(commander, saws.get(0)), distanceBetween(commander, saws.get(1)));
        float outer = Math.max(distanceBetween(commander, saws.get(0)), distanceBetween(commander, saws.get(1)));
        assertThat(inner).isCloseTo(MELEE_REACH, Offset.offset(0.2f));
        assertThat(outer).isCloseTo(MELEE_OUTER_SAW_REACH, Offset.offset(0.2f));
        assertThat(saws.get(0).getComponent(Strike.class).angle())
                .isCloseTo(saws.get(1).getComponent(Strike.class).angle(), Offset.offset(1e-4f));
    }

    /** Smaller than the plain sweep, and the outer saw touching the inner one: no gap in the band, no overlap. */
    @Test
    void swingsTwoSmallerSawsTouchingEachOther() {
        Simulation simulation = simulation();
        hold(simulation, 0);
        simulation.spawnCommander(50f, 50f);

        simulation.step(SWING_EAST);

        ImmutableArray<Entity> saws = saws(simulation);
        assertThat(saws.get(0).getComponent(Body.class).radius).isEqualTo(MELEE_SAW_RADIUS);
        assertThat(saws.get(1).getComponent(Body.class).radius).isEqualTo(MELEE_SAW_RADIUS);
        assertThat(distanceBetween(saws.get(0), saws.get(1))).isCloseTo(2f * MELEE_SAW_RADIUS, Offset.offset(1e-3f));
    }

    /** A Chainsaw swing sweeps its arc slower than the plain one, and both saws together. */
    @Test
    void sweepsItsArcSlowerThanThePlainSwing() {
        Simulation simulation = simulation();
        hold(simulation, 0);
        simulation.spawnCommander(50f, 50f);

        simulation.step(SWING_EAST);

        for (Entity saw : saws(simulation)) {
            assertThat(saw.getComponent(Strike.class).durationTicks).isEqualTo(ticksIn(MELEE_SAW_ACTIVE));
        }
        assertThat(ticksIn(MELEE_SAW_ACTIVE)).isGreaterThan(ticksIn(MELEE_ACTIVE));
    }

    /** The plain swing keeps its own width and pace: only a Chainsaw swing is smaller and slower. */
    @Test
    void leavesThePlainSwingItsOwnWidthAndPace() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);

        simulation.step(SWING_EAST);

        Entity sweep = saws(simulation).first();
        assertThat(sweep.getComponent(Body.class).radius).isEqualTo(MELEE_RADIUS);
        assertThat(sweep.getComponent(Strike.class).durationTicks).isEqualTo(ticksIn(MELEE_ACTIVE));
    }

    @Test
    void swingsOneSawWithoutIt() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);

        simulation.step(SWING_EAST);

        assertThat(saws(simulation)).hasSize(1);
    }

    /** Personal: only the chooser's commander swings the second saw. */
    @Test
    void swingsOneSawForACommanderWhoseSlotDidNotChooseIt() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 40f, 0);
        simulation.spawnCommander(50f, 60f, 1);
        hold(simulation, 0);

        simulation.step(new PlayerInputs()
                .set(0, CommanderInput.IDLE)
                .set(1, new CommanderInput(0f, 0f, 60f, 60f, false, true)));

        assertThat(saws(simulation)).hasSize(1);
    }

    @Test
    void killsWhatOnlyTheOuterSawReaches() {
        Simulation simulation = standing();
        simulation.spawnCommander(50f, 50f);
        Entity enemy = simulation.spawnEnemy(ONLY_THE_OUTER_SAW_X, 50f);
        hold(simulation, 0);

        steps(simulation, ticksIn(MELEE_SAW_ACTIVE) + 2, SWING_EAST);

        assertThat(killed(enemy)).isTrue();
    }

    /** The same enemy outlives a swing without the upgrade, so the test above is testing the second saw. */
    @Test
    void leavesThatStandingWithoutIt() {
        Simulation simulation = standing();
        simulation.spawnCommander(50f, 50f);
        Entity enemy = simulation.spawnEnemy(ONLY_THE_OUTER_SAW_X, 50f);

        steps(simulation, ticksIn(MELEE_SAW_ACTIVE) + 2, SWING_EAST);

        assertThat(killed(enemy)).isFalse();
    }

    /**
     * Two saws, one blow. One enemy stands where only the outer saw passes, another where only the inner one
     * ends its arc: a swing kills one of them, never both.
     */
    @Test
    void landsAtMostOneBlowWithBothSaws() {
        Simulation simulation = standing();
        simulation.spawnCommander(50f, 50f);
        simulation.spawnEnemy(ONLY_THE_OUTER_SAW_X, 50f);
        simulation.spawnEnemy(50f, 50f + MELEE_REACH + 0.5f);
        hold(simulation, 0);

        steps(simulation, ticksIn(MELEE_SAW_ACTIVE) + 2, SWING_EAST);

        assertThat(countLiving(simulation, Enemy.class)).isEqualTo(1);
    }

    /**
     * The clinch holds at the outer saw's stretch too (G0013, G0014): a leap answered by the outer saw ends
     * with the two of them touching, carried there by the outer saw's own carry.
     */
    @Test
    void endsALethalExchangeWithTheTwoOfThemTouchingWhenTheOuterSawKills() {
        Simulation simulation = lethalLeaping();
        Entity commander = simulation.spawnCommander(50f, 50f);
        Entity enemy = simulation.spawnEnemy(58f, 50f);
        hold(simulation, 0);

        stepUntilAirborne(simulation, enemy);
        float apartAtTheKill = stepUntilKilled(simulation, commander, enemy);
        steps(simulation, ticksIn(MELEE_ACTIVE), SWING_EAST);

        assertThat(apartAtTheKill).isGreaterThan(MELEE_REACH + MELEE_SAW_RADIUS + ENEMY_RADIUS);
        assertThat(killed(commander)).isFalse();
        assertThat(distanceBetween(commander, enemy)).isCloseTo(COMMANDER_RADIUS + ENEMY_RADIUS, Offset.offset(0.01f));
    }

    private static void hold(Simulation simulation, int slot) {
        simulation
                .engine()
                .getEntitiesFor(Family.all(Upgrades.class).get())
                .first()
                .getComponent(Upgrades.class)
                .held
                .add(new Upgrades.Held(UpgradeKind.CHAINSAW, slot, 1));
    }

    private static ImmutableArray<Entity> saws(Simulation simulation) {
        return simulation.engine().getEntitiesFor(Family.all(Strike.class).get());
    }

    private static void stepUntilAirborne(Simulation simulation, Entity enemy) {
        for (int i = 0; i < 60; i++) {
            if (enemy.getComponent(Leap.class).airborne()) {
                return;
            }
            simulation.step();
        }
        throw new IllegalStateException("the enemy never left the ground");
    }

    /** Swings until the enemy is killed, and says how far apart the two were on that tick. */
    private static float stepUntilKilled(Simulation simulation, Entity commander, Entity enemy) {
        for (int i = 0; i < ticksIn(MELEE_SAW_ACTIVE) + 2; i++) {
            simulation.step(SWING_EAST);
            if (killed(enemy)) {
                return distanceBetween(commander, enemy);
            }
        }
        throw new IllegalStateException("the swing never killed it");
    }

    /** Enemies that stand where they are put, so what a swing reaches is all that decides what it kills. */
    private static Simulation standing() {
        Simulation harmlessWorld = harmless();
        return new Simulation(harmlessWorld.config().withUnit(UnitKind.GRUNT, grunt -> grunt.withSpeed(0f)));
    }

    private static Simulation lethalLeaping() {
        Simulation harmlessWorld = harmlessLeaping();
        return new Simulation(harmlessWorld.config().withUnit(UnitKind.GRUNT, grunt -> grunt.withContactDamage(1000)));
    }

    private static float distanceBetween(Entity first, Entity second) {
        Position a = first.getComponent(Position.class);
        Position b = second.getComponent(Position.class);
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
