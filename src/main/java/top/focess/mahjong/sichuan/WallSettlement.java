package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.TransferReason;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.sichuan.scoring.WallStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Settles the Chengdu profile's payments after the wall is exhausted.
 */
final class WallSettlement {

    private static final int FLOWER_PIG_POINTS = 16;

    private WallSettlement() {
    }

    /**
     * Classifies all seats before applying readiness payments and refunding retained kong income.
     */
    static List<WallCheck> settle(final List<RoundSeat> seats, final SichuanRules rules,
                                  final RoundPayments payments, final long revision) {
        final List<WallCheck> checks = new ArrayList<>(seats.size());
        for (int index = 0; index < seats.size(); index++) {
            final RoundSeat seat = seats.get(index);
            if (seat.hasWon())
                checks.add(new WallCheck(index, WallStatus.ALREADY_WON, 0));
            else if (seat.hasThreeSuits())
                checks.add(new WallCheck(index, WallStatus.THREE_SUITS, 0));
            else {
                final int maxPoints = rules.cap(seat.maximumWaitValue());
                checks.add(new WallCheck(index, maxPoints == 0 ? WallStatus.NOT_READY : WallStatus.READY, maxPoints));
            }
        }

        for (final WallCheck payer : checks) {
            for (final WallCheck recipient : checks) {
                if (payer.status() == WallStatus.THREE_SUITS
                        && (recipient.status() == WallStatus.READY || recipient.status() == WallStatus.NOT_READY))
                    payments.pay(revision, payer.seat(), recipient.seat(), WallSettlement.FLOWER_PIG_POINTS,
                            TransferReason.FLOWER_PIG);
                if (payer.status() == WallStatus.NOT_READY && recipient.status() == WallStatus.READY)
                    payments.pay(revision, payer.seat(), recipient.seat(), recipient.maximumDiscardPoints(),
                            TransferReason.READY_HAND);
            }
        }

        payments.refundKongs(revision, checks);
        return List.copyOf(checks);
    }
}
