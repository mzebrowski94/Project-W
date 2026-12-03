package pl.mzebrows.pwt.client.draw;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import java.util.function.IntPredicate;
import pl.mzebrows.pwt.sim.Simulation;
import pl.mzebrows.pwt.sim.component.Returns;
import pl.mzebrows.pwt.sim.def.Look;

/**
 * The return arrows (G0131): {@code <} and {@code >} either side of each return point a commander played on this machine
 * is choosing, in his colour, while he can still step it - not confirmed - and there is more than one candidate. Read
 * from the simulation's {@link Returns}, never chosen here. A few slots, nothing allocated.
 */
public final class ReturnArrows {

    private final ReturnArrowMark mark;
    private final Palette palette;
    private final IntPredicate local;
    private final Color scratch = new Color();

    private Returns returns = new Returns();

    /**
     * Arrows drawn by this mark, in each player's colour.
     *
     * @param local whether a slot is played on this machine - another machine's player chooses on his own
     */
    public ReturnArrows(ReturnArrowMark mark, Palette palette, IntPredicate local) {
        this.mark = mark;
        this.palette = palette;
        this.local = local;
    }

    /** Points it at a world. Again after a restart - a new simulation is a new engine. */
    public void bind(Simulation world) {
        returns = world.returns();
    }

    /** Whether this choice gets arrows: his, unlocked, and with somewhere else to step to. */
    static boolean shows(Returns.Choice choice, IntPredicate local) {
        return local.test(choice.slot()) && !choice.confirmed() && choice.candidates() > 1;
    }

    /** Draws every arrow, inside a filled shape pass. */
    void draw(ShapeRenderer shapes) {
        for (int i = 0; i < returns.choices.size; i++) {
            Returns.Choice choice = returns.choices.get(i);
            if (!shows(choice, local)) {
                continue;
            }
            scratch.set(palette.colorFor(Look.COMMANDER, choice.slot()));
            scratch.a *= mark.alpha();
            shapes.setColor(scratch);
            arrow(shapes, choice.x() - mark.tail(), choice.y(), -1f);
            arrow(shapes, choice.x() + mark.tail(), choice.y(), 1f);
        }
    }

    /** One chevron with its point here, away from the place, its arms reaching back towards it: west {@code <}, east {@code >}. */
    private void arrow(ShapeRenderer shapes, float pointX, float pointY, float way) {
        float backX = pointX - way * mark.size();
        shapes.rectLine(pointX, pointY, backX, pointY + mark.size(), mark.stroke());
        shapes.rectLine(pointX, pointY, backX, pointY - mark.size(), mark.stroke());
    }
}
