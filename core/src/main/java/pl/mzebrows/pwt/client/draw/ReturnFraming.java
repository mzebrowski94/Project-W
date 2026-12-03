package pl.mzebrows.pwt.client.draw;

import java.util.function.IntPredicate;

/**
 * Whether the view goes to a commander's <strong>return point</strong> rather than to him (G0131). One camera frames
 * every commander played at a machine (pillar 4), so it leaves the fight for one player's choice only while nobody
 * else at that machine is on his feet; otherwise his panel shows the place instead. The simulation publishes the
 * choice; this is the client's framing of it, and nothing here is read back.
 */
public final class ReturnFraming {

    private ReturnFraming() {}

    /**
     * Whether the view watches this slot's return point this frame rather than his body.
     *
     * @param slot the slot that may be choosing
     * @param choosing whether he is choosing a return point now
     * @param standing by slot, whether that slot's commander is on his feet
     * @param local whether a slot is played at this machine
     */
    public static boolean framesPlace(int slot, boolean choosing, boolean[] standing, IntPredicate local) {
        if (!choosing || !local.test(slot)) {
            return false;
        }
        for (int other = 0; other < standing.length; other++) {
            if (other != slot && standing[other] && local.test(other)) {
                return false;
            }
        }
        return true;
    }
}
