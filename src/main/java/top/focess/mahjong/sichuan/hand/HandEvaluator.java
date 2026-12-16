package top.focess.mahjong.sichuan.hand;

import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Evaluates winning shapes and their intrinsic point value.
 */
public final class HandEvaluator {

    private static final Tile[] TILE_TYPES = Tile.values();

    private HandEvaluator() {
    }

    /**
     * Returns the distinct tiles allowed by the missing-suit discard rule, in tile order.
     * A full round can still require a different action, such as a mandatory win.
     */
    public static Set<Tile> discardableTiles(final List<Tile> hand, final Suit missingSuit) {
        Objects.requireNonNull(missingSuit, "missingSuit");
        final Set<Tile> choices = EnumSet.noneOf(Tile.class);
        choices.addAll(hand);
        if (choices.stream().anyMatch(tile -> tile.suit() == missingSuit))
            choices.removeIf(tile -> tile.suit() != missingSuit);
        return Collections.unmodifiableSet(choices);
    }

    /**
     * Evaluates a complete concealed hand with its declared melds and missing suit.
     * The concealed tiles must include the winning tile. Returns empty for an invalid hand.
     */
    public static Optional<HandScore> evaluate(final List<Tile> hand, final List<Meld> melds, final Suit missingSuit) {
        return HandEvaluator.evaluate(hand, melds, Objects.requireNonNull(missingSuit, "missingSuit"), null);
    }

    /**
     * Lists tile types that complete a one-away hand and their intrinsic scores, in tile order.
     * Pass only the seat's own tiles and melds. Table visibility does not affect these shape waits.
     */
    public static Map<Tile, HandScore> waits(final List<Tile> hand, final List<Meld> melds, final Suit missingSuit) {
        Objects.requireNonNull(missingSuit, "missingSuit");
        final Map<Tile, HandScore> waits = new EnumMap<>(Tile.class);
        for (final Tile tile : HandEvaluator.TILE_TYPES)
            HandEvaluator.evaluate(hand, melds, missingSuit, tile).ifPresent(score -> waits.put(tile, score));
        return Collections.unmodifiableMap(waits);
    }

    /**
     * Evaluates a concealed hand completed by a tile offered by another seat.
     */
    public static Optional<HandScore> evaluateClaim(final List<Tile> hand, final List<Meld> melds,
                                                    final Suit missingSuit, final Tile offeredTile) {
        return HandEvaluator.evaluate(hand, melds, Objects.requireNonNull(missingSuit, "missingSuit"),
                Objects.requireNonNull(offeredTile, "offeredTile"));
    }

    /**
     * Evaluates a complete hand with an optional tile offered by another seat.
     */
    private static Optional<HandScore> evaluate(final List<Tile> hand, final List<Meld> melds, final Suit missingSuit,
                                                final @Nullable Tile offeredTile) {
        if (hand.size() + 3 * melds.size() + (offeredTile == null ? 0 : 1) != 14)
            return Optional.empty();

        final int[] counts = new int[HandEvaluator.TILE_TYPES.length];
        for (final Tile tile : hand)
            counts[tile.ordinal()]++;
        if (offeredTile != null)
            counts[offeredTile.ordinal()]++;

        final @Nullable WinningShape shape = HandEvaluator.winningShape(counts, melds.size());
        if (shape == null)
            return Optional.empty();

        for (final Meld meld : melds)
            counts[meld.tile().ordinal()] += meld.type().size();

        @Nullable Suit firstSuit = null;
        boolean pureSuit = true;
        int roots = 0;
        for (final Tile tile : HandEvaluator.TILE_TYPES) {
            final int count = counts[tile.ordinal()];
            if (count == 0)
                continue;
            if (tile.suit() == missingSuit || count > 4)
                return Optional.empty();
            if (firstSuit == null)
                firstSuit = tile.suit();
            else if (tile.suit() != firstSuit)
                pureSuit = false;
            if (count == 4)
                roots++;
        }
        return Optional.of(new HandScore(shape, pureSuit, roots));
    }

    /**
     * Chooses the highest applicable base value before suit and situational bonuses.
     */
    private static @Nullable WinningShape winningShape(final int[] counts, final int meldCount) {
        boolean sevenPairs = meldCount == 0;
        boolean allTriplets = true;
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
            return WinningShape.SEVEN_PAIRS;
        if (meldCount == 4 && pairs == 1)
            return WinningShape.SINGLE_WAIT_WITH_FOUR_MELDS;
        if (allTriplets && pairs == 1)
            return WinningShape.ALL_TRIPLETS;
        return HandEvaluator.hasSetsAndPair(counts, 0, true) ? WinningShape.STANDARD : null;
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
            final boolean valid = HandEvaluator.hasSetsAndPair(counts, first, false);
            counts[first] += 2;
            if (valid)
                return true;
        }

        if (counts[first] >= 3) {
            counts[first] -= 3;
            final boolean valid = HandEvaluator.hasSetsAndPair(counts, first, needPair);
            counts[first] += 3;
            if (valid)
                return true;
        }

        if (HandEvaluator.TILE_TYPES[first].rank() <= 7 && counts[first + 1] > 0 && counts[first + 2] > 0) {
            counts[first]--;
            counts[first + 1]--;
            counts[first + 2]--;
            final boolean valid = HandEvaluator.hasSetsAndPair(counts, first, needPair);
            counts[first]++;
            counts[first + 1]++;
            counts[first + 2]++;
            return valid;
        }
        return false;
    }
}
