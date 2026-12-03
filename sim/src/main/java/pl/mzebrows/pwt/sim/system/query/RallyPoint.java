package pl.mzebrows.pwt.sim.system.query;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import org.jspecify.annotations.Nullable;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.map.TileRect;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.component.ControlPoint;
import pl.mzebrows.pwt.sim.component.Position;

/**
 * Where a man comes onto the field after the first tick (G0055): the <strong>rally point</strong>.
 *
 * <p>The spawn area the level started the side in, until a point is taken; round the point taken last
 * after that - ground the side holds, and the ground nearest the fight it has moved on to. One answer
 * for the reserve's troopers: a muster's and a crate's men.
 * A pure function of the points and the config, asked on the tick a man arrives rather than kept.
 *
 * <p><strong>A point that holds afterwards never counts</strong> (G0061): taking it starts the last fight
 * on it, and a man put down in the middle of that has not come onto the field, he has been dropped into
 * the waves. The point before it stays the rally point.
 *
 * <p><strong>A returning commander does not come here</strong> (G0131): he comes back at the return point he chose,
 * {@link ReturnPoints}. A muster's and a crate's men still do, and a recall takes the trooper nearest it.
 */
public final class RallyPoint {

    private static final ComponentMapper<ControlPoint> POINT = ComponentMapper.getFor(ControlPoint.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);

    private RallyPoint() {}

    /**
     * The tiles a man is put down in this tick.
     *
     * @param points every control point on the level, each with a {@link Position}
     */
    public static TileRect area(ImmutableArray<Entity> points, SimConfig config, TileMap map) {
        return ground(lastTaken(points), config, map);
    }

    /**
     * The tiles a man comes onto the field in round a taken point - or the spawn area, for none. One answer for the rally
     * point and for a commander's return point (G0131), so the two cannot disagree on what "at a point" is.
     */
    static TileRect ground(@Nullable Position point, SimConfig config, TileMap map) {
        if (point == null) {
            return config.spawn().on(map);
        }
        return TileRect.around(map, point.x, point.y, config.trooper().reinforcementRadius());
    }

    /** Where the point taken last stands, leaving out ground held afterwards, or null while none has been. */
    private static @Nullable Position lastTaken(ImmutableArray<Entity> points) {
        Position found = null;
        int order = -1;
        for (int i = 0; i < points.size(); i++) {
            Entity entity = points.get(i);
            ControlPoint point = POINT.get(entity);
            if (point.captured && !point.holdsAfterwards && point.takenOrder > order) {
                order = point.takenOrder;
                found = POSITION.get(entity);
            }
        }
        return found;
    }
}
