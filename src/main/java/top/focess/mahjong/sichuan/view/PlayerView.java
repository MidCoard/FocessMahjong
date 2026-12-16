package top.focess.mahjong.sichuan.view;

import top.focess.mahjong.round.PlayerDecision;
import top.focess.mahjong.sichuan.action.Action;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/**
 * Immutable information for one seat, including its own concealed hand.
 * Legal actions are available only while that seat is expected to act.
 */
public record PlayerView(int seat, RoundView table, List<Tile> hand, Optional<Tile> drawnTile,
                         List<Action> legalActions) implements PlayerDecision<Action> {

    public PlayerView {
        hand = List.copyOf(hand);
        legalActions = List.copyOf(legalActions);
    }

    @Override
    public long revision() {
        return this.table.revision();
    }
}
