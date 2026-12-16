package top.focess.mahjong.round.view;

import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.round.event.DiscardEvent;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/**
 * One seat as seen by a particular viewer. Discard history includes tiles taken by other seats.
 * Each meld slot preserves its declaration position. An empty slot is a concealed kong whose
 * face stays hidden from spectators and opponents until the round ends.
 */
public record SeatView(int handSize, List<DiscardEvent> discardHistory, List<Optional<Meld>> meldSlots,
                       int score, boolean hasWon) {

    public SeatView {
        discardHistory = List.copyOf(discardHistory);
        meldSlots = List.copyOf(meldSlots);
    }

    /** Visible melds in declaration order. Use {@link #meldSlots()} to count or display hidden kongs. */
    public List<Meld> melds() {
        return this.meldSlots.stream().flatMap(Optional::stream).toList();
    }

    /**
     * Returns the historical discard tile types in order, without their revisions.
     */
    public List<Tile> discards() {
        return this.discardHistory.stream().map(DiscardEvent::tile).toList();
    }
}
