package top.focess.mahjong.round.view;

import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.round.event.DiscardEvent;
import top.focess.mahjong.tile.Tile;

import java.util.List;

/**
 * The public state of one seat. Discard history includes tiles taken by other seats.
 */
public record SeatView(int handSize, List<DiscardEvent> discardHistory, List<Meld> melds,
                       int score, boolean hasWon) {

    public SeatView {
        discardHistory = List.copyOf(discardHistory);
        melds = List.copyOf(melds);
    }

    /**
     * Returns the historical discard tile types in order, without their revisions.
     */
    public List<Tile> discards() {
        return this.discardHistory.stream().map(DiscardEvent::tile).toList();
    }
}
