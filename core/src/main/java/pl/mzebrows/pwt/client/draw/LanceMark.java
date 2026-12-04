package pl.mzebrows.pwt.client.draw;

import com.badlogic.gdx.graphics.Color;

/**
 * How to draw a spool and the end of a lance (G0133). The simulation says how far the spool has gone, how long ago it
 * filled, and where a lance left from, which way, how far and how long ago it ended; nothing about how that looks
 * (G0003). The lance's own shots draw themselves, as the laser's do.
 *
 * @param ball the ball growing in front of his muzzle with the spool
 * @param streaks the streaks of energy drawn in towards the ball from round him
 * @param flash the short flash that says the spool is full and he can let go
 * @param fade the lance narrowing and fading once it has stopped landing anything
 */
public record LanceMark(Ball ball, Streaks streaks, Flash flash, Fade fade) {

    /**
     * A disc in front of his muzzle.
     *
     * @param ahead how far in front of his middle, as a multiple of his radius
     * @param radiusFrom how wide it is as the spool starts, in world units
     * @param radiusTo how wide it is once the spool is full
     * @param color its colour
     */
    public record Ball(float ahead, float radiusFrom, float radiusTo, Color color) {

        public Ball {
            if (ahead < 0f || radiusFrom < 0f || radiusTo < radiusFrom) {
                throw new IllegalArgumentException("a spool's ball sits ahead of him and grows, was ahead " + ahead
                        + ", radius " + radiusFrom + " to " + radiusTo);
            }
        }

        /** How wide it is with the spool {@code spool} of the way to full. */
        public float radiusFor(float spool) {
            return radiusFrom + (radiusTo - radiusFrom) * spool;
        }
    }

    /**
     * Short lines falling in on the ball from a ring round him.
     *
     * @param count how many at once
     * @param from how far from the ball they start, as a multiple of his radius
     * @param length how long one is, as a share of that distance
     * @param width how wide one is, in world units
     * @param hz how many times a second each falls the whole way in
     * @param color their colour; drawn more opaque as the spool fills
     */
    public record Streaks(int count, float from, float length, float width, float hz, Color color) {

        public Streaks {
            if (count < 0 || from <= 0f || length <= 0f || length > 1f || width <= 0f || hz <= 0f) {
                throw new IllegalArgumentException("a spool's streaks fall in from a ring, a share of the way long");
            }
        }

        /** How far in streak {@code index} has fallen, in {@code [0, 1)}, this far into the level's clock. */
        public float fallen(int index, float seconds) {
            float phase = seconds * hz + (float) index / Math.max(1, count);
            return phase - (float) Math.floor(phase);
        }
    }

    /**
     * A ring that bursts out of the ball as the spool fills and fades.
     *
     * @param seconds how long it lasts
     * @param grow how far past the full ball it grows, as a multiple of the ball
     * @param width how thick its ring is, as a multiple of the ball
     * @param color its colour
     */
    public record Flash(float seconds, float grow, float width, Color color) {

        public Flash {
            if (seconds <= 0f || grow < 1f || width <= 0f) {
                throw new IllegalArgumentException("a flash lasts and grows out of the ball");
            }
        }

        /** How strong it is, one as the spool fills and nothing after {@link #seconds}; zero while it is not full. */
        public float strength(float fullAgo) {
            if (fullAgo < 0f || fullAgo >= seconds) {
                return 0f;
            }
            return 1f - fullAgo / seconds;
        }
    }

    /**
     * The lance's line, narrowing and fading after its shots have gone. Cosmetic: nothing lands while it fades.
     *
     * @param seconds how long it takes to go
     * @param width how wide it is as it starts, in world units; its colour is {@code graphic.color.lance}
     */
    public record Fade(float seconds, float width) {

        public Fade {
            if (seconds <= 0f || width <= 0f) {
                throw new IllegalArgumentException("a lance's fade lasts and has a width");
            }
        }

        /** How much of it is left, one as the lance ends and nothing after {@link #seconds}; zero while it fires. */
        public float left(boolean lancing, float ago) {
            if (lancing || ago >= seconds) {
                return 0f;
            }
            return 1f - ago / seconds;
        }
    }
}
