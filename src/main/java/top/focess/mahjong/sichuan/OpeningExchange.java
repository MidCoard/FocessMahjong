package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.action.Action;
import top.focess.mahjong.sichuan.action.ExchangeTiles;
import top.focess.mahjong.tile.Tile;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Holds private selections until every seat is ready to exchange simultaneously.
 */
final class OpeningExchange {

    private final List<RoundSeat> seats;
    private final int offset;
    private final List<List<Tile>> selections = new ArrayList<>();

    OpeningExchange(final List<RoundSeat> seats, final int offset) {
        this.seats = List.copyOf(seats);
        this.offset = offset;
    }

    /**
     * Enumerates the distinct same-suit selections in stable order.
     */
    static List<Action> choices(final RoundSeat seat) {
        final List<Tile> sorted = seat.sortedHand();
        final Set<Action> choices = new LinkedHashSet<>();
        for (int first = 0; first < sorted.size() - 2; first++)
            for (int second = first + 1; second < sorted.size() - 1; second++)
                for (int third = second + 1; third < sorted.size(); third++)
                    if (sorted.get(first).suit() == sorted.get(third).suit())
                        choices.add(new ExchangeTiles(List.of(sorted.get(first), sorted.get(second), sorted.get(third))));
        return List.copyOf(choices);
    }

    /**
     * Accepts the next ordered selection and performs the exchange when the last seat submits.
     */
    boolean submit(final List<Tile> selection) {
        this.selections.add(selection);
        if (this.selections.size() < this.seats.size())
            return false;

        for (int seat = 0; seat < this.seats.size(); seat++) {
            final int sender = Math.floorMod(seat - this.offset, this.seats.size());
            this.seats.get(seat).exchangeTiles(this.selections.get(seat), this.selections.get(sender));
        }

        this.selections.clear();
        return true;
    }
}
