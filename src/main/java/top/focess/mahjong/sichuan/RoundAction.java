package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.action.Action;

import java.util.Objects;

/**
 * One accepted action in the round owner's replay record.
 */
public record RoundAction(int seat, Action action) {

    public RoundAction {
        Objects.requireNonNull(action, "action");
    }
}
