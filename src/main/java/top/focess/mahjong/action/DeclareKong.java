package top.focess.mahjong.action;

import top.focess.mahjong.tile.Tile;

import java.util.Objects;

/** A concealed kong or an upgrade of a pung on the acting seat's turn. */
public record DeclareKong(ActionType type, Tile tile) implements Action {

    public DeclareKong {
        if (type != ActionType.CONCEALED_KONG && type != ActionType.ADDED_KONG && type != ActionType.DELAYED_KONG)
            throw new IllegalArgumentException("Expected a kong declaration");
        Objects.requireNonNull(tile, "tile");
    }
}
