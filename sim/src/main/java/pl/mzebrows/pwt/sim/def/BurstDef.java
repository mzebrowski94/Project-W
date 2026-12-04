package pl.mzebrows.pwt.sim.def;

import lombok.With;

/**
 * A gun's <strong>burst</strong>: the shots one pull puts in the air one after another, each leaving along the
 * shooter's aim as it is fired. One shot is no burst at all, which is what every gun declares; Burst Fire is what
 * moves the count, through {@code BURST_SHOTS}. Not a volley - a volley's shots leave together - and nothing to do
 * with a slam's circle ({@code burstSeconds}, {@code BurstMark}).
 *
 * @param shots how many shots one pull fires, one after another, before upgrades; at least one
 * @param gapSeconds how long between one shot of a burst and the next - a fact about the gun, moved by nothing,
 *     Weapon Handling included; meaningless for a gun of one shot
 */
@With
public record BurstDef(int shots, float gapSeconds) {

    public BurstDef {
        Require.atLeastOne("burst shots", shots);
        Require.notNegative("burst gapSeconds", gapSeconds);
    }

    /** One shot a pull: no burst. */
    public static BurstDef off() {
        return new BurstDef(1, 0f);
    }
}
