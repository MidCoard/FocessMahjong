package top.focess.mahjong.round;

import top.focess.mahjong.action.Action;

import java.util.Objects;

/**
 * One accepted action in the round owner's replay record.
 */
public record RoundAction<A extends Action>(int seat, A action) {

    public RoundAction {
        Objects.requireNonNull(action, "action");
    }
}
