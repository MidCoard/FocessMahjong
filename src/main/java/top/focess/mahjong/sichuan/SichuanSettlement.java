package top.focess.mahjong.sichuan;

import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.scoring.KongRates;
import top.focess.mahjong.scoring.PointTransfer;
import top.focess.mahjong.scoring.RoundSettlement;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.hand.SichuanHandEvaluator;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.SichuanPayment;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.sichuan.scoring.WallStatus;
import top.focess.mahjong.tile.Suit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Tracks kong income eligible for transfer on a discard or refund at wall exhaustion. */
final class SichuanSettlement extends RoundSettlement {

    private static final int FLOWER_PIG_POINTS = 16;

    private final boolean trackKongIncome;
    private final List<PointTransfer> retainedKongPayments = new ArrayList<>();
    private int kongSequenceStart = -1;

    SichuanSettlement(final SichuanSetup setup) {
        super(setup.playerCount(), setup.dealer(), new KongRates(2, 1, 2));
        this.trackKongIncome = setup.rules().hasExtendedSettlements();
    }

    @Override
    public void settleMeld(final long revision, final int seat, final int source, final MeldType type) {
        if (seat != source)
            this.endKongSequence();
        super.settleMeld(revision, seat, source, type);
    }

    @Override
    protected void onKongPayment(final PointTransfer transfer) {
        if (!this.trackKongIncome)
            return;
        if (this.kongSequenceStart < 0)
            this.kongSequenceStart = this.retainedKongPayments.size();
        this.retainedKongPayments.add(transfer);
    }

    void endKongSequence() {
        this.kongSequenceStart = -1;
    }

    /**
     * Passes the current turn's kong income to its discard winners and removes it from potential refunds.
     */
    void transferKongIncome(final long revision, final int source, final List<Integer> winners) {
        if (this.kongSequenceStart < 0)
            return;

        final List<PointTransfer> sequence = this.retainedKongPayments.subList(this.kongSequenceStart,
                this.retainedKongPayments.size());
        final int income = sequence.stream().mapToInt(PointTransfer::points).sum();
        sequence.clear();
        this.endKongSequence();
        final int share = Math.ceilDiv(income, winners.size());
        for (final int winner : winners)
            this.ledger.pay(revision, source, winner, share, SichuanPayment.KONG_DISCARD_TRANSFER);
    }

    /**
     * Returns retained kong payments received by seats that failed the wall check.
     */
    private void refundKongs(final long revision, final List<WallCheck> checks) {
        for (final PointTransfer payment : this.retainedKongPayments) {
            final WallStatus status = checks.get(payment.recipient()).status();
            if (status == WallStatus.THREE_SUITS || status == WallStatus.NOT_READY)
                this.ledger.pay(revision, payment.recipient(), payment.payer(), payment.points(), SichuanPayment.KONG_REFUND);
        }
    }

    /** Classify all seats before applying readiness payments and refunding retained kong income. */
    List<WallCheck> settleWall(final long revision, final List<PlayerHand> hands,
                               final IntFunction<SichuanHandEvaluator> evaluators, final SichuanRules rules) {
        final List<WallCheck> checks = new ArrayList<>(hands.size());
        for (int index = 0; index < hands.size(); index++) {
            final PlayerHand hand = hands.get(index);
            if (!this.isActive(index))
                checks.add(new WallCheck(index, WallStatus.ALREADY_WON, 0));
            else if (hand.suitCount() == Suit.values().length)
                checks.add(new WallCheck(index, WallStatus.THREE_SUITS, 0));
            else {
                final int maxPoints = rules.cap(evaluators.apply(index).waits(hand.concealed(), hand.melds())
                        .values().stream().mapToInt(HandScore::points).max().orElse(0));
                checks.add(new WallCheck(index, maxPoints == 0 ? WallStatus.NOT_READY : WallStatus.READY, maxPoints));
            }
        }

        for (final WallCheck payer : checks) {
            for (final WallCheck recipient : checks) {
                if (payer.status() == WallStatus.THREE_SUITS
                        && (recipient.status() == WallStatus.READY || recipient.status() == WallStatus.NOT_READY))
                    this.ledger.pay(revision, payer.seat(), recipient.seat(), SichuanSettlement.FLOWER_PIG_POINTS,
                            SichuanPayment.FLOWER_PIG);
                if (payer.status() == WallStatus.NOT_READY && recipient.status() == WallStatus.READY)
                    this.ledger.pay(revision, payer.seat(), recipient.seat(), recipient.maximumDiscardPoints(),
                            SichuanPayment.READY_HAND);
            }
        }

        this.refundKongs(revision, checks);
        return List.copyOf(checks);
    }
}
