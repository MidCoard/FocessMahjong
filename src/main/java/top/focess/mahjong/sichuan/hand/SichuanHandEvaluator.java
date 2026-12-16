package top.focess.mahjong.sichuan.hand;

import top.focess.mahjong.hand.HandAnalysis;
import top.focess.mahjong.hand.HandEvaluator;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Applies one seat's missing-suit declaration and Sichuan hand values. */
public final class SichuanHandEvaluator extends HandEvaluator<HandScore> {

    private final Suit missingSuit;

    public SichuanHandEvaluator(final Suit missingSuit) {
        this.missingSuit = Objects.requireNonNull(missingSuit, "missingSuit");
    }

    public Suit missingSuit() {
        return this.missingSuit;
    }

    /** Tiles in the declared suit must be discarded first. A round may still require a win. */
    public Set<Tile> discardableTiles(final List<Tile> hand) {
        final Set<Tile> choices = EnumSet.noneOf(Tile.class);
        choices.addAll(hand);
        if (choices.stream().anyMatch(tile -> tile.suit() == this.missingSuit))
            choices.removeIf(tile -> tile.suit() != this.missingSuit);
        return Collections.unmodifiableSet(choices);
    }

    @Override
    protected Optional<HandScore> score(final HandAnalysis hand) {
        if (hand.containsSuit(this.missingSuit))
            return Optional.empty();

        return hand.pattern().map(pattern -> {
            final WinningShape shape = switch (pattern.shape()) {
                case STANDARD -> WinningShape.STANDARD;
                case SEVEN_PAIRS -> WinningShape.SEVEN_PAIRS;
                case ALL_TRIPLETS -> hand.melds().size() == 4
                        ? WinningShape.SINGLE_WAIT_WITH_FOUR_MELDS : WinningShape.ALL_TRIPLETS;
            };
            return new HandScore(shape, pattern.pureSuit(), pattern.roots());
        });
    }
}
