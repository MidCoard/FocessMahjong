package top.focess.mahjong.round;

import top.focess.mahjong.action.Call;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntPredicate;

/**
 * Retains an offer and the claims submitted in clockwise order.
 */
public final class ClaimWindow {

    private final TileOffer offer;
    private final long revision;
    private final List<Integer> winners = new ArrayList<>(3);
    private int kong = -1;
    private int pung = -1;

    public ClaimWindow(final TileOffer offer, final long revision) {
        this.offer = offer;
        this.revision = revision;
    }

    public TileOffer offer() {
        return this.offer;
    }

    /** Lists the available calls, with a pass only when there is a choice to decline. */
    public List<Call> choices(final PlayerHand hand, final boolean canWin, final int remainingTiles) {
        final List<Call> calls = new ArrayList<>();
        if (canWin)
            calls.add(Call.WIN);
        if (this.offer.kind() == OfferKind.DISCARD && remainingTiles > 0) {
            final int count = hand.copiesInHand(this.offer.tile());
            if (count == 3)
                calls.add(Call.KONG);
            if (count >= 2)
                calls.add(Call.PUNG);
        }
        if (!calls.isEmpty())
            calls.add(Call.PASS);
        return List.copyOf(calls);
    }

    /** Finds the next eligible seat before reaching the source again. */
    public OptionalInt nextResponder(final int previous, final int seats, final IntPredicate eligible) {
        for (int offset = 1; offset < seats; offset++) {
            final int seat = (previous + offset) % seats;
            if (seat == this.offer.source())
                break;
            if (eligible.test(seat))
                return OptionalInt.of(seat);
        }
        return OptionalInt.empty();
    }

    public void record(final int seat, final Call call) {
        switch (call) {
            case WIN -> this.winners.add(seat);
            case KONG -> {
                if (this.kong < 0)
                    this.kong = seat;
            }
            case PUNG -> {
                if (this.pung < 0)
                    this.pung = seat;
            }
            case PASS -> {
                // Only claims participate in resolution.
            }
        }
    }

    /**
     * Chooses all winners, the first kong, or the first pung, in that priority order.
     */
    public Optional<ResolvedClaim> resolve(final long settlementRevision) {
        if (!this.winners.isEmpty())
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.WIN, this.winners));
        if (this.kong >= 0)
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.KONG, List.of(this.kong)));
        if (this.pung >= 0)
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.PUNG, List.of(this.pung)));
        return Optional.empty();
    }
}
