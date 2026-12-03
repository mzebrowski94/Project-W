package pl.mzebrows.pwt.client.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import pl.mzebrows.pwt.sim.Handles;
import pl.mzebrows.pwt.sim.component.Returns;

/** The return arrows show a player what he can still step to, on his own machine, and nothing more, beating (G0131). */
class ReturnArrowsTest {

    @Test
    void showsArrowsForHisOwnChoiceWhileHeCanStepIt() {
        assertThat(ReturnArrows.shows(choice(0, 2, false), ReturnArrowsTest::onlySlotZeroHere))
                .isTrue();
    }

    @Test
    void showsNoArrowsForAPlayerAtAnotherMachine() {
        assertThat(ReturnArrows.shows(choice(1, 2, false), ReturnArrowsTest::onlySlotZeroHere))
                .isFalse();
    }

    @Test
    void showsNoArrowsWithOnlyOnePlaceToComeBack() {
        assertThat(ReturnArrows.shows(choice(0, 1, false), ReturnArrowsTest::onlySlotZeroHere))
                .isFalse();
    }

    @Test
    void showsNoArrowsOnceHeHasConfirmed() {
        assertThat(ReturnArrows.shows(choice(0, 2, true), ReturnArrowsTest::onlySlotZeroHere))
                .isFalse();
    }

    /** At the top of a beat they stand furthest out and lightest; at rest, where the mark puts them. */
    @Test
    void beatsOutwardAndLighterInStep() {
        ReturnArrowMark mark = new ReturnArrowMark(6f, 2.5f, 0.7f, 0.9f, 2f, 1f, 0.5f);
        float top = 0.25f; // half a beat at 2 a second

        assertThat(mark.swingAt(0f, 1f)).isZero();
        assertThat(mark.lightAt(0f)).isZero();
        assertThat(mark.swingAt(top, 1f)).isCloseTo(1f, within(1e-4f));
        assertThat(mark.lightAt(top)).isCloseTo(0.5f, within(1e-4f));
    }

    /** With motion held still they stay put, and the colour still beats so he can find them. */
    @Test
    void holdsStillButStillLightsWithMotionOff() {
        ReturnArrowMark mark = new ReturnArrowMark(6f, 2.5f, 0.7f, 0.9f, 2f, 1f, 0.5f);

        assertThat(mark.swingAt(0.25f, 0f)).isZero();
        assertThat(mark.lightAt(0.25f)).isPositive();
    }

    @Test
    void refusesABeatFasterThanAnyPulse() {
        assertThatThrownBy(() -> new ReturnArrowMark(6f, 2.5f, 0.7f, 0.9f, GraphicConfig.MAX_PULSE_HZ + 1f, 1f, 0.5f))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static boolean onlySlotZeroHere(int slot) {
        return slot == 0;
    }

    private static Returns.Choice choice(int slot, int candidates, boolean confirmed) {
        return new Returns.Choice(slot, Handles.NOBODY, 10f, 50f, candidates, confirmed);
    }
}
