package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.scoring.PointTransfer;
import top.focess.mahjong.sichuan.scoring.TransferReason;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.sichuan.scoring.WallStatus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Owns round balances and point transfers, including retained kong income.
 */
final class RoundPayments {

    private final int[] scores;
    private final boolean trackKongIncome;
    private final List<PointTransfer> transfers = new ArrayList<>();
    private final List<PointTransfer> retainedKongPayments = new ArrayList<>();
    private int kongSequenceStart = -1;

    RoundPayments(final int seatCount, final boolean trackKongIncome) {
        this.scores = new int[seatCount];
        this.trackKongIncome = trackKongIncome;
    }

    int score(final int seat) {
        return this.scores[seat];
    }

    List<Integer> scores() {
        return Arrays.stream(this.scores).boxed().toList();
    }

    List<PointTransfer> transfers() {
        return List.copyOf(this.transfers);
    }

    void pay(final long revision, final int payer, final int recipient, final int points, final TransferReason reason) {
        this.scores[payer] -= points;
        this.scores[recipient] += points;
        final PointTransfer transfer = new PointTransfer(revision, payer, recipient, points, reason);
        this.transfers.add(transfer);
        if (this.trackKongIncome && RoundPayments.isOriginalKongPayment(reason)) {
            if (this.kongSequenceStart < 0)
                this.kongSequenceStart = this.retainedKongPayments.size();
            this.retainedKongPayments.add(transfer);
        }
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
            this.pay(revision, source, winner, share, TransferReason.KONG_DISCARD_TRANSFER);
    }

    /**
     * Returns retained kong payments received by seats that failed the wall check.
     */
    void refundKongs(final long revision, final List<WallCheck> checks) {
        for (final PointTransfer payment : this.retainedKongPayments) {
            final WallStatus status = checks.get(payment.recipient()).status();
            if (status == WallStatus.THREE_SUITS || status == WallStatus.NOT_READY)
                this.pay(revision, payment.recipient(), payment.payer(), payment.points(), TransferReason.KONG_REFUND);
        }
    }

    private static boolean isOriginalKongPayment(final TransferReason reason) {
        return switch (reason) {
            case CONCEALED_KONG, ADDED_KONG, DISCARD_KONG -> true;
            default -> false;
        };
    }
}
