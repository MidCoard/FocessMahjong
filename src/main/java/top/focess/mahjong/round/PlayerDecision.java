package top.focess.mahjong.round;

import java.util.List;

/**
 * An immutable seat observation. Each rule family supplies its own information and action types.
 * A decision returned by a running round always has at least one legal action.
 */
public interface PlayerDecision<A> {

    /** Zero-based seat that owns this observation. */
    int seat();

    /** Round revision to submit with the action. */
    long revision();

    /** Choices available to this seat at this revision, in deterministic order. */
    List<A> legalActions();
}
