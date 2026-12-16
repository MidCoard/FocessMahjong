package top.focess.mahjong.scoring;

import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.round.RoundResult;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Settles ordinary wins and kongs in seat order. A winner leaves the pool of active payers. */
public class RoundSettlement {

    protected final ScoreLedger ledger;
    private final KongRates rates;
    private final int seats;
    private final List<Integer> winners = new ArrayList<>();
    private int nextDealer;

    public RoundSettlement(final int seats, final int dealer, final KongRates rates) {
        this.ledger = new ScoreLedger(seats);
        this.rates = rates;
        this.seats = seats;
        this.nextDealer = dealer;
    }

    public final boolean isActive(final int seat) {
        return !this.winners.contains(seat);
    }

    public final int activeCount() {
        return this.seats - this.winners.size();
    }

    public final int score(final int seat) {
        return this.ledger.score(seat);
    }

    public final List<PointTransfer> transfers() {
        return this.ledger.transfers();
    }

    /** Called only after the meld is final. An interrupted upgrade earns no payment. */
    public void settleMeld(final long revision, final int seat, final int source, final MeldType type) {
        switch (type) {
            case CONCEALED_KONG -> this.collect(revision, seat, this.rates.concealed(), StandardPayment.CONCEALED_KONG);
            case ADDED_KONG -> this.collect(revision, seat, this.rates.added(), StandardPayment.ADDED_KONG);
            case DISCARD_KONG -> {
                if (this.rates.discard() > 0)
                    this.pay(revision, source, seat, this.rates.discard(), StandardPayment.DISCARD_KONG);
            }
            case CHOW, PUNG -> {
                // Neither claim earns a kong payment.
            }
        }
    }

    /** The first win determines the dealer. A shared first win assigns the deal to the source. */
    public final void settleWin(final long revision, final int winner, final Optional<ResolvedClaim> claim, final int points) {
        if (this.winners.isEmpty())
            this.nextDealer = claim.filter(value -> value.recipients().size() > 1)
                    .map(value -> value.offer().source()).orElse(winner);
        if (claim.isEmpty()) {
            this.collect(revision, winner, points, StandardPayment.SELF_DRAW_WIN);
        } else {
            final ResolvedClaim resolved = claim.orElseThrow();
            final StandardPayment reason = resolved.offer().kind() == OfferKind.ADDED_KONG
                    ? StandardPayment.ROBBING_KONG_WIN : StandardPayment.DISCARD_WIN;
            this.pay(revision, resolved.offer().source(), winner, points, reason);
        }
        this.winners.add(winner);
    }

    private void collect(final long revision, final int recipient, final int points, final StandardPayment reason) {
        if (points == 0)
            return;
        for (int seat = 0; seat < this.seats; seat++)
            if (seat != recipient && this.isActive(seat))
                this.pay(revision, seat, recipient, points, reason);
    }

    private void pay(final long revision, final int payer, final int recipient, final int points,
                     final StandardPayment reason) {
        final PointTransfer transfer = this.ledger.pay(revision, payer, recipient, points, reason);
        if (reason.isKong())
            this.onKongPayment(transfer);
    }

    /** Families that refund or redistribute kong income can retain the original ledger entries. */
    protected void onKongPayment(final PointTransfer transfer) {
        // Ordinary kong payments are final.
    }

    public final RoundResult result() {
        return new RoundResult(this.ledger.scores(), this.winners, this.nextDealer);
    }
}
