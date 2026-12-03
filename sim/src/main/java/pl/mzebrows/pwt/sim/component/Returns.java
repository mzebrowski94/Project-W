package pl.mzebrows.pwt.sim.component;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import org.jspecify.annotations.Nullable;

/**
 * Where each commander who is down or gone has chosen to come back - his <strong>return point</strong> (G0131) - and the
 * keys that choose it. Level state on the level entity, kept by slot because the choice outlives the body that made it:
 * it opens while he lies down, runs through his throes and his wait, and is read the tick he comes back.
 *
 * <p>The keys are written by {@code Simulation.step} from the tick's input, for every slot, before any system runs: the
 * one place a slot's redeploy press and a press of his move's horizontal are told apart from a key held from before.
 * The choices are {@code RespawnSystem}'s alone, through {@code ReturnChoices}. A snapshot carries both (pillar 7); nothing here is read from a camera.
 */
public final class Returns implements Component, Pool.Poolable {

    /**
     * One slot's keys as they were held this tick, and what went down: {@code side} is the way his move leans, -1, 0 or
     * 1; {@code step} the way it was pressed this tick, 0 for none; {@code confirm} whether his redeploy key went down.
     * Kept only for a slot with something held or pressed, so an idle slot costs nothing.
     */
    public record Keys(int slot, int side, boolean redeploying, int step, boolean confirm) {}

    /**
     * One slot choosing: the candidate by the point's handle - {@code Handles.NOBODY} for the spawn area - where it
     * stands, how many candidates there are, and whether he has confirmed it, which locks it.
     */
    public record Choice(int slot, long point, float x, float y, int candidates, boolean confirmed) {}

    public final Array<Keys> keys = new Array<>();

    public final Array<Choice> choices = new Array<>();

    /**
     * Takes one slot's keys for this tick and works out what went down. Allocates only when they changed - a press or a
     * release, never a key held still.
     */
    public void press(int slot, int side, boolean redeploying) {
        int index = keysIndex(slot);
        int wasSide = index < 0 ? 0 : keys.get(index).side();
        boolean wasRedeploying = index >= 0 && keys.get(index).redeploying();
        int step = side != 0 && side != wasSide ? side : 0;
        boolean confirm = redeploying && !wasRedeploying;
        if (index >= 0) {
            Keys was = keys.get(index);
            if (was.side() == side
                    && was.redeploying() == redeploying
                    && was.step() == step
                    && was.confirm() == confirm) {
                return;
            }
        }
        boolean idle = side == 0 && !redeploying && step == 0 && !confirm;
        if (idle) {
            if (index >= 0) {
                keys.removeIndex(index);
            }
        } else if (index >= 0) {
            keys.set(index, new Keys(slot, side, redeploying, step, confirm));
        } else {
            keys.add(new Keys(slot, side, redeploying, step, confirm));
        }
    }

    /** The way this slot's move was pressed this tick: -1 west, 1 east, 0 for no press. */
    public int stepOf(int slot) {
        int index = keysIndex(slot);
        return index < 0 ? 0 : keys.get(index).step();
    }

    /** Whether this slot's redeploy key went down this tick: held now and not the tick before (G0109). */
    public boolean confirms(int slot) {
        int index = keysIndex(slot);
        return index >= 0 && keys.get(index).confirm();
    }

    /** This slot's choice, or null while he is not choosing. */
    public @Nullable Choice choiceOf(int slot) {
        int index = choiceIndex(slot);
        return index < 0 ? null : choices.get(index);
    }

    /** Whether this slot has confirmed where he comes back. */
    public boolean confirmed(int slot) {
        Choice choice = choiceOf(slot);
        return choice != null && choice.confirmed();
    }

    /** Puts this slot's choice in, replacing what it was; nothing when it has not changed. Allocates once per change. */
    public void choose(Choice choice) {
        int index = choiceIndex(choice.slot());
        if (index < 0) {
            choices.add(choice);
        } else if (!choices.get(index).equals(choice)) {
            choices.set(index, choice);
        }
    }

    /** Drops this slot's choice: he is on his feet. */
    public void drop(int slot) {
        int index = choiceIndex(slot);
        if (index >= 0) {
            choices.removeIndex(index);
        }
    }

    private int keysIndex(int slot) {
        for (int i = 0; i < keys.size; i++) {
            if (keys.get(i).slot() == slot) {
                return i;
            }
        }
        return -1;
    }

    private int choiceIndex(int slot) {
        for (int i = 0; i < choices.size; i++) {
            if (choices.get(i).slot() == slot) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void reset() {
        keys.clear();
        choices.clear();
    }
}
