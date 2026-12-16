package top.focess.mahjong.round.view;

/**
 * The current stage of a suited round with optional exchange and declaration phases.
 */
public enum RoundPhase {
    EXCHANGING,
    DECLARING,
    TURN,
    REACTING,
    FINISHED
}
