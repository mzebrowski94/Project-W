package pl.mzebrows.pwt.sim.system.death;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.utils.Array;
import org.jspecify.annotations.Nullable;
import pl.mzebrows.pwt.map.Scatter;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.map.TileRect;
import pl.mzebrows.pwt.sim.Handles;
import pl.mzebrows.pwt.sim.Life;
import pl.mzebrows.pwt.sim.Rng;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.Spawner;
import pl.mzebrows.pwt.sim.component.Commander;
import pl.mzebrows.pwt.sim.component.ControlPoint;
import pl.mzebrows.pwt.sim.component.Dead;
import pl.mzebrows.pwt.sim.component.Level;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Respawning;
import pl.mzebrows.pwt.sim.component.RespawnsOnDeath;
import pl.mzebrows.pwt.sim.component.Returns;
import pl.mzebrows.pwt.sim.component.Shield;
import pl.mzebrows.pwt.sim.component.Trooper;
import pl.mzebrows.pwt.sim.system.query.RallyPoint;
import pl.mzebrows.pwt.sim.system.query.ReturnPoints;

/**
 * A death reaction, the countdown it starts, and what it costs (G0055).
 *
 * <p>Runs inside the window between a unit being marked dead and being reaped, which is where every
 * reaction to a death belongs (G0004). It reads <em>when</em> and <em>whether</em> off the reaction
 * on the dying unit.
 *
 * <p><strong>A man coming back is a man from the reserve.</strong> A ticket is paid for with one the
 * tick after it opens - before the muster, which runs later in the tick, so a player is heard before a
 * trooper - and counts down only once it is paid. With nobody in reserve a trooper on his feet is
 * <strong>recalled</strong> to pay for it (G0121): the one nearest the rally point leaves the field - not a death: no
 * throes, no corpse, no blast, nobody credited - and fades where he stood. One recall per waiting ticket, lowest slot
 * first. With nobody to recall it waits. With every commander out, every ticket waiting on an empty reserve and no
 * trooper on his feet the level is lost, and stays lost.
 *
 * <p><strong>Where</strong> is the return point he chose (G0131, amending G0055) - the spawn area or a point taken,
 * chosen and confirmed through {@link ReturnChoices} - and never beside a friend who is still standing, which was the
 * rule before the reserve (G0055 amends G0023). <strong>Whether</strong> waits on his consent: with
 * {@code autoRespawn} off, a ticket whose throes and delay are over waits, still paid for, until he confirms.
 *
 * <p>The countdown lives on a ticket entity of its own because the unit holding it is about to stop
 * existing. Keeping the dead unit around in a half-alive state instead would mean every family in
 * the game having to exclude it.
 */
public final class RespawnSystem extends EntitySystem {

    private static final ComponentMapper<RespawnsOnDeath> REACTION = ComponentMapper.getFor(RespawnsOnDeath.class);
    private static final ComponentMapper<Respawning> PENDING = ComponentMapper.getFor(Respawning.class);
    private static final ComponentMapper<Shield> SHIELD = ComponentMapper.getFor(Shield.class);
    private static final ComponentMapper<Commander> COMMANDER = ComponentMapper.getFor(Commander.class);
    private static final ComponentMapper<Level> LEVEL = ComponentMapper.getFor(Level.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);
    private static final ComponentMapper<Dead> DEAD = ComponentMapper.getFor(Dead.class);
    private static final ComponentMapper<Returns> RETURNS = ComponentMapper.getFor(Returns.class);

    private final SimConfig config;
    private final TileMap map;
    private final Spawner spawner;
    private final Rng rng;
    private final ReturnChoices choices;

    private ImmutableArray<Entity> dying = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> pending = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> living = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> levels = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> points = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> troopers = new ImmutableArray<>(new Array<>());

    public RespawnSystem(SimConfig config, TileMap map, Spawner spawner, Rng rng) {
        this.config = config;
        this.map = map;
        this.spawner = spawner;
        this.rng = rng;
        this.choices = new ReturnChoices(config, map);
    }

    @Override
    public void addedToEngine(Engine engine) {
        dying = engine.getEntitiesFor(
                Family.all(Dead.class, RespawnsOnDeath.class).get());
        pending = engine.getEntitiesFor(Family.all(Respawning.class).get());
        // On the field in any state short of gone: a man down may still be put back on his feet.
        living = engine.getEntitiesFor(
                Family.all(Commander.class, Position.class).exclude(Dead.class).get());
        levels = engine.getEntitiesFor(Family.all(Level.class).get());
        points = engine.getEntitiesFor(
                Family.all(ControlPoint.class, Position.class).get());
        troopers = engine.getEntitiesFor(
                Family.all(Trooper.class, Position.class).exclude(Dead.class).get());
        choices.addedToEngine(engine);
    }

    @Override
    public void update(float deltaTime) {
        openTickets();
        if (levels.size() == 0) {
            return;
        }
        Level level = LEVEL.get(levels.first());
        payTickets(level);
        closeExpiredTickets(RETURNS.get(levels.first()));
        judge(level);
        // Last, so the place he came back at this tick is read before his choice is dropped (G0131).
        choices.update();
    }

    /** Runs once per death: the unit is marked dead now and reaped at the end of this same tick. */
    private void openTickets() {
        for (int i = 0; i < dying.size(); i++) {
            Entity dead = dying.get(i);
            RespawnsOnDeath reaction = REACTION.get(dead);
            int slot = COMMANDER.has(dead) ? COMMANDER.get(dead).slot : 0;
            spawner.spawnRespawn(reaction.delaySeconds, reaction.shieldSeconds, slot);
        }
    }

    /**
     * A man from the reserve for every ticket still waiting on one, oldest first, while there are any; then a trooper
     * recalled for each still waiting, lowest slot first, while anybody is on his feet (G0121).
     */
    private void payTickets(Level level) {
        if (level.failed) {
            return;
        }
        for (int i = 0; i < pending.size() && level.reserve > 0; i++) {
            Respawning respawning = PENDING.get(pending.get(i));
            if (!respawning.paid) {
                respawning.paid = true;
                level.reserve--;
            }
        }
        if (level.reserve > 0) {
            return;
        }
        for (Respawning waiting = lowestWaiting(); waiting != null; waiting = lowestWaiting()) {
            Entity trooper = nearestOnHisFeet();
            if (trooper == null) {
                return;
            }
            recall(trooper);
            waiting.paid = true;
            waiting.recalled = true;
        }
    }

    /** The unpaid ticket of the lowest slot, or null when none is waiting. */
    private @Nullable Respawning lowestWaiting() {
        Respawning lowest = null;
        for (int i = 0; i < pending.size(); i++) {
            Respawning respawning = PENDING.get(pending.get(i));
            if (!respawning.paid && (lowest == null || respawning.slot < lowest.slot)) {
                lowest = respawning;
            }
        }
        return lowest;
    }

    /**
     * The trooper on his feet nearest the rally point, crow-flies, the lower handle on a tie - never the dice
     * (G0121) - or null when nobody is. Allocates the rally area, once per recall.
     */
    private @Nullable Entity nearestOnHisFeet() {
        TileRect area = RallyPoint.area(points, config, map);
        float x = area.centreX(map);
        float y = area.centreY(map);
        Entity nearest = null;
        float best = Float.MAX_VALUE;
        long bestHandle = Long.MAX_VALUE;
        for (int i = 0; i < troopers.size(); i++) {
            Entity trooper = troopers.get(i);
            if (DEAD.has(trooper) || Life.down(trooper)) {
                continue;
            }
            Position at = POSITION.get(trooper);
            float dx = at.x - x;
            float dy = at.y - y;
            float distance = dx * dx + dy * dy;
            long handle = Handles.of(trooper);
            if (distance < best || (distance == best && handle < bestHandle)) {
                nearest = trooper;
                best = distance;
                bestHandle = handle;
            }
        }
        return nearest;
    }

    /** Takes him off the field without a death (G0121), his fade left where he stood. */
    private void recall(Entity trooper) {
        spawner.recall(trooper);
    }

    /** Whether any trooper is on his feet: one somebody waiting can still be paid for with (G0121). */
    private boolean anyoneToRecall() {
        for (int i = 0; i < troopers.size(); i++) {
            Entity trooper = troopers.get(i);
            if (!DEAD.has(trooper) && !Life.down(trooper)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Counts every paid ticket down, and brings back each one that has run out - once he has said so, unless
     * {@code autoRespawn} (G0131). One that has run out and waits for him holds at nothing left.
     */
    private void closeExpiredTickets(Returns returns) {
        for (int i = pending.size() - 1; i >= 0; i--) {
            Entity ticket = pending.get(i);
            Respawning respawning = PENDING.get(ticket);
            if (!respawning.paid) {
                continue;
            }
            if (respawning.remainingTicks > 0) {
                respawning.remainingTicks--;
            }
            if (respawning.remainingTicks > 0) {
                continue;
            }
            if (!config.commander().autoRespawn() && !returns.confirmed(respawning.slot)) {
                continue;
            }
            Entity commander = bringBack(respawning.slot, returns);
            // Dropped now: the man just spawned joins the engine after this update, so the choice would outlive him a
            // tick.
            returns.drop(respawning.slot);
            // Behind a shield that breaks at the first hit or runs out, whichever is first (G0053).
            SHIELD.get(commander).raiseFor(respawning.shieldTicks);
            spawner.markDead(ticket);
        }
    }

    /**
     * Puts him down at his return point (G0131) - the rally point if he has none, which only a world built round a
     * commander already gone can leave him - jittered inside its tiles (G0009); at its middle if nowhere in it will take
     * him. Allocates, once per return.
     */
    private Entity bringBack(int slot, Returns returns) {
        Returns.Choice choice = returns.choiceOf(slot);
        TileRect area = choice == null
                ? RallyPoint.area(points, config, map)
                : ReturnPoints.area(points, config, map, choice.point());
        float radius = config.commander().radius();
        Scatter scatter = new Scatter(map, rng, radius, radius);
        Entity[] placed = new Entity[1];
        scatter.scatter(area, 1, radius, (x, y) -> placed[0] = spawner.spawnCommander(x, y, slot));
        Entity commander = placed[0];
        return commander != null ? commander : spawner.spawnCommander(area.centreX(map), area.centreY(map), slot);
    }

    /**
     * Every commander out, somebody waiting to come back, and nobody left to come back as - none in reserve, no trooper
     * on his feet to recall (G0121): the level is lost - unless it was won first (G0066). A ticket already paid for is
     * a man on his way, so it holds the verdict off.
     */
    private void judge(Level level) {
        if (level.decided() || living.size() > 0 || pending.size() == 0 || level.reserve > 0 || anyoneToRecall()) {
            return;
        }
        for (int i = 0; i < pending.size(); i++) {
            if (PENDING.get(pending.get(i)).paid) {
                return;
            }
        }
        level.decide(false);
    }
}
