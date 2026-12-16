package top.focess.mahjong.sichuan;

import java.util.List;
import java.util.Objects;

/**
 * The original wall and accepted actions. This owner-only snapshot includes concealed information.
 */
public record RoundReplay(RoundSetup setup, List<RoundAction> actions) {

    public RoundReplay {
        Objects.requireNonNull(setup, "setup");
        actions = List.copyOf(actions);
    }

    /**
     * Recreates the saved state and verifies every recorded action against its acting seat.
     * The restored round can continue if the record ends before settlement.
     */
    public SichuanRound restore() {
        final SichuanRound round = SichuanRound.start(this.setup);
        long revision = 0;
        for (final RoundAction entry : this.actions)
            round.step(entry.seat(), revision++, entry.action());
        return round;
    }
}
