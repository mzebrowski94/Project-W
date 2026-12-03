package pl.mzebrows.pwt.sim.system.death;

import static org.assertj.core.api.Assertions.assertThat;
import static pl.mzebrows.pwt.sim.AlphaWorlds.CASUALTY_STABILISE;
import static pl.mzebrows.pwt.sim.AlphaWorlds.COMMANDER_BLEED_OUT;
import static pl.mzebrows.pwt.sim.AlphaWorlds.COMMANDER_REDEPLOY_AFTER;
import static pl.mzebrows.pwt.sim.AlphaWorlds.DEATH_THROES;
import static pl.mzebrows.pwt.sim.AlphaWorlds.RESPAWN_DELAY;
import static pl.mzebrows.pwt.sim.AlphaWorlds.TROOPER_REINFORCEMENT_RADIUS;
import static pl.mzebrows.pwt.sim.AlphaWorlds.config;
import static pl.mzebrows.pwt.sim.AlphaWorlds.count;
import static pl.mzebrows.pwt.sim.AlphaWorlds.steps;
import static pl.mzebrows.pwt.sim.AlphaWorlds.ticksIn;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import org.junit.jupiter.api.Test;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.map.TileRect;
import pl.mzebrows.pwt.sim.CommanderInput;
import pl.mzebrows.pwt.sim.Handles;
import pl.mzebrows.pwt.sim.Life;
import pl.mzebrows.pwt.sim.PlayerInputs;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.Simulation;
import pl.mzebrows.pwt.sim.WorldCodec;
import pl.mzebrows.pwt.sim.component.Commander;
import pl.mzebrows.pwt.sim.component.ControlPoint;
import pl.mzebrows.pwt.sim.component.Damage;
import pl.mzebrows.pwt.sim.component.Invulnerable;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Returns;
import pl.mzebrows.pwt.sim.component.Trooper;
import pl.mzebrows.pwt.sim.def.Harm;

/**
 * A commander who is down chooses where he comes back - his <strong>return point</strong> (G0131): the spawn area or any
 * control point taken, nearest where he lies to start with, stepped west to east by his move, confirmed by his redeploy
 * key. Nothing changes in the first part of his bleed-out, and with {@code autoRespawn} off he comes back only once he
 * has said so.
 */
class ReturnTest {

    /** East of the spawn area, which is at the map's west edge in the fixture. */
    private static final float WEST_POINT = 40f;

    private static final float EAST_POINT = 80f;

    private static final float MIDDLE_POINT = 60f;

    private static final float ROW = 50f;

    private static final CommanderInput PRESSING = CommanderInput.IDLE.redeploying(true);

    private static final CommanderInput LEFT = new CommanderInput(-1f, 0f, 0f, 0f, false, false);

    private static final CommanderInput RIGHT = new CommanderInput(1f, 0f, 0f, 0f, false, false);

    /** Into his window: enough of his bleed-out has run for him to redeploy, and his choice is open. */
    private static final int INTO_WINDOW = ticksIn(COMMANDER_REDEPLOY_AFTER) + 2;

    /** From a killing blow to past his throes and delay, with a few ticks to spare. */
    private static final int RETURN = ticksIn(DEATH_THROES + RESPAWN_DELAY) + 3;

    @Test
    void choosesNothingForTheFirstPartOfHisBleedOut() {
        Simulation simulation = new Simulation(config());
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);

        putDown(commander);
        steps(simulation, ticksIn(COMMANDER_REDEPLOY_AFTER) - 3);

        assertThat(Life.casualty(commander)).isTrue();
        assertThat(simulation.returns().choiceOf(0)).isNull();
    }

    @Test
    void opensHisChoiceWhenHisWindowOpens() {
        Simulation simulation = new Simulation(config());
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);

        Returns.Choice choice = simulation.returns().choiceOf(0);
        assertThat(choice).isNotNull();
        assertThat(choice.confirmed()).isFalse();
        assertThat(Life.casualty(commander)).isTrue();
    }

    /** Crow-flies from where he lies: the spawn area is far west of him, the point beside him is nearer. */
    @Test
    void choosesTheCandidateNearestWhereHeLies() {
        Simulation simulation = new Simulation(config());
        Entity west = simulation.spawnControlPoint(WEST_POINT, ROW);
        Entity east = simulation.spawnControlPoint(EAST_POINT, ROW);
        take(west, 1);
        take(east, 2);
        Entity commander = simulation.spawnCommander(WEST_POINT + 5f, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);

        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(west));
        assertThat(simulation.returns().choiceOf(0).x()).isEqualTo(WEST_POINT);
        assertThat(simulation.returns().choiceOf(0).y()).isEqualTo(ROW);
    }

    @Test
    void breaksATieByTheOrderThePointsWereTaken() {
        Simulation simulation = new Simulation(config());
        Entity north = simulation.spawnControlPoint(EAST_POINT, ROW + 20f);
        Entity south = simulation.spawnControlPoint(EAST_POINT, ROW - 20f);
        take(north, 2);
        take(south, 1);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);

        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(south));
    }

    /** West to east by where the points stand, and round again. */
    @Test
    void stepsWestToEastAndWrapsRound() {
        Simulation simulation = new Simulation(config());
        Entity east = simulation.spawnControlPoint(EAST_POINT, ROW);
        Entity west = simulation.spawnControlPoint(WEST_POINT, ROW);
        Entity middle = simulation.spawnControlPoint(MIDDLE_POINT, ROW + 20f);
        take(east, 1);
        take(west, 2);
        take(middle, 3);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW + 5f);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(east));
        assertThat(simulation.returns().choiceOf(0).candidates()).isEqualTo(3);

        press(simulation, RIGHT);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(west));
        press(simulation, RIGHT);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(middle));
        press(simulation, LEFT);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(west));
        press(simulation, LEFT);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(east));
    }

    /** A held lean steps once; it has to come back to the middle before it steps again. */
    @Test
    void stepsOnlyOnAPressOfHisMove() {
        Simulation simulation = new Simulation(config());
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 1);
        take(simulation.spawnControlPoint(EAST_POINT, ROW), 2);
        Entity commander = simulation.spawnCommander(WEST_POINT, ROW);
        float lean = config().commander().returnStep() * 0.5f;

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        long first = simulation.returns().choiceOf(0).point();

        steps(simulation, 10, RIGHT);
        long second = simulation.returns().choiceOf(0).point();
        assertThat(second).isNotEqualTo(first);

        steps(simulation, 3, new CommanderInput(lean, 0f, 0f, 0f, false, false));
        steps(simulation, 3, RIGHT);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(first);
    }

    /** Where the side started is where he comes back while it has taken nothing, and the one place he can. */
    @Test
    void offersTheSpawnAreaOnlyWhileNoPointIsTaken() {
        Simulation simulation = new Simulation(config());
        simulation.spawnControlPoint(WEST_POINT, ROW);
        Entity commander = simulation.spawnCommander(WEST_POINT, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        press(simulation, RIGHT);

        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.NOBODY);
        assertThat(simulation.returns().choiceOf(0).candidates()).isEqualTo(1);
    }

    /** Once a point is taken the spawn area is no longer offered, though it is nearer where he lies. */
    @Test
    void neverOffersTheSpawnAreaOnceAPointIsTaken() {
        Simulation simulation = new Simulation(config());
        Entity far = simulation.spawnControlPoint(EAST_POINT, ROW);
        take(far, 1);
        Entity commander = simulation.spawnCommander(WEST_POINT - 25f, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(far));

        press(simulation, LEFT);
        press(simulation, RIGHT);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(far));
        assertThat(simulation.returns().choiceOf(0).candidates()).isEqualTo(1);
    }

    /** A point taken while he is choosing the spawn area strikes it off: his choice moves to the point nearest it. */
    @Test
    void movesHisChoiceOffTheSpawnAreaOnceAPointIsTaken() {
        Simulation simulation = new Simulation(config());
        Entity point = simulation.spawnControlPoint(EAST_POINT, ROW);
        Entity commander = simulation.spawnCommander(WEST_POINT, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.NOBODY);

        take(point, 1);
        simulation.step();

        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(point));
        assertThat(simulation.returns().choiceOf(0).x()).isEqualTo(EAST_POINT);
    }

    /** A finale's hold, once taken, is somewhere he may come back - never the rally point (G0061) - and nothing untaken is. */
    @Test
    void offersEveryTakenPointHeldAfterwardsIncluded() {
        Simulation simulation = new Simulation(config());
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 1);
        Entity hold = simulation.spawnControlPoint(EAST_POINT, ROW);
        hold.getComponent(ControlPoint.class).holdAfterwards(0f);
        take(hold, 2);
        simulation.spawnControlPoint(60f, 20f);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW + 5f);

        putDown(commander);
        steps(simulation, INTO_WINDOW);

        assertThat(simulation.returns().choiceOf(0).candidates()).isEqualTo(2);
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(Handles.of(hold));
    }

    @Test
    void dropsHisChoiceWhenAFriendStabilisesHim() {
        SimConfig config = config();
        Simulation simulation = new Simulation(config.withCommander(config.commander()
                .withBleedOutSeconds(CASUALTY_STABILISE * 4f)
                .withRedeployAfterSeconds(CASUALTY_STABILISE)));
        Entity down = simulation.spawnCommander(EAST_POINT, ROW, 0);
        simulation.spawnCommander(EAST_POINT + 2f, ROW, 1);

        putDown(down);
        steps(simulation, ticksIn(CASUALTY_STABILISE * 2f));
        assertThat(simulation.returns().choiceOf(0)).isNotNull();
        for (int i = 0; i < ticksIn(CASUALTY_STABILISE) + 2; i++) {
            simulation.step(new PlayerInputs().set(1, CommanderInput.IDLE.acting(true)));
        }

        assertThat(Life.casualty(down)).isFalse();
        assertThat(simulation.returns().choiceOf(0)).isNull();
    }

    /** Lying beside the west point, he steps to the east one and comes back there - not at the rally point. */
    @Test
    void bringsHimBackAtThePlaceHeChose() {
        Simulation simulation = new Simulation(config());
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 2);
        take(simulation.spawnControlPoint(EAST_POINT, ROW), 1);
        Entity commander = simulation.spawnCommander(WEST_POINT, ROW + 5f);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        press(simulation, RIGHT);
        simulation.step(PRESSING);
        steps(simulation, RETURN);

        assertThat(standingAround(simulation, EAST_POINT, ROW)).isTrue();
        assertThat(simulation.returns().choiceOf(0)).isNull();
    }

    @Test
    void locksThePlaceHeConfirmed() {
        Simulation simulation = new Simulation(config());
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 1);
        Entity commander = simulation.spawnCommander(WEST_POINT, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        long chosen = simulation.returns().choiceOf(0).point();
        simulation.step(PRESSING);
        simulation.step();
        press(simulation, RIGHT);

        assertThat(simulation.returns().choiceOf(0).confirmed()).isTrue();
        assertThat(simulation.returns().choiceOf(0).point()).isEqualTo(chosen);
    }

    /** No press, no return: with autoRespawn off he waits, still choosing, until he says so - then he is back. */
    @Test
    void waitsForHisPressOnceHisBleedOutHasRunOut() {
        Simulation simulation = new Simulation(waitingForConsent());
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 1);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);

        putDown(commander);
        steps(simulation, ticksIn(COMMANDER_BLEED_OUT) + RETURN * 3);

        assertThat(count(simulation, Commander.class)).isZero();
        assertThat(simulation.returns().choiceOf(0)).isNotNull();

        // Still choosing while he waits: the one point taken, so a step goes round to it again.
        press(simulation, LEFT);
        simulation.step(PRESSING);
        steps(simulation, 2);

        assertThat(count(simulation, Commander.class)).isEqualTo(1);
        assertThat(standingAround(simulation, WEST_POINT, ROW)).isTrue();
    }

    @Test
    void countsAPressInsideHisWindowAsConsent() {
        Simulation simulation = new Simulation(waitingForConsent());
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);

        putDown(commander);
        steps(simulation, INTO_WINDOW);
        simulation.step(PRESSING);
        steps(simulation, RETURN);

        assertThat(count(simulation, Commander.class)).isEqualTo(1);
    }

    /** The old timing, at the place he chose: bled out with no press, he is back after throes and delay. */
    @Test
    void bringsHimBackOnTheOldTimingWithAutoRespawn() {
        SimConfig config = config();
        Simulation simulation =
                new Simulation(config.withCommander(config.commander().withAutoRespawn(true)));
        take(simulation.spawnControlPoint(EAST_POINT, ROW), 1);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW + 5f);

        putDown(commander);
        steps(simulation, ticksIn(COMMANDER_BLEED_OUT) + RETURN);

        assertThat(count(simulation, Commander.class)).isEqualTo(1);
        assertThat(standingAround(simulation, EAST_POINT, ROW)).isTrue();
    }

    /** Claws give him no window: his choice opens as he dies, and he still says where. */
    @Test
    void opensAChoiceForACommanderKilledOutright() {
        Simulation simulation = new Simulation(waitingForConsent());
        take(simulation.spawnControlPoint(EAST_POINT, ROW), 1);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW + 5f);

        kill(commander);
        simulation.step();

        assertThat(simulation.returns().choiceOf(0).point())
                .isEqualTo(Handles.of(points(simulation).first()));

        steps(simulation, RETURN * 2);
        assertThat(count(simulation, Commander.class)).isZero();

        simulation.step(PRESSING);
        steps(simulation, 2);
        assertThat(standingAround(simulation, EAST_POINT, ROW)).isTrue();
    }

    /** His choice is his alone: the muster still calls men to the rally point, the point taken last. */
    @Test
    void keepsMusteringAtTheRallyPoint() {
        SimConfig config = waitingForConsent();
        Simulation simulation = new Simulation(config.withReserve(
                config.reserve().withMusterSeconds(1f).withMusterMin(2).withMusterMax(2)));
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 1);
        take(simulation.spawnControlPoint(EAST_POINT, ROW), 2);
        Entity commander = simulation.spawnCommander(WEST_POINT, ROW + 5f);

        // Gone, and choosing the west point, so nobody walks off to pick him up.
        kill(commander);
        steps(simulation, ticksIn(1f) + 2);
        assertThat(simulation.returns().choiceOf(0).x()).isEqualTo(WEST_POINT);

        TileMap map = simulation.map();
        TileRect rally = TileRect.around(map, EAST_POINT, ROW, TROOPER_REINFORCEMENT_RADIUS);
        ImmutableArray<Entity> troopers =
                simulation.engine().getEntitiesFor(Family.all(Trooper.class).get());
        assertThat(troopers.size()).isPositive();
        for (Entity trooper : troopers) {
            Position at = trooper.getComponent(Position.class);
            assertThat(rally.contains(map.colAt(at.x), map.rowAt(at.y))).isTrue();
        }
    }

    /** Waiting unconfirmed on an empty reserve with nobody to recall is still waiting: the level is lost. */
    @Test
    void stillLosesTheLevelWithHimWaitingUnconfirmed() {
        SimConfig config = waitingForConsent();
        Simulation simulation =
                new Simulation(config.withReserve(config.reserve().withStart(0)));
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);

        kill(commander);
        steps(simulation, RETURN);

        assertThat(simulation.returns().choiceOf(0)).isNotNull();
        assertThat(simulation.level().failed).isTrue();
    }

    @Test
    void carriesTheChoiceInASnapshot() {
        SimConfig config = config();
        Simulation simulation = new Simulation(config);
        take(simulation.spawnControlPoint(WEST_POINT, ROW), 1);
        Entity commander = simulation.spawnCommander(EAST_POINT, ROW);
        putDown(commander);
        steps(simulation, INTO_WINDOW);
        press(simulation, LEFT);

        Simulation blank = new Simulation(config);
        WorldCodec.restore(blank, WorldCodec.snapshot(simulation));

        assertThat(blank.returns().choiceOf(0)).isEqualTo(simulation.returns().choiceOf(0));
        assertThat(WorldCodec.hash(blank)).isEqualTo(WorldCodec.hash(simulation));
    }

    /** The shipped game waits for his press. */
    @Test
    void shipsWithNoAutomaticReturn() {
        assertThat(SimConfig.defaults().commander().autoRespawn()).isFalse();
    }

    private static SimConfig waitingForConsent() {
        SimConfig config = config();
        return config.withCommander(config.commander().withAutoRespawn(false));
    }

    /** One press of a move, then let go. */
    private static void press(Simulation simulation, CommanderInput move) {
        simulation.step(move);
        simulation.step();
    }

    private static boolean standingAround(Simulation simulation, float x, float y) {
        TileMap map = simulation.map();
        TileRect around = TileRect.around(map, x, y, TROOPER_REINFORCEMENT_RADIUS);
        Entity commander = simulation
                .engine()
                .getEntitiesFor(Family.all(Commander.class).get())
                .first();
        Position at = commander.getComponent(Position.class);
        return around.contains(map.colAt(at.x), map.rowAt(at.y));
    }

    private static ImmutableArray<Entity> points(Simulation simulation) {
        return simulation.engine().getEntitiesFor(Family.all(ControlPoint.class).get());
    }

    /** Marks a point taken, and in what order, as {@code ControlPointSystem} does on the tick it falls. */
    private static void take(Entity point, int order) {
        ControlPoint taken = point.getComponent(ControlPoint.class);
        taken.captured = true;
        taken.takenOrder = order;
    }

    private static void putDown(Entity entity) {
        entity.getComponent(Damage.class).land(0, Harm.DOWN);
    }

    private static void kill(Entity entity) {
        entity.getComponent(Damage.class).land(0, Harm.KILL);
        entity.getComponent(Invulnerable.class).remainingTicks = 0;
    }
}
