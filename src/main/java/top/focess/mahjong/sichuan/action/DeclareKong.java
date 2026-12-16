package top.focess.mahjong.sichuan.action;

import top.focess.mahjong.tile.Tile;

import java.util.Objects;

/**
 * Declares a concealed kong or upgrades an existing pung on the acting seat's turn.
 */
public record DeclareKong(Tile tile) implements Action {

    public DeclareKong {
        Objects.requireNonNull(tile, "tile");
    }
}
