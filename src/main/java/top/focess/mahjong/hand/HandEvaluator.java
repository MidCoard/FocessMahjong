package top.focess.mahjong.hand;

import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Evaluates numbered hands with declared pungs and kongs. Families supply their own intrinsic
 * score and may impose extra conditions on wins from another seat.
 *
 * @param <S> the family's intrinsic score or winning pattern
 */
public abstract class HandEvaluator<S> {

    private static final Tile[] TILE_TYPES = Tile.values();

    /** Scores a complete hand whose concealed tiles already include the winning tile. */
    public final Optional<S> evaluate(final List<Tile> hand, final List<Meld> melds) {
        return this.evaluateCandidate(hand, melds, null);
    }

    /** Scores a discard or robbed kong only if the family permits claiming that tile. */
    public final Optional<S> evaluateClaim(final List<Tile> hand, final List<Meld> melds, final Tile offeredTile) {
        Objects.requireNonNull(offeredTile, "offeredTile");
        return HandAnalysis.analyze(hand, melds, offeredTile).flatMap(candidate ->
                this.score(candidate).filter(score -> this.canClaim(score, candidate, offeredTile)));
    }

    /** Lists self-draw completions in tile order, independent of table visibility and claim restrictions. */
    public final Map<Tile, S> waits(final List<Tile> hand, final List<Meld> melds) {
        final Map<Tile, S> waits = new EnumMap<>(Tile.class);
        for (final Tile tile : HandEvaluator.TILE_TYPES)
            this.evaluateCandidate(hand, melds, tile).ifPresent(score -> waits.put(tile, score));
        return Collections.unmodifiableMap(waits);
    }

    /** Checks for at least one self-draw completion without computing the full wait map. */
    public final boolean isReady(final List<Tile> hand, final List<Meld> melds) {
        for (final Tile tile : HandEvaluator.TILE_TYPES)
            if (this.evaluateCandidate(hand, melds, tile).isPresent())
                return true;
        return false;
    }

    private Optional<S> evaluateCandidate(final List<Tile> hand, final List<Meld> melds, final @Nullable Tile tile) {
        return HandAnalysis.analyze(hand, melds, tile).flatMap(this::score);
    }

    /**
     * Apply family restrictions and score a valid candidate. Use {@link HandAnalysis#pattern()}
     * for common shapes or inspect the tile counts for additional shapes. Empty means no win.
     */
    protected abstract Optional<S> score(HandAnalysis hand);

    /** Applies only to an actual offer, after the intrinsic score has been determined. */
    protected boolean canClaim(final S score, final HandAnalysis hand, final Tile offeredTile) {
        return true;
    }
}
