package pl.mzebrows.pwt.client.draw;

/**
 * How to draw a strike - a sweep of the hand strike, and each saw of a Chainsaw swing: a polygon with teeth, as wide
 * as its body, turning about its own middle as it rides its arc - {@code spinDegreesPerUnit} for every world unit it
 * has travelled, the way it sweeps. The teeth are only a look: what it touches is its round body (G0005).
 *
 * @param teeth how many teeth round it, at least three
 * @param toothDepth how deep each tooth is cut, as a share of its radius, inside {@code (0, 1)}
 * @param spinDegreesPerUnit how far it turns for every world unit it travels along its arc
 */
public record SawMark(int teeth, float toothDepth, float spinDegreesPerUnit) {

    private static final int FEWEST_TEETH = 3;

    public SawMark {
        if (teeth < FEWEST_TEETH) {
            throw new IllegalArgumentException("a saw has at least " + FEWEST_TEETH + " teeth, was " + teeth);
        }
        if (toothDepth <= 0f || toothDepth >= 1f) {
            throw new IllegalArgumentException("a saw's teeth are cut part of the way in, was " + toothDepth);
        }
    }

    /** How far it has turned, in degrees, having travelled this far along its arc; negative turns it the other way. */
    public float angleFor(float travelled) {
        return travelled * spinDegreesPerUnit;
    }

    /** Where the cut between two teeth comes to, on a saw of this radius. */
    public float rootFor(float radius) {
        return radius * (1f - toothDepth);
    }

    /** How far apart two teeth are, in degrees. */
    public float pitchDegrees() {
        return 360f / teeth;
    }
}
