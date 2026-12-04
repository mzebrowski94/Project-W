package pl.mzebrows.pwt.sim.def;

import lombok.With;

/**
 * What a gun fires when its trigger is held until it has <strong>spooled</strong> (G0133): a <strong>lance</strong> -
 * {@code seconds} of {@code gun}'s shots, one every {@code gun}'s cooldown, along the aim its holder had when he let
 * go, landing {@code damage} in all on a body that stands in it the whole time. The commander's fire path is the one
 * reader; a gun in anyone else's hands fires as it always has.
 *
 * <p>"Zero means not for me": {@link #off()} is every gun but the railgun.
 *
 * @param spoolSeconds how long the trigger is held before a release fires the lance rather than the ordinary shot;
 *     zero is a gun that does not spool
 * @param seconds how long the lance fires; no shot of it flies past its end
 * @param damage what its shots land in all on a body standing in it at the muzzle the whole time, before the gun's
 *     damage upgrades - split among them exactly, in whole points (G0054)
 * @param gun what each of its shots is - speed, size, reach, pierce and look - a gun no man carries; its
 *     {@code cooldownSeconds} is the wait between one shot of the lance and the next
 */
@With
public record LanceDef(float spoolSeconds, float seconds, int damage, WeaponKind gun) {

    public LanceDef {
        Require.notNegative("lance spoolSeconds", spoolSeconds);
        Require.notNegative("lance seconds", seconds);
        Require.notNegative("lance damage", damage);
        if (spoolSeconds > 0f && (seconds <= 0f || damage <= 0)) {
            throw new IllegalArgumentException(
                    "a gun that spools fires a lance that lasts and lands something, was seconds " + seconds
                            + ", damage " + damage);
        }
    }

    /** A gun that does not spool. What every gun but the railgun declares. */
    public static LanceDef off() {
        return new LanceDef(0f, 0f, 0, WeaponKind.SIDEARM);
    }

    /** How many ticks apart its shots leave: its gun's cooldown, never less than one. */
    public static int cadenceTicks(WeaponDef gun, float tickSeconds) {
        return Math.max(1, Ticks.of(gun.cooldownSeconds(), tickSeconds));
    }

    /** How many shots it fires: one on its first tick and one every {@link #cadenceTicks} after, while it lasts. */
    public int shots(WeaponDef gun, float tickSeconds) {
        int cadence = cadenceTicks(gun, tickSeconds);
        return (Ticks.of(seconds, tickSeconds) + cadence - 1) / cadence;
    }

    /** Whether holding its trigger spools it at all. */
    public boolean enabled() {
        return spoolSeconds > 0f;
    }
}
