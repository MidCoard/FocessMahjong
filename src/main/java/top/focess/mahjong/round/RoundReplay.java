package top.focess.mahjong.round;

import top.focess.mahjong.action.Action;

import java.util.List;
import java.util.Objects;

/** Owner-only snapshot. Includes the opening wall and all private decisions in revision order. */
public record RoundReplay<A extends Action, R extends MahjongRound<A, ?>, T extends SuitedSetup<R>>(
        T setup, List<RoundAction<A>> actions) {

    public RoundReplay {
        Objects.requireNonNull(setup, "setup");
        actions = List.copyOf(actions);
    }

    /** Revalidates every seat and action and returns a resumable round. */
    public R restore() {
        final R round = this.setup.start();
        long revision = 0;
        for (final RoundAction<A> entry : this.actions)
            round.step(entry.seat(), revision++, entry.action());
        return round;
    }
}
