package top.focess.mahjong.round.opening;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.DeclareMissingSuit;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Private missing-suit choices, submitted once per player in seat order. */
public final class MissingSuitDeclarations {

    private static final List<Action> CHOICES = Arrays.stream(Suit.values())
            .<Action>map(DeclareMissingSuit::new).toList();

    private final int seats;
    private List<Suit> suits = List.of();

    public MissingSuitDeclarations(final int seats) {
        if (seats < 1)
            throw new IllegalArgumentException("Missing-suit declarations require players");
        this.seats = seats;
    }

    /** Once declared, tiles in the missing suit take priority over every other discard. */
    public static Set<Tile> discardableTiles(final List<Tile> hand, final Suit missingSuit) {
        final Set<Tile> choices = EnumSet.noneOf(Tile.class);
        choices.addAll(hand);
        if (choices.stream().anyMatch(tile -> tile.suit() == missingSuit))
            choices.removeIf(tile -> tile.suit() != missingSuit);
        return Collections.unmodifiableSet(choices);
    }

    public List<Action> choices() {
        return this.complete() ? List.of() : MissingSuitDeclarations.CHOICES;
    }

    /** Reject out-of-order or repeated choices before changing any declaration. */
    public void submit(final int seat, final DeclareMissingSuit choice) {
        if (this.complete() || seat != this.suits.size())
            throw new IllegalArgumentException("Unexpected declaration from seat " + seat);
        final List<Suit> next = new ArrayList<>(this.suits);
        next.add(choice.suit());
        this.suits = List.copyOf(next);
    }

    public boolean complete() {
        return this.suits.size() == this.seats;
    }

    /** No player sees another declaration before all players have chosen. */
    public List<Suit> visible() {
        return this.complete() ? this.suits : List.of();
    }
}
