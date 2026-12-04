package pl.mzebrows.pwt.sim.system.commander;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.systems.IteratingSystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.utils.Array;
import pl.mzebrows.pwt.map.Terrain;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.sim.Handles;
import pl.mzebrows.pwt.sim.NotState;
import pl.mzebrows.pwt.sim.Players;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.Spawner;
import pl.mzebrows.pwt.sim.component.Body;
import pl.mzebrows.pwt.sim.component.Commander;
import pl.mzebrows.pwt.sim.component.Dash;
import pl.mzebrows.pwt.sim.component.Drag;
import pl.mzebrows.pwt.sim.component.Facing;
import pl.mzebrows.pwt.sim.component.Faction;
import pl.mzebrows.pwt.sim.component.Handle;
import pl.mzebrows.pwt.sim.component.Intent;
import pl.mzebrows.pwt.sim.component.Limpet;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Presence;
import pl.mzebrows.pwt.sim.component.Puff;
import pl.mzebrows.pwt.sim.component.Speed;
import pl.mzebrows.pwt.sim.component.Spool;
import pl.mzebrows.pwt.sim.component.Velocity;
import pl.mzebrows.pwt.sim.component.Weapon;
import pl.mzebrows.pwt.sim.def.Defs;
import pl.mzebrows.pwt.sim.def.GroundDef;
import pl.mzebrows.pwt.sim.def.LanceDef;
import pl.mzebrows.pwt.sim.def.Ticks;
import pl.mzebrows.pwt.sim.def.WeaponDef;
import pl.mzebrows.pwt.sim.def.WeaponKind;
import pl.mzebrows.pwt.sim.system.combat.Guns;
import pl.mzebrows.pwt.sim.system.query.Drivers;
import pl.mzebrows.pwt.sim.system.query.Limpets;
import pl.mzebrows.pwt.sim.system.query.Pace;

/**
 * Turns a commander's intent into movement and gunfire.
 *
 * <p>Movement and aim are read separately and never derived from each other (G0002): the velocity
 * this writes says nothing about where the commander is pointing, and the direction a projectile
 * leaves in says nothing about where the commander is walking.
 *
 * <p>A held commander runs none of this, and his velocity is {@code StunSystem}'s.
 *
 * <p><strong>The leash lives here because this system owns a commander's velocity</strong> (pillar
 * 4): the outward part of a step past {@code leashRadius} from the middle of the commanders is refused
 * exactly. <strong>It never pushes</strong> (pillar 2) - one past the line walks home himself.
 *
 * <p><strong>It holds together the commanders at one machine, and nobody else</strong> (G0056). Players
 * sharing a screen share a camera that has to frame them all; a player at a machine of his own has a
 * camera of his own, and a rope tied to somebody else's screen would only be an invisible wall.
 *
 * <p><strong>The dash is launched here</strong> (G0107), because this system owns his velocity and a dash is a
 * velocity: while one runs it is his velocity outright - the stick, the haul's reshaping and his wounds do not touch
 * it - and the solver still has the last word on where it ends. Its recharge is counted here too, where whether
 * anything is spent is decided; the burst's own clock is {@code CooldownSystem}'s. It is a pure function of his
 * inputs and the ground: no dice (G0012). The puffs it leaves are reaped here when they run out, as a pop is by the
 * system that spawns it. A Rocketman's surge goes off here too, on the tick a dash launches and only then ({@link
 * Surges}, G0108): a press refused or with no dash left sets nothing off.
 *
 * <p><strong>A gun that spools is spooled here</strong> (G0133), because this system owns his trigger: held, it slows
 * him to a standstill and fires nothing; let go short of full it fires the ordinary shot, let go full a lance, which
 * this system goes on firing - one shot each of its gun's cooldowns, along the aim it was let go at, none flying past
 * its end - while he stands still. A dash, being held, his hands full or a crate opened cut the spool short for
 * nothing; the trigger must be let go before it spools again.
 */
public final class CommanderControlSystem extends IteratingSystem {

    private static final ComponentMapper<Intent> INTENT = ComponentMapper.getFor(Intent.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);
    private static final ComponentMapper<Velocity> VELOCITY = ComponentMapper.getFor(Velocity.class);
    private static final ComponentMapper<Speed> SPEED = ComponentMapper.getFor(Speed.class);
    private static final ComponentMapper<Drag> DRAG = ComponentMapper.getFor(Drag.class);
    private static final ComponentMapper<Commander> COMMANDER = ComponentMapper.getFor(Commander.class);
    private static final ComponentMapper<Presence> PRESENCE = ComponentMapper.getFor(Presence.class);
    private static final ComponentMapper<Weapon> WEAPON = ComponentMapper.getFor(Weapon.class);
    private static final ComponentMapper<Dash> DASH = ComponentMapper.getFor(Dash.class);
    private static final ComponentMapper<Facing> FACING = ComponentMapper.getFor(Facing.class);
    private static final ComponentMapper<Puff> PUFF = ComponentMapper.getFor(Puff.class);
    private static final ComponentMapper<Spool> SPOOL = ComponentMapper.getFor(Spool.class);

    /** Below this a direction is treated as no direction, rather than normalised into a huge one. */
    private static final float EPSILON = 1e-4f;

    private final Guns guns;

    private final Spawner spawner;

    private final Dashes dashes;

    private final Surges surges;

    private final float leashRadius;

    /** How long a dash lasts, in whole ticks, and how fast it goes: its distance over exactly those ticks. */
    private final int dashTicks;

    private final float dashSpeed;

    /** How much of that speed a tick of it keeps on ground that slows him. */
    private final float dashSlowFactor;

    /** Every gun, for what a lance's shots are (G0133); and how long a tick is, to turn its time left into a flight. */
    private final Defs<WeaponKind, WeaponDef> weapons;

    private final float tickSeconds;

    /** The ground he is standing on, and what each kind of it costs him. */
    private final TileMap map;

    private final Defs<Terrain, GroundDef> ground;

    /**
     * The middle of the commanders at each machine, worked out once a tick before any of them is driven:
     * one group per machine, at most one per player, so sized from the capacity (pillar 7).
     */
    @NotState("scratch: recomputed at the start of every update")
    private final int[] groupMachine;

    @NotState("scratch: recomputed at the start of every update")
    private final float[] groupX;

    @NotState("scratch: recomputed at the start of every update")
    private final float[] groupY;

    @NotState("scratch: recomputed at the start of every update")
    private final int[] groupSize;

    @NotState("scratch: recomputed at the start of every update")
    private int groups;

    /** The way the commander being driven aims this tick, as {@link #aim} last wrote it. */
    @NotState("scratch: written by aim and read straight after")
    private float aimX;

    @NotState("scratch: written by aim and read straight after")
    private float aimY;

    private ImmutableArray<Entity> levels = new ImmutableArray<>(new Array<>());

    private ImmutableArray<Entity> limpets = new ImmutableArray<>(new Array<>());

    private ImmutableArray<Entity> puffs = new ImmutableArray<>(new Array<>());

    private ImmutableArray<Entity> handled = new ImmutableArray<>(new Array<>());

    /** @param capacity how many slots the game holds - the most machines its commanders can sit at */
    public CommanderControlSystem(
            SimConfig config, TileMap map, Guns guns, Spawner spawner, Dashes dashes, Surges surges, int capacity) {
        this.guns = guns;
        this.spawner = spawner;
        this.dashes = dashes;
        this.surges = surges;
        super(Family.all(
                        Commander.class,
                        Intent.class,
                        Position.class,
                        Velocity.class,
                        Speed.class,
                        Body.class,
                        Weapon.class,
                        Faction.class,
                        Dash.class)
                .get());
        this.map = map;
        this.ground = config.ground();
        this.weapons = config.weapons();
        this.tickSeconds = config.tickSeconds();
        this.leashRadius = config.commander().leashRadius();
        SimConfig.DashConfig dash = config.commander().dash();
        this.dashTicks = Ticks.of(dash.durationSeconds(), config.tickSeconds());
        this.dashSpeed = dash.distance() / (dashTicks * config.tickSeconds());
        this.dashSlowFactor = dash.slowFactor();
        this.groupMachine = new int[capacity];
        this.groupX = new float[capacity];
        this.groupY = new float[capacity];
        this.groupSize = new int[capacity];
    }

    @Override
    public void addedToEngine(Engine engine) {
        super.addedToEngine(engine);
        levels = engine.getEntitiesFor(Family.all(Presence.class).get());
        limpets = engine.getEntitiesFor(Family.all(Limpet.class).get());
        puffs = engine.getEntitiesFor(Family.all(Puff.class).get());
        handled = engine.getEntitiesFor(Family.all(Handle.class).get());
        surges.bind(engine);
    }

    /**
     * Where the commanders are, before any of them has been driven.
     *
     * <p>Once a tick, so every commander at one machine is leashed to the same place.
     */
    @Override
    public void update(float deltaTime) {
        findCentres();
        reapPuffs();
        surges.tick();
        super.update(deltaTime);
    }

    @Override
    protected void processEntity(Entity entity, float deltaTime) {
        Dash dash = DASH.get(entity);
        // Whatever holds him, what he spent still comes back, and the tail of his last burst still runs out.
        recharge(entity, dash);
        if (dash.running()) {
            dash.sinceTicks = 0;
        } else if (dash.sinceTicks < Dash.LONG_AGO) {
            dash.sinceTicks++;
        }
        Spool spool = SPOOL.get(entity);
        follow(spool);
        Intent intent = INTENT.get(entity);
        // A started burst finishes whatever holds him - its own kick included - along where he aims now.
        steer(entity, intent);
        guns.follow(entity);
        if (Drivers.held(entity)) {
            // A press now is refused: it spends nothing and shows nothing. A spool is cut short, a lance ended (G0133).
            cutShort(spool);
            return;
        }
        rememberMove(dash, intent);
        // He stands still while a lance fires: a press then is refused as it is while he is held (G0133).
        if (intent.dashPressed && !dash.running() && !spool.lancing() && launch(entity, intent, dash)) {
            cutShort(spool);
        }
        drive(entity, intent, dash);
        leash(entity, deltaTime);
        if (Drivers.handsFull(entity)) {
            cutShort(spool);
            return;
        }
        fire(entity, intent, spool);
    }

    private void findCentres() {
        groups = 0;
        ImmutableArray<Entity> commanders = getEntities();
        for (int i = 0; i < commanders.size(); i++) {
            Entity commander = commanders.get(i);
            int group = groupOf(machineOf(commander));
            if (group < 0) {
                if (groups == groupMachine.length) {
                    throw new IllegalStateException(
                            "commanders at more machines than the game has slots: " + groupMachine.length);
                }
                group = groups++;
                groupMachine[group] = machineOf(commander);
                groupX[group] = 0f;
                groupY[group] = 0f;
                groupSize[group] = 0;
            }
            Position at = POSITION.get(commander);
            groupX[group] += at.x;
            groupY[group] += at.y;
            groupSize[group]++;
        }
        for (int group = 0; group < groups; group++) {
            groupX[group] /= groupSize[group];
            groupY[group] /= groupSize[group];
        }
    }

    /** The machine this commander's player sits at (G0056); 0 for all of them offline. */
    private int machineOf(Entity commander) {
        return levels.size() == 0 ? 0 : PRESENCE.get(levels.first()).machineOf(COMMANDER.get(commander).slot);
    }

    /** Which of this tick's groups gathers this machine's commanders, or -1. */
    private int groupOf(int machine) {
        for (int group = 0; group < groups; group++) {
            if (groupMachine[group] == machine) {
                return group;
            }
        }
        return -1;
    }

    /**
     * Takes off whatever part of this step would carry him past the end of the rope.
     *
     * <p>What survives lands him exactly on the line; the position is never clamped.
     */
    private void leash(Entity entity, float deltaTime) {
        if (leashRadius <= 0f || deltaTime <= 0f) {
            return;
        }
        int group = groupOf(machineOf(entity));
        if (group < 0 || groupSize[group] < 2) {
            return;
        }
        Position at = POSITION.get(entity);
        float outX = at.x - groupX[group];
        float outY = at.y - groupY[group];
        float distance = (float) Math.sqrt(outX * outX + outY * outY);
        if (distance <= EPSILON) {
            return;
        }
        outX /= distance;
        outY /= distance;
        Velocity velocity = VELOCITY.get(entity);
        float outward = velocity.x * outX + velocity.y * outY;
        if (outward <= 0f) {
            return;
        }
        float rope = leashRadius - distance;
        float allowance = rope > 0f ? rope / deltaTime : 0f;
        if (outward <= allowance) {
            return;
        }
        float excess = outward - allowance;
        velocity.set(velocity.x - excess * outX, velocity.y - excess * outY);
    }

    /** Puffs that have run out are taken away, once a tick. */
    private void reapPuffs() {
        for (int i = 0; i < puffs.size(); i++) {
            Entity puff = puffs.get(i);
            if (PUFF.get(puff).isOver() && !puff.isScheduledForRemoval()) {
                spawner.markDead(puff);
            }
        }
    }

    /**
     * One tick off the clock of a dash he spent, and the dash back when it runs out - one at a time, the clock wound
     * again for the next while any is still spent (G0107).
     */
    private void recharge(Entity entity, Dash dash) {
        if (dash.spent <= 0) {
            dash.rechargeTicks = 0;
            return;
        }
        dash.rechargeTicks--;
        if (dash.rechargeTicks > 0) {
            return;
        }
        dash.spent--;
        dash.rechargeTicks = dash.spent > 0 ? dashes.rechargeTicks(entity) : 0;
    }

    /** Which way he last moved, for a dash pressed with the stick at rest. */
    private static void rememberMove(Dash dash, Intent intent) {
        float length = (float) Math.sqrt(intent.moveX * intent.moveX + intent.moveY * intent.moveY);
        if (length <= EPSILON) {
            return;
        }
        dash.lastMoveX = intent.moveX / length;
        dash.lastMoveY = intent.moveY / length;
    }

    /**
     * A press: a puff where he stands, and a dash from there if he has one left - along the way he is moving, or
     * the way he last moved, or his aim if he never has, fixed for the whole burst (G0107). With none left the puff
     * is all there is.
     *
     * @return whether a dash launched
     */
    private boolean launch(Entity entity, Intent intent, Dash dash) {
        Position at = POSITION.get(entity);
        spawner.spawnPuff(at.x, at.y);
        if (dashes.left(entity, dash) <= 0) {
            return false;
        }
        float length = (float) Math.sqrt(intent.moveX * intent.moveX + intent.moveY * intent.moveY);
        if (length > EPSILON) {
            dash.directionX = intent.moveX / length;
            dash.directionY = intent.moveY / length;
        } else if (dash.lastMoveX != 0f || dash.lastMoveY != 0f) {
            dash.directionX = dash.lastMoveX;
            dash.directionY = dash.lastMoveY;
        } else {
            Facing facing = FACING.get(entity);
            boolean faces = facing != null && (facing.x != 0f || facing.y != 0f);
            dash.directionX = faces ? facing.x : 1f;
            dash.directionY = faces ? facing.y : 0f;
        }
        if (dash.spent == 0) {
            dash.rechargeTicks = dashes.rechargeTicks(entity);
        }
        dash.spent++;
        dash.remainingTicks = dashTicks;
        dash.sinceTicks = 0;
        // Where it begins, on the tick it launches: an escape, not an engage (G0108).
        surges.goOff(entity, at.x, at.y);
        return true;
    }

    /**
     * A move intent longer than one unit is normalised, so holding two keys is not faster than
     * holding one; a shorter one is kept as-is, so a half-pushed stick moves at half speed.
     *
     * <p>The speed is {@link Pace}d first: his velocity is not committed by {@code DriveSystem}.
     *
     * <p>While a dash runs it is his velocity, at its own speed - a fraction of it on ground that slows him - and
     * along its own direction: not the stick's, not the haul's, and no wound slows it (G0107).
     */
    private void drive(Entity entity, Intent intent, Dash dash) {
        Velocity velocity = VELOCITY.get(entity);
        if (dash.running()) {
            float speed = Pace.slowing(entity, map, ground) ? dashSpeed * dashSlowFactor : dashSpeed;
            velocity.set(dash.directionX * speed, dash.directionY * speed);
            return;
        }
        float length = (float) Math.sqrt(intent.moveX * intent.moveX + intent.moveY * intent.moveY);
        if (length <= EPSILON) {
            velocity.set(0f, 0f);
            return;
        }
        float speed = SPEED.get(entity).value * Pace.of(entity, map, ground);
        float scale = length > 1f ? speed / length : speed;
        haul(entity, velocity, intent.moveX * scale, intent.moveY * scale, speed);
    }

    /**
     * Writes the velocity he actually gets, which is the one he asked for unless he is hauling
     * something.
     *
     * <p><strong>Backing away, and only backing away</strong>: the part towards the load is dropped,
     * the sideways part partly kept, and the rest slowed. Here, not in {@code DragSystem}, because this
     * system owns his velocity.
     */
    private static void haul(Entity entity, Velocity velocity, float wantX, float wantY, float speed) {
        if (!Drivers.handsFull(entity)) {
            velocity.set(wantX, wantY);
            return;
        }
        Drag drag = DRAG.get(entity);
        float awayX = -drag.towardLoadX;
        float awayY = -drag.towardLoadY;
        float along = wantX * awayX + wantY * awayY;
        // Split first, clamp second, or a step straight at the load survives as "sideways".
        float sidewaysX = (wantX - along * awayX) * drag.lateralFactor;
        float sidewaysY = (wantY - along * awayY) * drag.lateralFactor;
        if (along < 0f) {
            along = 0f;
        }
        float x = along * awayX + sidewaysX;
        float y = along * awayY + sidewaysY;
        float cap = speed * drag.speedFactor;
        float length = (float) Math.sqrt(x * x + y * y);
        if (length > cap && length > EPSILON) {
            x = x / length * cap;
            y = y / length * cap;
        }
        velocity.set(x, y);
    }

    /** Points what is left of his burst where he aims this tick: each shot leaves along his aim as it is fired. */
    private void steer(Entity entity, Intent intent) {
        Position position = POSITION.get(entity);
        float toAimX = intent.aimX - position.x;
        float toAimY = intent.aimY - position.y;
        float distance = (float) Math.sqrt(toAimX * toAimX + toAimY * toAimY);
        if (distance > EPSILON) {
            guns.steer(entity, toAimX / distance, toAimY / distance);
        }
    }

    /**
     * The cooldown itself is counted down by {@code CooldownSystem}, before this runs.
     *
     * <p><strong>A gun that throws a limpet acts once a press</strong> (G0100): a press with a limpet of his out sets
     * it off - by dying, ready bar or not, for setting one off is no pull - and a press with none out throws one if the
     * gun is ready. Holding the trigger does neither again.
     */
    private void fire(Entity entity, Intent intent, Spool spool) {
        Weapon weapon = WEAPON.get(entity);
        if (spool.lancing()) {
            if (weapon.lance.enabled()) {
                lance(entity, spool, weapon);
                return;
            }
            // He let go of the gun that fired it.
            end(spool);
        }
        if (weapon.lance.enabled()) {
            spool(entity, intent, spool, weapon);
            return;
        }
        spool.ticks = 0;
        spool.spent = false;
        if (weapon.limpet.enabled()) {
            if (!intent.firePressed) {
                return;
            }
            Entity out = Limpets.outOf(limpets, entity);
            if (out != null) {
                spawner.markDead(out);
                return;
            }
        }
        if (!intent.firing || !guns.ready(entity)) {
            return;
        }
        if (aim(entity, intent)) {
            guns.pull(entity, aimX, aimY, Players.credit(entity));
        }
    }

    /**
     * His trigger on a gun that spools (G0133). Held, it spools - from a ready gun only, so an overheated one starts
     * none - and his pace falls from full to nothing over it; let go, it fires: the ordinary shot short of full, a
     * lance once full. After a cut, nothing spools until the trigger has been let go.
     */
    private void spool(Entity entity, Intent intent, Spool spool, Weapon weapon) {
        if (!intent.firing) {
            if (spool.ticks > 0 && guns.ready(entity) && aim(entity, intent)) {
                if (spool.ticks >= weapon.spoolTicks) {
                    startLance(entity, spool, weapon);
                } else {
                    guns.pull(entity, aimX, aimY, Players.credit(entity));
                }
            }
            spool.ticks = 0;
            spool.spent = false;
            return;
        }
        if (spool.spent || (spool.ticks == 0 && !guns.ready(entity))) {
            return;
        }
        if (spool.ticks < Spool.LONG_AGO) {
            // On past full, so how long it has been full is there for its flash.
            spool.ticks++;
        }
        guns.hold(entity, Math.max(0f, 1f - (float) spool.ticks / weapon.spoolTicks));
    }

    /** A full spool let go: the whole bar spent, the aim frozen, and the lance's first shot this tick (G0133). */
    private void startLance(Entity entity, Spool spool, Weapon weapon) {
        guns.spendLance(entity);
        spool.ticks = 0;
        spool.lanceTicks = weapon.lanceTicks;
        spool.lanceShots = 0;
        spool.nextShotTicks = 0;
        spool.aimX = aimX;
        spool.aimY = aimY;
        spool.reach = 0f;
        spool.lead = Handle.NOBODY;
        spool.sinceLanceTicks = 0;
        lance(entity, spool, weapon);
    }

    /**
     * One tick of a lance (G0133): he is held still, and on its gun's cadence one more shot leaves along the frozen
     * aim, flying no further than the lance has time left - so none of it lands after the lance's end.
     */
    private void lance(Entity entity, Spool spool, Weapon weapon) {
        guns.hold(entity, 0f);
        if (spool.nextShotTicks <= 0) {
            WeaponDef gun = weapons.of(weapon.lance.gun());
            float flight = gun.projectileSpeed() * spool.lanceTicks * tickSeconds;
            float range = gun.projectileRange() > 0f ? Math.min(gun.projectileRange(), flight) : flight;
            int shots = weapon.lance.shots(gun, tickSeconds);
            Entity shot = guns.lanceShot(
                    entity, spool.aimX, spool.aimY, Players.credit(entity), spool.lanceShots, shots, range);
            if (spool.lanceShots == 0) {
                Position from = POSITION.get(shot);
                spool.fromX = from.x;
                spool.fromY = from.y;
                spool.lead = Handles.of(shot);
            }
            spool.lanceShots++;
            spool.nextShotTicks = LanceDef.cadenceTicks(gun, tickSeconds);
        }
        spool.nextShotTicks--;
        spool.lanceTicks--;
        if (spool.lanceTicks == 0) {
            end(spool);
        }
    }

    /** A spool cut short fires nothing and costs nothing; a lance firing ends, its heat already spent (G0133). */
    private static void cutShort(Spool spool) {
        if (spool.ticks > 0) {
            spool.drop();
        }
        if (spool.lancing()) {
            end(spool);
        }
    }

    private static void end(Spool spool) {
        spool.lanceTicks = 0;
        spool.nextShotTicks = 0;
        spool.sinceLanceTicks = 0;
    }

    /**
     * How far the lance's first shot has got, while it flies, for the line its fade is drawn along; and the clock since
     * the last lance ended (G0133). A look's, read by nothing in the simulation.
     */
    private void follow(Spool spool) {
        if (!spool.lancing() && spool.sinceLanceTicks < Spool.LONG_AGO) {
            spool.sinceLanceTicks++;
        }
        if (spool.lead == Handle.NOBODY) {
            return;
        }
        Entity lead = Handles.resolve(handled, spool.lead);
        if (lead == null) {
            spool.lead = Handle.NOBODY;
            return;
        }
        Position at = POSITION.get(lead);
        float x = at.x - spool.fromX;
        float y = at.y - spool.fromY;
        spool.reach = (float) Math.sqrt(x * x + y * y);
    }

    /** The unit way from him to where he aims, into {@link #aimX} and {@link #aimY}; false with no way at all. */
    private boolean aim(Entity entity, Intent intent) {
        Position position = POSITION.get(entity);
        float toAimX = intent.aimX - position.x;
        float toAimY = intent.aimY - position.y;
        float distance = (float) Math.sqrt(toAimX * toAimX + toAimY * toAimY);
        if (distance <= EPSILON) {
            return false;
        }
        aimX = toAimX / distance;
        aimY = toAimY / distance;
        return true;
    }
}
