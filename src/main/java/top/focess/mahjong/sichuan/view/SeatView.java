package top.focess.mahjong.sichuan.view;

import top.focess.mahjong.sichuan.event.DiscardEvent;
import top.focess.mahjong.sichuan.hand.Meld;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/**
 * The public state of one seat. Discard history includes tiles taken by other seats.
 */
public record SeatView(int handSize, List<DiscardEvent> discardHistory, List<Meld> melds, Optional<Suit> missingSuit,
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
