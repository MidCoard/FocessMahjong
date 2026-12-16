package top.focess.mahjong.round.opening;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.ExchangeTiles;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.tile.Tile;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Holds private selections until every seat is ready to exchange simultaneously.
 */
public final class OpeningExchange {

    private final List<PlayerHand> seats;
    private final int offset;
    private final List<List<Tile>> selections = new ArrayList<>();

    public OpeningExchange(final List<PlayerHand> seats, final int offset) {
        if (offset < 1 || offset >= seats.size())
            throw new IllegalArgumentException("Exchange must move tiles to another seat");
        this.seats = List.copyOf(seats);
        this.offset = offset;
    }

    /**
     * Enumerates the distinct same-suit selections in stable order.
     */
    public List<Action> choices() {
        if (this.complete())
            return List.of();
        final List<Tile> sorted = this.seats.get(this.selections.size()).sortedHand();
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
    public void submit(final int actor, final ExchangeTiles selection) {
        if (this.complete() || actor != this.selections.size())
            throw new IllegalArgumentException("Unexpected exchange from seat " + actor);
        final List<Tile> held = new ArrayList<>(this.seats.get(actor).concealed());
        for (final Tile tile : selection.tiles())
            if (!held.remove(tile))
                throw new IllegalArgumentException("Seat cannot exchange " + tile);
        this.selections.add(selection.tiles());
        if (!this.complete())
            return;

        for (int seat = 0; seat < this.seats.size(); seat++) {
            final int sender = Math.floorMod(seat - this.offset, this.seats.size());
            this.seats.get(seat).exchangeTiles(this.selections.get(seat), this.selections.get(sender));
        }
    }

    public boolean complete() {
        return this.selections.size() == this.seats.size();
    }

    /** The direction becomes public only once the exchange has taken place. */
    public OptionalInt visibleOffset() {
        return this.complete() ? OptionalInt.of(this.offset) : OptionalInt.empty();
    }
}
