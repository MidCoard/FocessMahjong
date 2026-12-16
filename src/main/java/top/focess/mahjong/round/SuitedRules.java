package top.focess.mahjong.round;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.tile.Tile;
import top.focess.mahjong.tile.TileSet;

import java.util.Set;

/** Defaults for families using the numbered wall. Each family controls its shuffle and opening. */
public interface SuitedRules<R extends MahjongRound<?, ?>> extends MahjongRules<R> {

    @Override
    default TileSet<Tile> tileSet() {
        return TileSet.SUITED;
    }

    @Override
    default int defaultPlayerCount() {
        return 4;
    }

    /** Chooses the shared opening, turn and response actions enabled for this profile. */
    Set<ActionType> actions();

    /** Starts a default table with seat zero as dealer. */
    default R start(final long seed) {
        return this.start(seed, this.defaultPlayerCount(), 0);
    }

    @Override
    default R start(final long seed, final int playerCount, final int dealer) {
        return this.setup(seed, playerCount, dealer).start();
    }

    /** Creates the private initial deal without advancing play. */
    SuitedSetup<R> setup(long seed, int playerCount, int dealer);

    /** The deal format used by the seeded factory. */
    default RoundSeedVersion seedVersion() {
        return RoundSeedVersion.FULL_64_V2;
    }

    /** Fixed tables use the default seat count. Variable tables override this check. */
    default void validateTable(final int playerCount) {
        if (playerCount != this.defaultPlayerCount())
            throw new IllegalArgumentException(this.name() + " requires " + this.defaultPlayerCount() + " seats");
    }
}
