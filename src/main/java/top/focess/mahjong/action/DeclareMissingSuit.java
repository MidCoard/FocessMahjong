package top.focess.mahjong.action;

import top.focess.mahjong.tile.Suit;

import java.util.Objects;

/**
 * Declares the suit the player must clear before discarding from other suits or winning.
 */
public record DeclareMissingSuit(Suit suit) implements Action {

    public DeclareMissingSuit {
        Objects.requireNonNull(suit, "suit");
    }

    @Override
    public ActionType type() {
        return ActionType.DECLARE_MISSING_SUIT;
    }
}
