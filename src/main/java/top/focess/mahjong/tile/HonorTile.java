package top.focess.mahjong.tile;

/** Winds and dragons (字牌). They have no numeric rank. */
public sealed interface HonorTile extends TileFace permits Wind, Dragon {
}
