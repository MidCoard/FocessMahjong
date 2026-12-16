package top.focess.mahjong.round;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * Retains an offer and the claims submitted in clockwise order.
 */
public final class ClaimWindow {

    private final TileOffer offer;
    private final long revision;
    private final List<Integer> winners = new ArrayList<>(3);
    private int claimant = -1;
    private Call best = Call.PASS;

    public ClaimWindow(final TileOffer offer, final long revision) {
        this.offer = offer;
        this.revision = revision;
    }

    public TileOffer offer() {
        return this.offer;
    }

    /** Lists the available calls, with a pass only when there is a choice to decline. */
    public List<Call> choices(final PlayerHand hand, final boolean canWin, final int remainingTiles,
                              final Set<ActionType> actions, final boolean nextSeat) {
        final List<Call> calls = new ArrayList<>();
        if (canWin && actions.contains(ActionType.WIN))
            calls.add(Call.WIN);
        if (this.offer.kind() == OfferKind.DISCARD && remainingTiles > 0) {
            final int count = hand.copiesInHand(this.offer.tile());
            if (count == 3 && actions.contains(ActionType.DISCARD_KONG))
                calls.add(Call.KONG);
            if (count >= 2 && actions.contains(ActionType.PUNG))
                calls.add(Call.PUNG);
            if (nextSeat && actions.contains(ActionType.CHOW))
                for (final Call chow : Call.CHOW_POSITIONS)
                    if (chow.chowStart(this.offer.tile()).filter(first -> hand.canChow(first, this.offer.tile())).isPresent())
                        calls.add(chow);
        }
        if (!calls.isEmpty() && actions.contains(ActionType.PASS))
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
        if (call == Call.WIN) {
            this.winners.add(seat);
            return;
        }
        if (ClaimWindow.priority(call) > ClaimWindow.priority(this.best)) {
            this.best = call;
            this.claimant = seat;
        }
    }

    private static int priority(final Call call) {
        return switch (call) {
            case WIN -> 4;
            case KONG -> 3;
            case PUNG -> 2;
            case CHOW_LOW, CHOW_MIDDLE, CHOW_HIGH -> 1;
            case PASS -> 0;
        };
    }

    /** Winning replies take precedence. Equal meld claims keep the first clockwise seat. */
    public Optional<ResolvedClaim> resolve(final long settlementRevision) {
        if (!this.winners.isEmpty())
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.WIN, this.winners));
        if (this.claimant < 0)
            return Optional.empty();
        return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, this.best, List.of(this.claimant)));
    }
}
