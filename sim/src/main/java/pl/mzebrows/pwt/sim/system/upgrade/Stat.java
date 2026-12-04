package pl.mzebrows.pwt.sim.system.upgrade;

/**
 * Every number an upgrade may move. Each is read in exactly one place: one {@link Reads} method of
 * {@link Modifiers}, with one caller. A stat nobody reads fails the build, rather than being a number
 * somebody tunes to no effect (ADR 0017).
 */
public enum Stat {
    /** How long a gun waits between pulls. Read where every shooter's pull is charged. */
    FIRE_COOLDOWN(Form.SCALE, Reader.GUN),
    /** What each shot of one pull does. Read once per volley. */
    GUN_DAMAGE(Form.SCALE, Reader.GUN),
    /**
     * How many shots one pull fires one after another - its burst; one for every gun until a gun effect adds some
     * (Burst Fire). Read where a pull starts its burst.
     */
    BURST_SHOTS(Form.COUNT, Reader.GUN),
    /** How fast a gun's shots fly. Read once per volley. */
    SHOT_SPEED(Form.SCALE, Reader.GUN),
    /**
     * What one shot adds to its holder's heat bar, in whole percent of the bar, on top of the gun's own. Only ever
     * added, and only by a gun effect naming the one gun it heats (Burst Fire's sidearm): no upgrade lowers heat or
     * heats every gun at once. Read where a shot is charged.
     */
    HEAT_PER_SHOT(Form.COUNT, Reader.GUN),
    /**
     * How hard one pull throws whoever fires it back along his aim, in world units per second, on top of the gun's
     * own recoil - the kick. Read where the kick is given.
     */
    KICK(Form.COUNT, Reader.GUN),
    /** How many men a crate of reinforcements is worth. Read where the crate is spent. */
    MEN_PER_CRATE(Form.COUNT, Reader.SIDE),
    /** How many men past its starting size the squad may hold. Read where a man is landed. */
    SQUAD_HEADROOM(Form.COUNT, Reader.SIDE),
    /** How long a thrower waits between grenades. Read where a grenade leaves the hand. */
    GRENADE_COOLDOWN(Form.SCALE, Reader.UNIT),
    /** How often an occasional behaviour happens, one per {@code AiChance}. Read where the dice are asked. */
    CHANCE(Form.CHANCE, Reader.UNIT),
    /** How fast a driven unit goes, as a share of its pace. Read where a course is committed. */
    SPEED(Form.SCALE, Reader.DRIVEN),
    /** How fast a man's work on a casualty goes. Read where the work is done, for whoever is doing it. */
    STABILISE_SPEED(Form.SCALE, Reader.UNIT),
    /** How long a stun leaves the unit it lands on unable to act. Read where a stun is taken, for whoever takes it. */
    STUN_DURATION(Form.SCALE, Reader.UNIT),
    /**
     * How many wounds a man carries on his feet (G0053). Read where a hit is weighed, for the man it lands
     * on, and by his panel through the same method - so the pips are the number the next hit meets.
     */
    MAX_WOUNDS(Form.COUNT, Reader.UNIT),
    /** How long after his last wound a man's wounds clear on their own, in seconds; zero never. Read where it runs. */
    MEND_SECONDS(Form.COUNT, Reader.UNIT),
    /**
     * How many grenades a commander carries at most (G0077). Read where a throw is weighed, and by his panel
     * through the same method - so the pips are the number the next throw meets.
     */
    GRENADE_MOST(Form.COUNT, Reader.UNIT),
    /**
     * How many dashes a commander holds at most (G0107). Read where a dash is weighed, and by his panel through the
     * same method - so the pips are the number the next press meets.
     */
    DASH_MOST(Form.COUNT, Reader.UNIT),
    /** How long a dash he spent takes to come back (G0107). Read where the clock is wound, for the man dashing. */
    DASH_RECHARGE(Form.SCALE, Reader.UNIT),
    /**
     * How far round him a commander's dash stuns the aliens as it launches - a Rocketman's surge (G0108). None unless
     * an upgrade adds some: zero is off. Read where the surge goes off, for the man dashing.
     */
    SURGE_REACH(Form.COUNT, Reader.UNIT),
    /**
     * How many cards of one cache the armoury deck holds (G0056). Read where a crate is dealt its
     * pickups; the side's number, moved only by a {@code Deal}.
     */
    ARMOURY_CARDS(Form.COUNT, Reader.SIDE),
    /**
     * The fewest pickups a crate is dealt (G0056). Read where a crate is dealt, on its first opening; the
     * side's number. The most is the crate's own, and never less than this.
     */
    CRATE_LEAST(Form.COUNT, Reader.SIDE),
    /**
     * How many of one card every crate holds at least (G0056). Read where a crate is dealt; the side's
     * number, moved only by a {@code Stock}.
     */
    CRATE_STOCK(Form.COUNT, Reader.SIDE),
    /**
     * How many cards one more a crate holds when this commander opens it before any other with it has (G0110). None
     * unless an upgrade adds some: zero is off. Read where the crate is opened, for the man opening it.
     */
    CRATE_EXTRA(Form.COUNT, Reader.UNIT),
    /** How fast a leap flies. Read where a leap leaves the ground, and held for that flight. */
    LEAP_SPEED(Form.SCALE, Reader.UNIT),
    /** How close a man must be before a leaper commits. Read where it decides whether to commit. */
    LEAP_TRIGGER_RANGE(Form.SCALE, Reader.UNIT),
    /** How long a leap is in the air, and so how far it goes. Read where a leap leaves the ground. */
    LEAP_AIRBORNE_TICKS(Form.SCALE, Reader.UNIT),
    /** How many leaps one commitment strings together. Read where it commits, at a man - a door gets one. */
    LEAP_SEQUENCE_LENGTH(Form.COUNT, Reader.UNIT),
    /** How far from its patch's middle an idle unit picks somewhere to amble to. Read where it picks. */
    WANDER_RADIUS(Form.SCALE, Reader.UNIT),
    /** How close a man must come before an unaware unit notices him. Read where it is asked whether it does. */
    DETECTION_RANGE(Form.SCALE, Reader.UNIT),
    /**
     * How far a man must get before a hunting unit gives up. Read where it is asked whether it does; never
     * shorter than the detection range at any rank (SimConfigTest).
     */
    LOSE_RANGE(Form.SCALE, Reader.UNIT),
    /** How many a nest's brood holds, the size it drew plus what is held. Read where the brood is sized, for the nest. */
    NEST_BROOD_SIZE(Form.COUNT, Reader.UNIT),
    /** How many circles of venom an alien leaves where it dies (G0076). Read where it dies, for the one dying. */
    DEATH_SLICKS(Form.COUNT, Reader.UNIT),
    /**
     * Whether a commander's grenade key sets a sentry down rather than throwing (G0129): Engineer's. None unless an
     * upgrade adds some: zero is off. Read where a throw is let go, and by his panel through the same method - so the
     * slot shows what the next press makes.
     */
    SETS_SENTRIES(Form.COUNT, Reader.UNIT),
    /**
     * Whether a swing of his hand strike is two saws, the second riding the same arc further out - Chainsaw's. None
     * unless an upgrade adds some: zero is off. Read where a swing is released, for the man swinging.
     */
    OUTER_SAW(Form.COUNT, Reader.UNIT);

    /** How an effect moves the number. */
    public enum Form {
        /** By a whole percentage of its base, held inside the stat's range. */
        SCALE,
        /** By whole amounts added to its base, held at the stat's floor. */
        COUNT,
        /** By chances per second added to its base, never below zero. */
        CHANCE
    }

    /** Who reads it, which decides whom an effect on it may target. */
    public enum Reader {
        /** A unit, about the gun it is holding: an effect may name the gun. */
        GUN,
        /** A unit, about itself. */
        UNIT,
        /**
         * A unit whose course {@code DriveSystem} commits - a trooper or an alien. Never a commander,
         * whose velocity is his own control's (G0010), so no effect reaching one may name it.
         */
        DRIVEN,
        /** Nobody in particular: the side's own number, such as what a crate is worth. */
        SIDE
    }

    private final Form form;
    private final Reader reader;

    Stat(Form form, Reader reader) {
        this.form = form;
        this.reader = reader;
    }

    public Form form() {
        return form;
    }

    public Reader reader() {
        return reader;
    }
}
