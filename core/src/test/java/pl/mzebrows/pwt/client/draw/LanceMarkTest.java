package pl.mzebrows.pwt.client.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** How a spool and a lance's end are drawn (G0133), at the shipped numbers. */
class LanceMarkTest {

    private static final LanceMark MARK = GraphicConfig.load().lance();

    @Test
    void drawsNoFadeWhileTheLanceIsStillFiring() {
        assertThat(MARK.fade().left(true, 0f)).isZero();
    }

    /** One as it ends, halfway at half its seconds, gone at its seconds. */
    @ParameterizedTest
    @CsvSource({"0, 1", "0.5, 0.5", "1, 0"})
    void fadesTheLanceOutOverItsSecondsOnceItHasStopped(float shareOfItsSeconds, float left) {
        float ago = MARK.fade().seconds() * shareOfItsSeconds;

        assertThat(MARK.fade().left(false, ago)).isCloseTo(left, within(0.01f));
    }

    /** Nothing before it fills, full as it fills, gone after its seconds. */
    @ParameterizedTest
    @CsvSource({"-1, 0", "0, 1", "1, 0"})
    void flashesOnlyJustAfterTheSpoolHasFilled(float shareOfItsSeconds, float strength) {
        float fullAgo = shareOfItsSeconds < 0f ? -1f : MARK.flash().seconds() * shareOfItsSeconds;

        assertThat(MARK.flash().strength(fullAgo)).isCloseTo(strength, within(0.01f));
    }

    @Test
    void growsTheBallWithTheSpool() {
        assertThat(MARK.ball().radiusFor(1f)).isGreaterThan(MARK.ball().radiusFor(0.5f));
        assertThat(MARK.ball().radiusFor(0.5f)).isGreaterThan(MARK.ball().radiusFor(0f));
    }
}
