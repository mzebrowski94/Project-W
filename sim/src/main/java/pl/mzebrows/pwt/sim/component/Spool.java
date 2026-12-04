package pl.mzebrows.pwt.sim.component;

import com.badlogic.ashley.core.Component;
import com.badlogic.gdx.utils.Pool;

/**
 * A commander's <strong>spool</strong> and the <strong>lance</strong> it fires (G0133): how long the trigger of a gun
 * that spools has been held, and - once let go full - the lance running from where it left, along the aim it was let go
 * at.
 *
 * <p>Everything here is counted by {@code CommanderControlSystem}, which owns his trigger; a crate opened under him cuts
 * the spool short from {@code ActionSystem}, which owns the key. The lance's shots are named by a {@link Handle}, never
 * an entity (ADR 0016).
 */
public final class Spool implements Component, Pool.Poolable {

    /** Where {@link #ticks} and {@link #sinceLanceTicks} stop counting: longer than anything is drawn for. */
    public static final int LONG_AGO = 1 << 20;

    /**
     * How many ticks the trigger has been held spooling, held at {@link #LONG_AGO}; zero is not spooling. At the gun's
     * spool or past it, it is full - and how far past is how long ago it filled, for its flash.
     */
    public int ticks;

    /** Whether a spool was cut short and the trigger has not been let go since: nothing spools until it is. */
    public boolean spent;

    /** How much of the lance is left to fire, in ticks; zero is none firing. */
    public int lanceTicks;

    /** How many shots the lance has fired, and how many ticks until its next. */
    public int lanceShots;

    public int nextShotTicks;

    /** Which way the lance goes, as a unit vector: his aim when he let go, frozen for the whole lance. */
    public float aimX;

    public float aimY;

    /** Where the lance leaves from: the muzzle of its first shot. */
    public float fromX;

    public float fromY;

    /** How far from {@link #fromX} its first shot has got, in world units: the line the renderer narrows and fades. */
    public float reach;

    /** The lance's first shot, while it flies; {@link Handle#NOBODY} once it is gone or before there is one. */
    public long lead = Handle.NOBODY;

    /**
     * How many ticks since his last lance ended, held at {@link #LONG_AGO}; {@link #LONG_AGO} if he never fired one. A
     * look's clock - the lance's fade is drawn from it - and nothing in the simulation reads it.
     */
    public int sinceLanceTicks = LONG_AGO;

    /** Whether a lance is firing. */
    public boolean lancing() {
        return lanceTicks > 0;
    }

    /** Cut short: nothing fires, nothing is spent, and the trigger must be let go before it spools again. */
    public void drop() {
        ticks = 0;
        spent = true;
    }

    @Override
    public void reset() {
        ticks = 0;
        spent = false;
        lanceTicks = 0;
        lanceShots = 0;
        nextShotTicks = 0;
        aimX = 0f;
        aimY = 0f;
        fromX = 0f;
        fromY = 0f;
        reach = 0f;
        lead = Handle.NOBODY;
        sinceLanceTicks = LONG_AGO;
    }
}
