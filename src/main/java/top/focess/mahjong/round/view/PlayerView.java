package top.focess.mahjong.round.view;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.round.PlayerDecision;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/**
 * Immutable information for one seat, including its own concealed hand.
 * Legal actions are available only while that seat is expected to act.
 */
public record PlayerView<A extends Action, F>(int seat, TableView<F> table, List<Tile> hand, Optional<Tile> drawnTile,
                                            List<A> legalActions) implements PlayerDecision<A> {

    public PlayerView {
        hand = List.copyOf(hand);
        legalActions = List.copyOf(legalActions);
    }

    @Override
    public long revision() {
        return this.table.revision();
    }
}
