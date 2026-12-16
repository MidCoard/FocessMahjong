package top.focess.mahjong.hand;

import top.focess.mahjong.round.event.DiscardEvent;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Owner-only concealed tiles, declared melds and discard history for one seat. */
public final class PlayerHand {

    private final List<Tile> hand = new ArrayList<>(14);
    private final List<DiscardEvent> discards = new ArrayList<>();
    private final List<Meld> melds = new ArrayList<>(4);

    /** Deals clockwise from the front, starting at the dealer, then takes the dealer's extra tile. */
    public static List<PlayerHand> deal(final Deque<Tile> wall, final int seats, final int dealer) {
        Objects.checkIndex(dealer, seats);
        if (wall.size() < 13L * seats + 1)
            throw new IllegalArgumentException("Not enough tiles for the opening deal");
        final List<PlayerHand> hands = new ArrayList<>(seats);
        for (int seat = 0; seat < seats; seat++)
            hands.add(new PlayerHand());
        for (int tile = 0; tile < 13; tile++)
            for (int offset = 0; offset < seats; offset++)
                hands.get((dealer + offset) % seats).draw(wall.removeFirst());
        hands.get(dealer).draw(wall.removeFirst());
        return List.copyOf(hands);
    }

    /** Public count without copying or exposing the concealed tiles. */
    public int handSize() {
        return this.hand.size();
    }

    public List<Tile> concealed() {
        return List.copyOf(this.hand);
    }

    public List<DiscardEvent> discards() {
        return List.copyOf(this.discards);
    }

    public List<Meld> melds() {
        return List.copyOf(this.melds);
    }

    public List<Tile> sortedHand() {
        return this.hand.stream().sorted().toList();
    }

    public void draw(final Tile tile) {
        this.hand.add(tile);
    }

    /**
     * Replaces the selected copies with the incoming tiles in one seat update.
     */
    public void exchangeTiles(final List<Tile> sent, final List<Tile> received) {
        if (sent.size() != received.size())
            throw new IllegalArgumentException("Exchange must preserve the hand size");
        final List<Tile> exchanged = new ArrayList<>(this.hand);
        for (final Tile tile : sent)
            if (!exchanged.remove(tile))
                throw new IllegalStateException("The seat does not hold " + tile);
        exchanged.addAll(received);
        this.hand.clear();
        this.hand.addAll(exchanged);
    }

    public int copiesInHand(final Tile tile) {
        return Collections.frequency(this.hand, tile);
    }

    /** Number of suits represented across both concealed tiles and declared sets. */
    public int suitCount() {
        final Set<Suit> suits = EnumSet.noneOf(Suit.class);
        for (final Tile tile : this.hand)
            suits.add(tile.suit());
        for (final Meld meld : this.melds)
            suits.add(meld.tile().suit());
        return suits.size();
    }

    public boolean hasDeclaredMelds() {
        return !this.melds.isEmpty();
    }

    public boolean hasPung(final Tile tile) {
        return this.melds.contains(new Meld(MeldType.PUNG, tile));
    }

    public void discard(final Tile tile, final long revision) {
        this.removeTile(tile);
        this.discards.add(new DiscardEvent(revision, tile));
    }

    public void loseRobbedTile(final Tile tile) {
        this.removeTile(tile);
    }

    public void upgradePung(final Tile tile) {
        final int pung = this.melds.indexOf(new Meld(MeldType.PUNG, tile));
        if (pung < 0)
            throw new IllegalStateException("The seat has no pung for " + tile);
        this.removeTile(tile);
        this.melds.set(pung, new Meld(MeldType.ADDED_KONG, tile));
    }

    /** The claimed tile comes from a discard. Both other faces must be held. */
    public boolean canChow(final Tile first, final Tile offered) {
        final List<Tile> sequence = new Meld(MeldType.CHOW, first).tiles();
        return sequence.contains(offered) && sequence.stream().allMatch(tile -> tile == offered || this.hand.contains(tile));
    }

    public void chow(final Tile first, final Tile offered) {
        if (!this.canChow(first, offered))
            throw new IllegalStateException("Cannot complete the selected chow");
        final Meld meld = new Meld(MeldType.CHOW, first);
        for (final Tile tile : meld.tiles())
            if (tile != offered)
                this.removeTile(tile);
        this.melds.add(meld);
    }

    public void formMeld(final Tile tile, final MeldType type) {
        final int fromHand = switch (type) {
            case CHOW -> throw new IllegalArgumentException("Use chow for a sequence");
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

    private void removeTile(final Tile tile) {
        if (!this.hand.remove(tile))
            throw new IllegalStateException("The seat does not hold " + tile);
    }
}
