package top.focess.mahjong.tile;

/**
 * A distinct face on a Mahjong tile. Equal faces can occur several times in a wall.
 * Only numbered tiles have a suit and rank.
 */
public interface TileFace {

    /** Stable name within this family of tiles. */
    String name();
}
