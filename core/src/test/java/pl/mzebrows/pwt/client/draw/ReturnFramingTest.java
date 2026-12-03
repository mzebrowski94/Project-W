package pl.mzebrows.pwt.client.draw;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The view goes to a commander's return point only while no other commander at his machine is on his feet (G0131,
 * pillar 4): one camera frames every local commander, so it may leave the fight for one player's choice only when
 * nobody else here is in it.
 */
class ReturnFramingTest {

    @Test
    void framesHisPlaceWhenNobodyElseHereIsOnHisFeet() {
        boolean[] standing = {false, false, false, false};

        assertThat(ReturnFraming.framesPlace(0, true, standing, ReturnFramingTest::everySlotHere))
                .isTrue();
    }

    @Test
    void staysOnTheFightWhileAnotherHereIsOnHisFeet() {
        boolean[] standing = {false, true, false, false};

        assertThat(ReturnFraming.framesPlace(0, true, standing, ReturnFramingTest::everySlotHere))
                .isFalse();
    }

    /** A player at another machine has a camera of his own: him standing there keeps nobody's view here. */
    @Test
    void framesHisPlaceWhileOnlySomebodyAtAnotherMachineStands() {
        boolean[] standing = {false, true, false, false};

        assertThat(ReturnFraming.framesPlace(0, true, standing, ReturnFramingTest::onlySlotZeroHere))
                .isTrue();
    }

    @Test
    void framesNothingForAManWhoIsNotChoosing() {
        boolean[] standing = {false, false, false, false};

        assertThat(ReturnFraming.framesPlace(0, false, standing, ReturnFramingTest::everySlotHere))
                .isFalse();
    }

    /** Another man down here is not on his feet: two choosing at one screen frame both places. */
    @Test
    void framesBothPlacesWithTwoHereChoosing() {
        boolean[] standing = {false, false, false, false};

        assertThat(ReturnFraming.framesPlace(0, true, standing, ReturnFramingTest::everySlotHere))
                .isTrue();
        assertThat(ReturnFraming.framesPlace(1, true, standing, ReturnFramingTest::everySlotHere))
                .isTrue();
    }

    private static boolean everySlotHere(int slot) {
        return slot >= 0;
    }

    private static boolean onlySlotZeroHere(int slot) {
        return slot == 0;
    }
}
