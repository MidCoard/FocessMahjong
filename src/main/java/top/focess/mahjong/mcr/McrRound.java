package top.focess.mahjong.mcr;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.tile.Tile;
import top.focess.mahjong.tile.TileFace;
import top.focess.mahjong.tile.TileSet;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Owner-side four-seat MCR replay with separate 34-tile walls. Each event accepts
 * four simultaneous replies. The owner must keep the private deal and draws hidden.
 */
public final class McrRound {

    public enum Event { DRAW, DISCARD, PUNG, CHOW, KONG, UPGRADE }

    private final List<TileFace> wall;
    private final int[] remaining = {34, 34, 34, 34};
    private final List<List<TileFace>> hands = new ArrayList<>();
    private final List<List<McrPack>> packs = new ArrayList<>();
    private final Map<TileFace, Integer> exposed = new HashMap<>();
    private final int wind;
    private final McrFanCalculator calculator;
    private final List<List<TileFace>> deal;
    private final List<List<McrFan>> breakdowns = new ArrayList<>(4);
    private final List<Set<McrMove>> choices = new ArrayList<>();
    private long revision;
    private int source;
    private Event event;
    private TileFace tile;
    private @Nullable Tile middle;
    private Optional<McrResult> result = Optional.empty();

    /** Deal 13 per seat, then let seat zero draw from its own remaining segment. */
    public McrRound(final List<TileFace> wall, final int wind, final McrFanCalculator calculator) {
        this.wall = List.copyOf(wall);
        TileSet.STANDARD.validateWall(this.wall);
        this.wind = Objects.checkIndex(wind, 4);
        this.calculator = calculator;
        for (int seat = 0; seat < 4; seat++) {
            final List<TileFace> hand = new ArrayList<>();
            for (int count = 0; count < 13; count++)
                hand.add(this.take(seat));
            this.hands.add(hand);
            this.packs.add(new ArrayList<>());
        }
        this.deal = this.hands.stream().map(List::copyOf).toList();
        this.event = Event.DRAW;
        this.tile = this.take(0);
        this.prepare(false);
    }

    public List<List<TileFace>> deal() {
        return this.deal;
    }

    /** Current private tiles of the requested seat, including a pending draw. */
    public List<TileFace> hand(final int seat) {
        return List.copyOf(this.hands.get(seat));
    }

    /** Owner view. Hide the face of a concealed kong from other players. */
    public List<McrPack> packs(final int seat) {
        return List.copyOf(this.packs.get(seat));
    }

    public int remaining(final int seat) {
        return this.remaining[seat];
    }

    public Event event() {
        return this.event;
    }

    public int source() {
        return this.source;
    }

    public TileFace tile() {
        return this.tile;
    }

    public Optional<Tile> chowMiddle() {
        return Optional.ofNullable(this.middle);
    }

    public Optional<McrResult> result() {
        return this.result;
    }

    /** Fan before the win threshold. -1 indicates a non-winning hand, -2 an inapplicable seat. */
    public int fan(final int seat) {
        Objects.checkIndex(seat, this.hands.size());
        if (this.result.isPresent() || !this.eligible(seat))
            return -2;
        final List<McrFan> items = this.breakdowns.get(seat);
        return items.isEmpty() ? -1 : McrFan.total(items);
    }

    private boolean eligible(final int seat) {
        return this.event != Event.KONG && ((this.event == Event.DRAW) == (seat == this.source));
    }

    public Set<McrMove> legalActions(final int seat) {
        Objects.checkIndex(seat, this.hands.size());
        return this.result.isPresent() ? Set.of() : this.choices.get(seat);
    }

    private TileFace take(final int seat) {
        return this.wall.get(seat * 34 + --this.remaining[seat]);
    }

    private void prepare(final boolean replacement) {
        this.choices.clear();
        this.breakdowns.clear();
        final boolean draw = this.event == Event.DRAW;
        final boolean last = this.remaining[(this.source + 1) % 4] == 0;
        for (int seat = 0; seat < 4; seat++) {
            if (!this.eligible(seat)) {
                this.breakdowns.add(List.of());
                continue;
            }
            final int shown = this.exposed.getOrDefault(this.tile, 0);
            final List<McrFan> items = this.calculator.evaluate(List.copyOf(this.packs.get(seat)),
                    List.copyOf(this.hands.get(seat)), this.tile, seat, this.wind, draw,
                    shown + (draw ? 1 : 0) == 4, replacement || this.event == Event.UPGRADE, last);
            this.breakdowns.add(List.copyOf(items));
        }
        if (draw)
            this.hands.get(this.source).add(this.tile);
        for (int seat = 0; seat < 4; seat++)
            this.choices.add(this.options(seat, last));
    }

    private Set<McrMove> options(final int seat, final boolean last) {
        final Set<McrMove> moves = new LinkedHashSet<>();
        if (this.fan(seat) >= 8)
            moves.add(McrMove.WIN);
        final List<TileFace> hand = this.hands.get(seat);
        if (this.event == Event.DRAW && seat == this.source) {
            for (final TileFace face : new LinkedHashSet<>(hand)) {
                moves.add(new McrMove(ActionType.DISCARD, null, face));
                if (last || this.remaining[seat] == 0)
                    continue;
                if (Collections.frequency(hand, face) == 4)
                    moves.add(new McrMove(ActionType.CONCEALED_KONG, face, null));
                if (this.packs.get(seat).stream().anyMatch(p -> p.type() == MeldType.PUNG && p.tile() == face))
                    moves.add(new McrMove(ActionType.pungUpgrade(face, this.tile), face, null));
            }
        } else {
            moves.add(McrMove.PASS);
            if (!last && seat != this.source && (this.event == Event.DISCARD || this.event == Event.PUNG
                    || this.event == Event.CHOW))
                this.claims(seat, hand, moves);
        }
        return Collections.unmodifiableSet(moves);
    }

    private void claims(final int seat, final List<TileFace> hand, final Set<McrMove> moves) {
        final int count = Collections.frequency(hand, this.tile);
        if (count == 3 && this.remaining[seat] > 0)
            moves.add(McrMove.KONG);
        if (count >= 2) {
            final List<TileFace> rest = new ArrayList<>(hand);
            rest.remove(this.tile);
            rest.remove(this.tile);
            for (final TileFace face : rest)
                moves.add(new McrMove(ActionType.PUNG, null, face));
        }
        if (seat != (this.source + 1) % 4 || !(this.tile instanceof Tile offered))
            return;
        for (final Call call : Call.CHOW_POSITIONS) {
            final Optional<Tile> first = call.chowStart(offered);
            if (first.isEmpty())
                continue;
            final List<Tile> run = new Meld(MeldType.CHOW, first.orElseThrow()).tiles();
            final List<TileFace> rest = new ArrayList<>(hand);
            rest.add(offered);
            if (rest.remove(run.get(0)) && rest.remove(run.get(1)) && rest.remove(run.get(2)))
                for (final TileFace face : rest)
                    moves.add(new McrMove(ActionType.CHOW, run.get(1), face));
        }
    }

    /** Validate every reply before resolving priority. The closest downstream winner takes the tile. */
    public void step(final List<McrMove> replies) {
        if (this.result.isPresent() || replies.size() != 4)
            throw new IllegalStateException("Expected four replies to a live event");
        for (int seat = 0; seat < 4; seat++)
            if (!this.choices.get(seat).contains(replies.get(seat)))
                throw new IllegalArgumentException("Illegal reply from seat " + seat);
        this.revision++;
        this.middle = null;
        int seat = this.source;
        for (int offset = 1; offset < 4; offset++) {
            final int next = (this.source + offset) % 4;
            if (replies.get(next).priority() > replies.get(seat).priority())
                seat = next;
        }
        final McrMove move = replies.get(seat);
        final List<TileFace> hand = this.hands.get(seat);
        final List<McrPack> sets = this.packs.get(seat);
        final int offer = Math.floorMod(seat - this.source, 4);
        switch (move.type()) {
            case WIN -> this.result = Optional.of(McrResult.win(this.revision, seat, this.source,
                    this.event == Event.UPGRADE, this.breakdowns.get(seat)));
            case PASS -> this.advance();
            case DISCARD -> this.discard(seat, move, Event.DISCARD);
            case CHOW -> {
                final Tile mid = (Tile) Objects.requireNonNull(move.tile());
                final Tile first = Call.CHOW_MIDDLE.chowStart(mid).orElseThrow();
                for (final Tile face : new Meld(MeldType.CHOW, first).tiles())
                    if (face != this.tile)
                        this.expose(hand, face);
                sets.add(new McrPack(MeldType.CHOW, mid, ((Tile) this.tile).rank() - mid.rank() + 2));
                this.middle = mid;
                this.discard(seat, move, Event.CHOW);
            }
            case PUNG -> {
                this.expose(hand, this.tile);
                this.expose(hand, this.tile);
                sets.add(new McrPack(MeldType.PUNG, this.tile, offer));
                this.discard(seat, move, Event.PUNG);
            }
            case DISCARD_KONG, CONCEALED_KONG -> {
                if (move.type() == ActionType.DISCARD_KONG) {
                    for (int i = 0; i < 3; i++)
                        this.expose(hand, this.tile);
                    sets.add(new McrPack(MeldType.DISCARD_KONG, this.tile, offer));
                } else {
                    this.tile = Objects.requireNonNull(move.tile());
                    hand.removeIf(face -> face == this.tile);
                    sets.add(new McrPack(MeldType.CONCEALED_KONG, this.tile, 0));
                }
                this.source = seat;
                this.event = Event.KONG;
                this.prepare(false);
            }
            case ADDED_KONG, DELAYED_KONG -> {
                this.tile = Objects.requireNonNull(move.tile());
                this.expose(hand, this.tile);
                this.event = Event.UPGRADE;
                this.prepare(false);
            }
            default -> throw new IllegalStateException("Unexpected action " + move);
        }
    }

    private void expose(final List<TileFace> hand, final TileFace face) {
        if (!hand.remove(face))
            throw new IllegalStateException("Missing tile " + face);
        this.exposed.merge(face, 1, Integer::sum);
    }

    private void discard(final int seat, final McrMove move, final Event event) {
        this.tile = Objects.requireNonNull(move.discard());
        this.expose(this.hands.get(seat), this.tile);
        this.source = seat;
        this.event = event;
        this.prepare(false);
    }

    private void advance() {
        if (this.event == Event.UPGRADE) {
            final List<McrPack> sets = this.packs.get(this.source);
            sets.replaceAll(pack -> pack.type() == MeldType.PUNG && pack.tile() == this.tile
                    ? new McrPack(MeldType.ADDED_KONG, this.tile, pack.offer()) : pack);
        }
        final boolean replacement = this.event == Event.KONG || this.event == Event.UPGRADE;
        if (!replacement)
            this.source = (this.source + 1) % 4;
        if (this.remaining[this.source] == 0) {
            this.result = Optional.of(McrResult.draw());
            return;
        }
        this.tile = this.take(this.source);
        this.event = Event.DRAW;
        this.prepare(replacement);
    }
}
