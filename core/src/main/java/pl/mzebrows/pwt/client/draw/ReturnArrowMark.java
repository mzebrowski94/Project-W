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
 * @param pulseHz how many times a second they beat while he chooses, at most {@link GraphicConfig#MAX_PULSE_HZ}; zero
 *     holds them still
 * @param swing how far outward, in world units, each arrow is pushed at the top of a beat
 * @param light how far towards white his colour goes at the top of a beat, in {@code [0, 1]}
 */
public record ReturnArrowMark(
        float gap, float size, float stroke, float alpha, float pulseHz, float swing, float light) {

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
        if (!(pulseHz >= 0f && pulseHz <= GraphicConfig.MAX_PULSE_HZ)) {
            throw new IllegalArgumentException(
                    "return arrows may beat at most " + GraphicConfig.MAX_PULSE_HZ + " times a second, not " + pulseHz);
        }
        if (!(swing >= 0f && swing < gap)) {
            throw new IllegalArgumentException("return arrows' swing must be in [0, gap), was " + swing);
        }
        if (!(light >= 0f && light <= 1f)) {
            throw new IllegalArgumentException("return arrows' light must be in [0, 1], was " + light);
        }
    }

    /** How far into a beat they are this many seconds in, in {@code [0, 1]}: a sine from rest, so it eases. */
    private float beatAt(float seconds) {
        return 0.5f - 0.5f * (float) Math.cos(seconds * pulseHz * 2f * Math.PI);
    }

    /** How far outward each arrow is pushed, in world units; none when motion is held still ({@code motionScale} 0). */
    public float swingAt(float seconds, float motionScale) {
        return swing * Math.max(0f, motionScale) * beatAt(seconds);
    }

    /** How far towards white his colour is, in {@code [0, light]}: in step with the swing, and kept with motion off. */
    public float lightAt(float seconds) {
        return light * beatAt(seconds);
    }

    /** How far from the middle an arrow's point is, east-west: past its arms, away from the place. */
    public float tail() {
        return gap + size;
    }
}
