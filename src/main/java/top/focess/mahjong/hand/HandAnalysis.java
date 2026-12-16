package top.focess.mahjong.hand;

import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** A physically valid fourteen-tile candidate, including any tile supplied to complete it. */
public final class HandAnalysis {

    private static final Tile[] TILE_TYPES = Tile.values();

    private final int[] counts;
    private final List<Meld> melds;
    private final Set<Suit> suits;
    private final Optional<HandPattern> pattern;

    private HandAnalysis(final int[] counts, final List<Meld> melds, final Set<Suit> suits,
                         final Optional<HandPattern> pattern) {
        this.counts = counts;
        this.melds = List.copyOf(melds);
        this.suits = suits;
        this.pattern = pattern;
    }

    /** Counts physical copies across concealed tiles and declared melds, including all four tiles of a kong. */
    public int copiesOf(final Tile tile) {
        return this.counts[tile.ordinal()];
    }

    /** Returns all declared sets in declaration order. */
    public List<Meld> melds() {
        return this.melds;
    }

    /** Checks the entire hand, including declared sets and the candidate tile. */
    public boolean containsSuit(final Suit suit) {
        return this.suits.contains(suit);
    }

    /** A family may recognize an additional winning shape even when the common patterns do not match. */
    public Optional<HandPattern> pattern() {
        return this.pattern;
    }

    static Optional<HandAnalysis> analyze(final List<Tile> hand, final List<Meld> melds,
                                          final @Nullable Tile candidate) {
        if (hand.size() + 3 * melds.size() + (candidate == null ? 0 : 1) != 14)
            return Optional.empty();

        final int[] counts = new int[HandAnalysis.TILE_TYPES.length];
        for (final Tile tile : hand)
            counts[tile.ordinal()]++;
        if (candidate != null)
            counts[candidate.ordinal()]++;

        // Only concealed tiles need decomposition. Declared sets still count toward the physical limit.
        final @Nullable HandShape shape = HandAnalysis.winningShape(counts, melds);
        for (final Meld meld : melds)
            for (final Tile tile : meld.tiles())
                counts[tile.ordinal()]++;

        final Set<Suit> suits = EnumSet.noneOf(Suit.class);
        int roots = 0;
        for (final Tile tile : HandAnalysis.TILE_TYPES) {
            final int count = counts[tile.ordinal()];
            if (count == 0)
                continue;
            if (count > 4)
                return Optional.empty();
            suits.add(tile.suit());
            if (count == 4)
                roots++;
        }
        final Optional<HandPattern> pattern = shape == null ? Optional.empty()
                : Optional.of(new HandPattern(shape, suits.size() == 1, roots));
        return Optional.of(new HandAnalysis(counts, melds, suits, pattern));
    }

    /**
     * Recognizes seven pairs and all triplets before trying sequences.
     */
    private static @Nullable HandShape winningShape(final int[] counts, final List<Meld> melds) {
        boolean sevenPairs = melds.isEmpty();
        boolean allTriplets = melds.stream().noneMatch(meld -> meld.type() == MeldType.CHOW);
        int pairs = 0;
        for (final int count : counts) {
            if (count % 2 != 0)
                sevenPairs = false;
            if (count == 2)
                pairs++;
            else if (count != 0 && count != 3)
                allTriplets = false;
        }

        if (sevenPairs)
            return HandShape.SEVEN_PAIRS;
        if (allTriplets && pairs == 1)
            return HandShape.ALL_TRIPLETS;
        return HandAnalysis.hasSetsAndPair(counts, 0, true) ? HandShape.STANDARD : null;
    }

    /**
     * Removes a group containing the lowest remaining tile, then checks the remainder.
     */
    private static boolean hasSetsAndPair(final int[] counts, int first, final boolean needPair) {
        while (first < counts.length && counts[first] == 0)
            first++;
        if (first == counts.length)
            return !needPair;

        if (needPair && counts[first] >= 2) {
            counts[first] -= 2;
            final boolean valid = HandAnalysis.hasSetsAndPair(counts, first, false);
            counts[first] += 2;
            if (valid)
                return true;
        }

        if (counts[first] >= 3) {
            counts[first] -= 3;
            final boolean valid = HandAnalysis.hasSetsAndPair(counts, first, needPair);
            counts[first] += 3;
            if (valid)
                return true;
        }

        if (HandAnalysis.TILE_TYPES[first].rank() <= 7 && counts[first + 1] > 0 && counts[first + 2] > 0) {
            counts[first]--;
            counts[first + 1]--;
            counts[first + 2]--;
            final boolean valid = HandAnalysis.hasSetsAndPair(counts, first, needPair);
            counts[first]++;
            counts[first + 1]++;
            counts[first + 2]++;
            return valid;
        }
        return false;
    }
}
