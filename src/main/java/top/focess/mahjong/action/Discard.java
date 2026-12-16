package top.focess.mahjong.action;

import top.focess.mahjong.tile.Tile;

import java.util.Objects;

/**
 * Discards one copy of the given tile type.
 */
public record Discard(Tile tile) implements Action {

    public Discard {
        Objects.requireNonNull(tile, "tile");
    }

    @Override
    public ActionType type() {
        return ActionType.DISCARD;
    }
}
