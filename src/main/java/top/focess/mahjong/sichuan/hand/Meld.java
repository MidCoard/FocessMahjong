package top.focess.mahjong.sichuan.hand;

import top.focess.mahjong.tile.Tile;

/**
 * A declared set consisting of identical tile types.
 */
public record Meld(MeldType type, Tile tile) {
}
