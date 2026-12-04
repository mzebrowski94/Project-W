package pl.mzebrows.pwt.sim.system.combat;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.mzebrows.pwt.sim.AlphaWorlds.BURST_FIRE_COOLDOWN_PERCENT;
import static pl.mzebrows.pwt.sim.AlphaWorlds.BURST_FIRE_HEAT_PERCENT;
import static pl.mzebrows.pwt.sim.AlphaWorlds.BURST_FIRE_KICK;
import static pl.mzebrows.pwt.sim.AlphaWorlds.BURST_FIRE_SPEED_PERCENT;
import static pl.mzebrows.pwt.sim.AlphaWorlds.BURST_GAP;
import static pl.mzebrows.pwt.sim.AlphaWorlds.COOLDOWN;
import static pl.mzebrows.pwt.sim.AlphaWorlds.PROJECTILE_SPEED;
import static pl.mzebrows.pwt.sim.AlphaWorlds.SIDEARM_KICK_SECONDS;
import static pl.mzebrows.pwt.sim.AlphaWorlds.count;
import static pl.mzebrows.pwt.sim.AlphaWorlds.simulation;
import static pl.mzebrows.pwt.sim.AlphaWorlds.steps;
import static pl.mzebrows.pwt.sim.AlphaWorlds.ticksIn;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import pl.mzebrows.pwt.sim.CommanderInput;
import pl.mzebrows.pwt.sim.Life;
import pl.mzebrows.pwt.sim.PlayerInputs;
import pl.mzebrows.pwt.sim.Simulation;
import pl.mzebrows.pwt.sim.component.Damage;
import pl.mzebrows.pwt.sim.component.Heat;
import pl.mzebrows.pwt.sim.component.Invulnerable;
import pl.mzebrows.pwt.sim.component.Projectile;
import pl.mzebrows.pwt.sim.component.Shield;
import pl.mzebrows.pwt.sim.component.Stunned;
import pl.mzebrows.pwt.sim.component.Upgrades;
import pl.mzebrows.pwt.sim.component.Velocity;
import pl.mzebrows.pwt.sim.def.Harm;
import pl.mzebrows.pwt.sim.def.WeaponKind;
import pl.mzebrows.pwt.sim.system.upgrade.Modifiers;
import pl.mzebrows.pwt.sim.system.upgrade.UpgradeKind;

/**
 * Burst Fire: the chooser's sidearm puts three shots in the air one after another for one pull, each along his
 * aim as it leaves. Numbers on the gun, moved by gun effects - nothing asks whether he holds it.
 */
class BurstFireTest {

    private static final CommanderInput FIRE_EAST = new CommanderInput(0f, 0f, 80f, 50f, true, false);
    private static final CommanderInput AIM_EAST = new CommanderInput(0f, 0f, 80f, 50f, false, false);
    private static final CommanderInput AIM_NORTH = new CommanderInput(0f, 0f, 50f, 80f, false, false);

    private static final int GAP = ticksIn(BURST_GAP);

    /** How many times its sideways part a shot's northward part must be for it to have left north. */
    private static final float NEARLY_ALL = 20f;

    @Test
    void putsThreeShotsInTheAirOneGapApartForOnePull() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);

        simulation.step(FIRE_EAST);
        int first = count(simulation, Projectile.class);
        steps(simulation, GAP - 1, AIM_EAST);
        int beforeTheGap = count(simulation, Projectile.class);
        simulation.step(AIM_EAST);
        int second = count(simulation, Projectile.class);
        steps(simulation, GAP, AIM_EAST);
        int third = count(simulation, Projectile.class);
        steps(simulation, GAP * 3, AIM_EAST);

        assertThat(first).isEqualTo(1);
        assertThat(beforeTheGap).isEqualTo(1);
        assertThat(second).isEqualTo(2);
        assertThat(third).isEqualTo(3);
        assertThat(count(simulation, Projectile.class)).isEqualTo(3);
    }

    @Test
    void putsOneShotInTheAirForAPullWithoutIt() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);

        simulation.step(FIRE_EAST);
        steps(simulation, GAP * 3, AIM_EAST);

        assertThat(count(simulation, Projectile.class)).isEqualTo(1);
    }

    /** A started burst finishes with the trigger let go, and each shot follows where he aims as it leaves. */
    @Test
    void sendsEachShotAlongHisAimAtTheMomentItLeaves() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);

        simulation.step(FIRE_EAST);
        steps(simulation, GAP * 3, AIM_NORTH);

        ImmutableArray<Entity> shots = shots(simulation);
        assertThat(shots).hasSize(3);
        int east = 0;
        int north = 0;
        for (Entity shot : shots) {
            Velocity velocity = shot.getComponent(Velocity.class);
            // His own kick moves him a little west of where he aims from, so north is near enough north.
            east += velocity.x > 0f && Math.abs(velocity.y) < 1e-3f ? 1 : 0;
            north += velocity.y > NEARLY_ALL * Math.abs(velocity.x) ? 1 : 0;
        }
        assertThat(east).isEqualTo(1);
        assertThat(north).isEqualTo(2);
    }

    /** Held down, a burst follows a burst at the gun's cooldown, which Burst Fire lengthens. */
    @Test
    void firesBurstAfterBurstAtTheCooldownWhileTheTriggerIsHeld() {
        Simulation simulation = simulation();
        // At the west edge, so the first burst is still in the air when the second leaves.
        simulation.spawnCommander(10f, 50f);
        hold(simulation, 0);
        int between = Math.round(ticksIn(COOLDOWN) * (100 + BURST_FIRE_COOLDOWN_PERCENT) / 100f);

        steps(simulation, between, FIRE_EAST);
        int oneBurst = count(simulation, Projectile.class);
        simulation.step(FIRE_EAST);

        assertThat(oneBurst).isEqualTo(3);
        assertThat(count(simulation, Projectile.class)).isEqualTo(4);
    }

    @Test
    void sendsItsShotsFasterThanThePlainSidearm() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);

        simulation.step(FIRE_EAST);

        assertThat(shots(simulation).first().getComponent(Velocity.class).x)
                .isCloseTo(PROJECTILE_SPEED * (100 + BURST_FIRE_SPEED_PERCENT) / 100f, Offset.offset(1e-3f));
    }

    /** The sidearm has no heat of its own; Burst Fire gives every shot of a burst some. */
    @Test
    void heatsTheSidearmByEveryShotOfABurst() {
        Simulation simulation = simulation();
        Entity commander = simulation.spawnCommander(50f, 50f);
        Entity plain = simulation.spawnCommander(50f, 20f, 1);
        hold(simulation, 0);

        simulation.step(new PlayerInputs().set(0, FIRE_EAST).set(1, new CommanderInput(0f, 0f, 80f, 20f, true, false)));
        steps(simulation, GAP * 2, AIM_EAST);

        assertThat(commander.getComponent(Heat.class).value)
                .isGreaterThan(2 * BURST_FIRE_HEAT_PERCENT / 100f)
                .isLessThanOrEqualTo(3 * BURST_FIRE_HEAT_PERCENT / 100f);
        assertThat(plain.getComponent(Heat.class).value).isZero();
    }

    /** One kick a burst, at its first shot, and the burst goes on through it. */
    @Test
    void kicksHimOnceAtTheFirstShotAndFinishesTheBurstThroughTheKick() {
        Simulation simulation = simulation();
        Entity commander = simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);

        simulation.step(FIRE_EAST);
        boolean kicked = commander.getComponent(Stunned.class).active();
        float thrownBack = commander.getComponent(Velocity.class).x;
        steps(simulation, GAP, AIM_EAST);
        boolean stillKickedAtTheSecondShot =
                commander.getComponent(Stunned.class).active();
        int afterTheSecondShot = count(simulation, Projectile.class);
        steps(simulation, GAP, AIM_EAST);

        assertThat(kicked).isTrue();
        // Thrown back at the kick's speed, a tick of it already bled off.
        assertThat(thrownBack).isNegative().isGreaterThanOrEqualTo(-BURST_FIRE_KICK);
        assertThat(ticksIn(SIDEARM_KICK_SECONDS)).isGreaterThan(GAP);
        assertThat(stillKickedAtTheSecondShot).isTrue();
        assertThat(afterTheSecondShot).isEqualTo(2);
        assertThat(count(simulation, Projectile.class)).isEqualTo(3);
    }

    @Test
    void kicksNobodyWithoutIt() {
        Simulation simulation = simulation();
        Entity commander = simulation.spawnCommander(50f, 50f);

        simulation.step(FIRE_EAST);

        assertThat(commander.getComponent(Stunned.class).active()).isFalse();
    }

    /** Personal (G0049): another slot's commander and every trooper fire a plain sidearm. */
    @Test
    void reachesOnlyTheSidearmOfTheChoosersCommander() {
        Simulation simulation = simulation();
        Entity chooser = simulation.spawnCommander(50f, 50f, 0);
        Entity other = simulation.spawnCommander(50f, 20f, 1);
        Entity trooper = simulation.spawnTrooper(20f, 20f);
        hold(simulation, 0);
        Modifiers modifiers = new Modifiers(simulation.engine(), simulation.config());

        assertThat(modifiers.burstShots(chooser, WeaponKind.SIDEARM, 1)).isEqualTo(3);
        assertThat(modifiers.burstShots(chooser, WeaponKind.SHOTGUN, 1)).isEqualTo(1);
        assertThat(modifiers.burstShots(other, WeaponKind.SIDEARM, 1)).isEqualTo(1);
        assertThat(modifiers.burstShots(trooper, WeaponKind.SIDEARM, 1)).isEqualTo(1);
    }

    /** Weapon Handling shortens the wait between bursts and leaves the gap inside one as it was. */
    @Test
    void shortensTheWaitBetweenBurstsWithWeaponHandlingAndNotTheGapInsideOne() {
        Simulation simulation = simulation();
        simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);
        hold(simulation, UpgradeKind.WEAPON_HANDLING, 1);

        simulation.step(FIRE_EAST);
        steps(simulation, GAP - 1, AIM_EAST);
        int beforeTheGap = count(simulation, Projectile.class);
        simulation.step(AIM_EAST);

        assertThat(beforeTheGap).isEqualTo(1);
        assertThat(count(simulation, Projectile.class)).isEqualTo(2);
    }

    /** A burst cut short by going down is not finished when he gets up: a man off his feet fires nothing. */
    @Test
    void firesNothingMoreOnceHeIsDown() {
        Simulation simulation = simulation();
        Entity commander = simulation.spawnCommander(50f, 50f);
        hold(simulation, 0);

        commander.getComponent(Invulnerable.class).remainingTicks = 0;
        commander.getComponent(Shield.class).up = false;
        simulation.step(FIRE_EAST);
        commander.getComponent(Damage.class).land(0, Harm.DOWN);
        steps(simulation, GAP * 3, AIM_EAST);

        assertThat(Life.down(commander)).isTrue();
        assertThat(count(simulation, Projectile.class)).isEqualTo(1);
    }

    private static void hold(Simulation simulation, UpgradeKind kind, int ranks) {
        pl.mzebrows.pwt.sim.AlphaWorlds.hold(simulation, kind, ranks);
    }

    private static void hold(Simulation simulation, int slot) {
        simulation
                .engine()
                .getEntitiesFor(Family.all(Upgrades.class).get())
                .first()
                .getComponent(Upgrades.class)
                .held
                .add(new Upgrades.Held(UpgradeKind.BURST_FIRE, slot, 1));
    }

    private static ImmutableArray<Entity> shots(Simulation simulation) {
        return simulation.engine().getEntitiesFor(Family.all(Projectile.class).get());
    }
}
