package top.focess.mahjong.round;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Owner-only configuration that can reconstruct a fresh round from an exact wall. */
public interface SuitedSetup<R extends MahjongRound<?, ?>> {

    SuitedRules<R> rules();

    /** The exact selection saved with this deal for deterministic replay. */
    Set<ActionType> actions();

    /** Preserve the wall and seats while selecting actions for a new round. */
    SuitedSetup<R> withActions(Set<ActionType> actions);

    /** Exchange clockwise by one seat unless the deal specifies a different direction. */
    default int exchangeOffset() {
        return 1;
    }

    int playerCount();

    int dealer();

    List<Tile> drawOrder();

    R start();

    /** Checks the table and snapshots all physical tiles before the deal. */
    static List<Tile> validatedWall(final SuitedRules<?> rules, final int seats, final int dealer,
                                    final List<Tile> order) {
        rules.validateTable(seats);
        Objects.checkIndex(dealer, seats);
        final List<Tile> wall = List.copyOf(order);
        rules.tileSet().validateWall(wall);
        return wall;
    }
}
