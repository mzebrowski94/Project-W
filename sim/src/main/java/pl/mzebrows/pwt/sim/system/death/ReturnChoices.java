package pl.mzebrows.pwt.sim.system.death;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.utils.Array;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.sim.Life;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.component.Commander;
import pl.mzebrows.pwt.sim.component.ControlPoint;
import pl.mzebrows.pwt.sim.component.Dead;
import pl.mzebrows.pwt.sim.component.Position;
import pl.mzebrows.pwt.sim.component.Returns;
import pl.mzebrows.pwt.sim.component.Vitality;
import pl.mzebrows.pwt.sim.system.query.ReturnPoints;

/**
 * A commander's choice of where he comes back - his <strong>return point</strong> (G0131) - opened, stepped, confirmed
 * and dropped. The one writer of {@link Returns#choices}.
 *
 * <p>Nothing for the first part of his bleed-out. His choice opens when his redeploy window does (G0109) - or as he
 * dies, for a man killed outright or finished before it - on the candidate nearest where he lies. A choice of the spawn
 * area that a point taken meanwhile has struck off moves to the point nearest it, unless he had confirmed it. A press of his move's
 * horizontal steps it west or east ({@link ReturnPoints#next}); his redeploy press confirms it, and a confirmed place is
 * locked. On his feet - stabilised by a friend, or back - the choice is dropped.
 *
 * <p>{@link RespawnSystem}'s, run at the end of its tick - after it has read the confirmed choice to bring him back -
 * so a press that confirms while he waits brings him back the tick after; the tick he comes back {@code RespawnSystem}
 * drops his choice itself, and a friend who stabilises him has it dropped here. After {@code CasualtySystem}, which ends his bleed-out on the same press that confirms. Every commander
 * it reads is still on the field, the dead among them, until the reaper runs. Not a system: it is where he comes back,
 * which is the respawn's concern, kept apart only because it is a concern of its own size.
 */
final class ReturnChoices {

    private static final ComponentMapper<Commander> COMMANDER = ComponentMapper.getFor(Commander.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);
    private static final ComponentMapper<Vitality> VITALITY = ComponentMapper.getFor(Vitality.class);
    private static final ComponentMapper<Dead> DEAD = ComponentMapper.getFor(Dead.class);
    private static final ComponentMapper<Returns> RETURNS = ComponentMapper.getFor(Returns.class);

    private final SimConfig config;
    private final TileMap map;

    private ImmutableArray<Entity> commanders = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> points = new ImmutableArray<>(new Array<>());
    private ImmutableArray<Entity> levels = new ImmutableArray<>(new Array<>());

    ReturnChoices(SimConfig config, TileMap map) {
        this.config = config;
        this.map = map;
    }

    void addedToEngine(Engine engine) {
        commanders = engine.getEntitiesFor(
                Family.all(Commander.class, Position.class).get());
        points = engine.getEntitiesFor(
                Family.all(ControlPoint.class, Position.class).get());
        levels = engine.getEntitiesFor(Family.all(Returns.class).get());
    }

    void update() {
        if (levels.size() == 0) {
            return;
        }
        Returns returns = RETURNS.get(levels.first());
        for (int i = 0; i < commanders.size(); i++) {
            follow(returns, commanders.get(i));
        }
        int candidates = ReturnPoints.count(points);
        for (int i = 0; i < returns.choices.size; i++) {
            Returns.Choice choice = returns.choices.get(i);
            returns.choose(keys(returns, choice, candidates));
        }
    }

    /** Opens or drops this commander's choice by where he is: on his feet, in his window, or dying. */
    private void follow(Returns returns, Entity commander) {
        int slot = COMMANDER.get(commander).slot;
        boolean gone = DEAD.has(commander) || Life.dying(commander);
        if (!gone && !Life.casualty(commander)) {
            returns.drop(slot);
            return;
        }
        boolean open =
                gone || (VITALITY.has(commander) && VITALITY.get(commander).redeployOpen());
        if (!open || returns.choiceOf(slot) != null) {
            return;
        }
        Position at = POSITION.get(commander);
        long nearest = ReturnPoints.nearest(points, at.x, at.y);
        returns.choose(choice(slot, nearest, ReturnPoints.count(points), false));
    }

    /** What his keys did to his choice this tick: a step while it is not locked, then a confirm. */
    private Returns.Choice keys(Returns returns, Returns.Choice choice, int candidates) {
        if (choice.confirmed()) {
            return choice.candidates() == candidates ? choice : withCandidates(choice, candidates);
        }
        long point = choice.point();
        if (!ReturnPoints.offered(points, point)) {
            // The spawn area, once a point is taken, is no longer somewhere to come back: the point nearest it is.
            point = ReturnPoints.nearest(points, choice.x(), choice.y());
        }
        int step = returns.stepOf(choice.slot());
        if (step != 0) {
            point = ReturnPoints.next(points, config, map, point, step);
        }
        boolean confirmed = returns.confirms(choice.slot());
        if (point == choice.point() && !confirmed && candidates == choice.candidates()) {
            return choice;
        }
        return point == choice.point()
                ? new Returns.Choice(choice.slot(), point, choice.x(), choice.y(), candidates, confirmed)
                : choice(choice.slot(), point, candidates, confirmed);
    }

    private static Returns.Choice withCandidates(Returns.Choice choice, int candidates) {
        return new Returns.Choice(
                choice.slot(), choice.point(), choice.x(), choice.y(), candidates, choice.confirmed());
    }

    /** A choice of this candidate, with where it stands. Allocates, once per change of mind. */
    private Returns.Choice choice(int slot, long point, int candidates, boolean confirmed) {
        return new Returns.Choice(
                slot,
                point,
                ReturnPoints.x(points, config, map, point),
                ReturnPoints.y(points, config, map, point),
                candidates,
                confirmed);
    }
}
