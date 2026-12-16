package top.focess.mahjong.tile;

/** Flowers and seasons (花牌). A rule family decides when to expose and replace them. */
public sealed interface BonusTile extends TileFace permits Flower, Season {
}
