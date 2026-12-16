package top.focess.mahjong.sichuan.event;

import top.focess.mahjong.tile.Tile;

/**
 * A tile offered to other seats for a claim, with the seat that offered it.
 */
public record TileOffer(int source, Tile tile, OfferKind kind) {
}
