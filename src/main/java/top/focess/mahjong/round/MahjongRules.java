package top.focess.mahjong.round;

import top.focess.mahjong.tile.TileSet;

/**
 * A named rule profile that creates independent rounds of its own type.
 * Each profile owns its table constraints and deterministic dealing algorithm.
 */
public interface MahjongRules<R extends MahjongRound<?, ?>> {

    /** Stable profile identifier used to select the rules. */
    String name();

    /** Physical tile inventory used to build and validate a complete wall. */
    TileSet<?> tileSet();

    /** Number of seats to use when the caller has no preference. */
    int defaultPlayerCount();

    /** Starts a seeded round, rejecting unsupported seat counts and out-of-range dealers. */
    R start(long seed, int playerCount, int dealer);
}
