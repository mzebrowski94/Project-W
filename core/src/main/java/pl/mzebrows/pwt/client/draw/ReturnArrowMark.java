package pl.mzebrows.pwt.client.draw;

/**
 * How to draw the <strong>return arrows</strong> (G0131): a {@code <} and a {@code >} either side of a commander's return
 * point, in his colour, on his own machine only, while he can still step it and there is more than one place to step
 * to. What he chooses with, so never behind the PROMPTS switch, and drawn over the trees as the down mark is. The
 * simulation says only where the place is ({@code Returns}); nothing about how it looks (G0003).
 *
 * @param gap how far from the place's middle each arrow's arms end, in world units: room for the place itself
 * @param size how far each arrow's arms reach back from its point, along and across, in world units
 * @param stroke how thick an arm is, in world units; less than the arm is long
 * @param alpha how opaque the arrows are, in {@code [0, 1]}
 */
public record ReturnArrowMark(float gap, float size, float stroke, float alpha) {

    public ReturnArrowMark {
        if (gap <= 0f || size <= 0f) {
            throw new IllegalArgumentException("return arrows' gap and size must be positive");
        }
        if (stroke <= 0f || stroke >= size) {
            throw new IllegalArgumentException("return arrows' stroke must be in (0, size), was " + stroke);
        }
        if (alpha <= 0f || alpha > 1f) {
            throw new IllegalArgumentException("return arrows' alpha must be in (0, 1], was " + alpha);
        }
    }

    /** How far from the middle an arrow's point is, east-west: past its arms, away from the place. */
    public float tail() {
        return gap + size;
    }
}
