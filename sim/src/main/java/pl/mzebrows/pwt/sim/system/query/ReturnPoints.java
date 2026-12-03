package pl.mzebrows.pwt.sim.system.query;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import org.jspecify.annotations.Nullable;
import pl.mzebrows.pwt.map.TileMap;
import pl.mzebrows.pwt.map.TileRect;
import pl.mzebrows.pwt.sim.Handles;
import pl.mzebrows.pwt.sim.SimConfig;
import pl.mzebrows.pwt.sim.component.ControlPoint;
import pl.mzebrows.pwt.sim.component.Position;

/**
 * Where a commander may come back - the candidates for his <strong>return point</strong> (G0131): every control point
 * taken, one that holds afterwards included; the spawn area only while none is, and then it is the one candidate. A
 * mainframe or a relic is a site, not a control point, and is never one. A candidate is named by its point's handle,
 * {@link Handles#NOBODY} for the spawn area.
 *
 * <p>Ordered west to east by where each stands, a tie to the one taken first. Pure functions of the points and the
 * config, over a handful of points, nothing allocated but the {@link TileRect} an area is.
 */
public final class ReturnPoints {

    private static final ComponentMapper<ControlPoint> POINT = ComponentMapper.getFor(ControlPoint.class);
    private static final ComponentMapper<Position> POSITION = ComponentMapper.getFor(Position.class);

    private ReturnPoints() {}

    /** How many candidates there are: every point taken, or the spawn area alone while none is. */
    public static int count(ImmutableArray<Entity> points) {
        int count = 0;
        for (int i = 0; i < points.size(); i++) {
            if (POINT.get(points.get(i)).captured) {
                count++;
            }
        }
        return Math.max(1, count);
    }

    /** Whether this names a candidate now: a point taken, or the spawn area while no point is. */
    public static boolean offered(ImmutableArray<Entity> points, long candidate) {
        return candidate == Handles.NOBODY ? !anyTaken(points) : find(points, candidate) != null;
    }

    /** The candidate nearest this place, crow-flies; a tie to the one taken first. The spawn area while none is taken. */
    public static long nearest(ImmutableArray<Entity> points, float x, float y) {
        long best = Handles.NOBODY;
        float bestDistance = Float.MAX_VALUE;
        int bestOrder = Integer.MAX_VALUE;
        for (int i = 0; i < points.size(); i++) {
            Entity entity = points.get(i);
            ControlPoint point = POINT.get(entity);
            if (!point.captured) {
                continue;
            }
            Position at = POSITION.get(entity);
            float distance = squared(at.x - x, at.y - y);
            if (distance < bestDistance || (distance == bestDistance && point.takenOrder < bestOrder)) {
                best = Handles.of(entity);
                bestDistance = distance;
                bestOrder = point.takenOrder;
            }
        }
        return best;
    }

    /**
     * The candidate after this one going east ({@code direction} 1) or west (-1), wrapping round. From the spawn area -
     * or from anything that is not a taken point - it starts at the spawn area's place; with no point taken it stays on
     * the spawn area, the one candidate.
     */
    public static long next(ImmutableArray<Entity> points, SimConfig config, TileMap map, long current, int direction) {
        Entity at = find(points, current);
        float fromX = at == null ? config.spawn().on(map).centreX(map) : POSITION.get(at).x;
        int fromOrder = at == null ? 0 : POINT.get(at).takenOrder;

        // The nearest past it the way he pressed, and the furthest back the other way, to wrap to.
        long ahead = Handles.NOBODY;
        float aheadX = 0f;
        int aheadOrder = 0;
        long wrap = Handles.NOBODY;
        float wrapX = 0f;
        int wrapOrder = 0;
        for (int i = 0; i < points.size(); i++) {
            Entity entity = points.get(i);
            ControlPoint point = POINT.get(entity);
            if (!point.captured) {
                continue;
            }
            float x = POSITION.get(entity).x;
            if (before(fromX, fromOrder, x, point.takenOrder, direction)
                    && (ahead == Handles.NOBODY || before(x, point.takenOrder, aheadX, aheadOrder, direction))) {
                ahead = Handles.of(entity);
                aheadX = x;
                aheadOrder = point.takenOrder;
            }
            if (wrap == Handles.NOBODY || before(x, point.takenOrder, wrapX, wrapOrder, direction)) {
                wrap = Handles.of(entity);
                wrapX = x;
                wrapOrder = point.takenOrder;
            }
        }
        return ahead != Handles.NOBODY ? ahead : wrap;
    }

    /** Whether {@code (x, order)} comes before {@code (otherX, otherOrder)} going this way. */
    private static boolean before(float x, int order, float otherX, int otherOrder, int direction) {
        if (x != otherX) {
            return direction > 0 ? x < otherX : x > otherX;
        }
        return direction > 0 ? order < otherOrder : order > otherOrder;
    }

    private static boolean anyTaken(ImmutableArray<Entity> points) {
        for (int i = 0; i < points.size(); i++) {
            if (POINT.get(points.get(i)).captured) {
                return true;
            }
        }
        return false;
    }

    /** The tiles a commander who chose this candidate is put down in. Allocates the rectangle. */
    public static TileRect area(ImmutableArray<Entity> points, SimConfig config, TileMap map, long candidate) {
        Entity point = find(points, candidate);
        return RallyPoint.ground(point == null ? null : POSITION.get(point), config, map);
    }

    /** Where this candidate stands, east-west: a point's middle, or the spawn area's. */
    public static float x(ImmutableArray<Entity> points, SimConfig config, TileMap map, long candidate) {
        Entity point = find(points, candidate);
        return point == null ? config.spawn().on(map).centreX(map) : POSITION.get(point).x;
    }

    /** Where this candidate stands, north-south. */
    public static float y(ImmutableArray<Entity> points, SimConfig config, TileMap map, long candidate) {
        Entity point = find(points, candidate);
        return point == null ? config.spawn().on(map).centreY(map) : POSITION.get(point).y;
    }

    /** The taken point with this handle, or null: the spawn area, or a handle that names no taken point. */
    private static @Nullable Entity find(ImmutableArray<Entity> points, long candidate) {
        if (candidate == Handles.NOBODY) {
            return null;
        }
        for (int i = 0; i < points.size(); i++) {
            Entity entity = points.get(i);
            if (Handles.of(entity) == candidate && POINT.get(entity).captured) {
                return entity;
            }
        }
        return null;
    }

    private static float squared(float dx, float dy) {
        return dx * dx + dy * dy;
    }
}
