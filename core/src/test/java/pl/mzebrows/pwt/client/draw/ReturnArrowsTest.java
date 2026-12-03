package pl.mzebrows.pwt.client.draw;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import pl.mzebrows.pwt.sim.Handles;
import pl.mzebrows.pwt.sim.component.Returns;

/** The return arrows show a player what he can still step to, on his own machine, and nothing more (G0131). */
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

    private static boolean onlySlotZeroHere(int slot) {
        return slot == 0;
    }

    private static Returns.Choice choice(int slot, int candidates, boolean confirmed) {
        return new Returns.Choice(slot, Handles.NOBODY, 10f, 50f, candidates, confirmed);
    }
}
