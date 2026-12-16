package top.focess.mahjong.sichuan.event;

import top.focess.mahjong.tile.Tile;

/**
 * One public discard. Its revision identifies the exact offer in a resolved discard claim.
 */
public record DiscardEvent(long revision, Tile tile) {
}
