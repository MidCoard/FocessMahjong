package top.focess.mahjong.round;

import java.util.Optional;

/**
 * A single-owner, turn-based round. A round has either a pending decision or a final result.
 * Only the owner may request decisions, which can include private player information.
 */
public interface MahjongRound<A, D extends PlayerDecision<A>> {

    /** Returns the current decision without advancing play, or empty after settlement. */
    Optional<D> decision();

    /**
     * Accepts a legal action and advances to the next decision or settlement.
     * Wrong seats, stale revisions and illegal actions must leave the state unchanged.
     */
    void step(int seat, long expectedRevision, A action);

    /** Returns scores and winners only once play has ended. */
    Optional<RoundResult> result();
}
