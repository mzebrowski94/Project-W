package pl.mzebrows.pwt.client.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** A strike drawn as a saw: a toothed polygon turning by how far it has travelled along its arc. */
class SawMarkTest {

    @Test
    void turnsByHowFarItHasTravelledAndTheOtherWayWhenItSweepsClockwise() {
        SawMark saw = new SawMark(6, 0.35f, 72f);

        assertThat(saw.angleFor(2f)).isEqualTo(144f);
        assertThat(saw.angleFor(-2f)).isEqualTo(-144f);
    }

    @Test
    void cutsItsTeethPartOfTheWayIn() {
        SawMark saw = new SawMark(6, 0.25f, 72f);

        assertThat(saw.rootFor(2f)).isEqualTo(1.5f);
        assertThat(saw.pitchDegrees()).isEqualTo(60f);
    }

    @Test
    void refusesASawWithFewerThanThreeTeethOrTeethCutThroughIt() {
        assertThatThrownBy(() -> new SawMark(2, 0.35f, 72f)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SawMark(6, 1f, 72f)).isInstanceOf(IllegalArgumentException.class);
    }
}
