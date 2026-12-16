package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.event.DiscardEvent;
import top.focess.mahjong.sichuan.hand.HandEvaluator;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.hand.Meld;
import top.focess.mahjong.sichuan.hand.MeldType;
import top.focess.mahjong.sichuan.view.SeatView;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Owns one seat's concealed tiles, melds, declarations, discard history, and win restrictions.
 */
final class RoundSeat {

    private final List<Tile> hand = new ArrayList<>(14);
    private final List<DiscardEvent> discards = new ArrayList<>();
    private final List<Meld> melds = new ArrayList<>(4);
    private @Nullable Suit missingSuit;
    private int passedWinValue;
    private boolean won;

    List<Tile> sortedHand() {
        return this.hand.stream().sorted().toList();
    }

    SeatView view(final boolean revealDeclaration, final int score) {
        final Optional<Suit> declaration = revealDeclaration ? Optional.of(this.declaredSuit()) : Optional.empty();
        return new SeatView(this.hand.size(), this.discards, this.melds, declaration, score, this.won);
    }

    void draw(final Tile tile) {
        this.hand.add(tile);
        this.passedWinValue = 0;
    }

    /**
     * Replaces the selected copies with the incoming tiles in one seat update.
     */
    void exchangeTiles(final List<Tile> sent, final List<Tile> received) {
        final List<Tile> exchanged = new ArrayList<>(this.hand);
        for (final Tile tile : sent)
            if (!exchanged.remove(tile))
                throw new IllegalStateException("The seat does not hold " + tile);
        exchanged.addAll(received);
        this.hand.clear();
        this.hand.addAll(exchanged);
    }

    void declareMissingSuit(final Suit suit) {
        this.missingSuit = suit;
    }

    private Suit declaredSuit() {
        return Objects.requireNonNull(this.missingSuit, "Missing suit has not been declared");
    }

    boolean isMissingSuit(final Tile tile) {
        return this.missingSuit == tile.suit();
    }

    Set<Tile> discardableTiles() {
        return HandEvaluator.discardableTiles(this.hand, this.declaredSuit());
    }

    int copiesInHand(final Tile tile) {
        return Collections.frequency(this.hand, tile);
    }

    boolean hasDeclaredMelds() {
        return !this.melds.isEmpty();
    }

    boolean hasPung(final Tile tile) {
        return this.melds.contains(new Meld(MeldType.PUNG, tile));
    }

    void discard(final Tile tile, final long revision) {
        this.removeTile(tile);
        this.discards.add(new DiscardEvent(revision, tile));
    }

    void loseRobbedTile(final Tile tile) {
        this.removeTile(tile);
    }

    void upgradePung(final Tile tile) {
        final int pung = this.melds.indexOf(new Meld(MeldType.PUNG, tile));
        if (pung < 0)
            throw new IllegalStateException("The seat has no pung for " + tile);
        this.removeTile(tile);
        this.melds.set(pung, new Meld(MeldType.ADDED_KONG, tile));
    }

    void formMeld(final Tile tile, final MeldType type) {
        final int fromHand = switch (type) {
            case PUNG -> 2;
            case DISCARD_KONG -> 3;
            case CONCEALED_KONG -> 4;
            case ADDED_KONG -> throw new IllegalArgumentException("Use upgradePung for an added kong");
        };
        if (this.copiesInHand(tile) < fromHand)
            throw new IllegalStateException("The seat cannot form " + type + " with " + tile);
        for (int copy = 0; copy < fromHand; copy++)
            this.hand.remove(tile);
        this.melds.add(new Meld(type, tile));
    }

    Optional<HandScore> selfDrawnHand() {
        return HandEvaluator.evaluate(this.hand, this.melds, this.declaredSuit());
    }

    Optional<HandScore> handWithOffer(final Tile tile) {
        return HandEvaluator.evaluateClaim(this.hand, this.melds, this.declaredSuit(), tile);
    }

    int maximumWaitValue() {
        return HandEvaluator.waits(this.hand, this.melds, this.declaredSuit()).values().stream()
                .mapToInt(HandScore::points).max().orElse(0);
    }

    boolean hasThreeSuits() {
        final Set<Suit> suits = EnumSet.noneOf(Suit.class);
        for (final Tile tile : this.hand)
            suits.add(tile.suit());
        for (final Meld meld : this.melds)
            suits.add(meld.tile().suit());
        return suits.size() == Suit.values().length;
    }

    boolean canClaimWin(final int offeredValue) {
        return offeredValue > this.passedWinValue;
    }

    void passWin(final int offeredValue) {
        this.passedWinValue = Math.max(this.passedWinValue, offeredValue);
    }

    boolean hasWon() {
        return this.won;
    }

    void markWon() {
        this.won = true;
    }

    private void removeTile(final Tile tile) {
        if (!this.hand.remove(tile))
            throw new IllegalStateException("The seat does not hold " + tile);
    }
}
