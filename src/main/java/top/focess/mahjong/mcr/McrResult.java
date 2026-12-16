package top.focess.mahjong.mcr;

import top.focess.mahjong.scoring.ScoreLedger;
import top.focess.mahjong.scoring.StandardPayment;

import java.util.List;
import java.util.OptionalInt;

/** Four-seat duplicate competition settlement. A draw has no winner or discarder. */
public record McrResult(OptionalInt winner, OptionalInt discarder, boolean robbedKong,
                        List<McrFan> breakdown, List<Integer> scores) {

    public McrResult {
        breakdown = List.copyOf(breakdown);
        scores = List.copyOf(scores);
    }

    public int fan() {
        return McrFan.total(this.breakdown);
    }

    static McrResult draw() {
        return new McrResult(OptionalInt.empty(), OptionalInt.empty(), false, List.of(), List.of(0, 0, 0, 0));
    }

    static McrResult win(final long revision, final int winner, final int source, final boolean robbed,
                         final List<McrFan> breakdown) {
        final int fan = McrFan.total(breakdown);
        final boolean selfDraw = winner == source;
        final StandardPayment reason = selfDraw ? StandardPayment.SELF_DRAW_WIN
                : robbed ? StandardPayment.ROBBING_KONG_WIN : StandardPayment.DISCARD_WIN;
        final ScoreLedger ledger = new ScoreLedger(4);
        for (int seat = 0; seat < 4; seat++)
            if (seat != winner)
                ledger.pay(revision, seat, winner, selfDraw || seat == source ? 8 + fan : 8, reason);
        return new McrResult(OptionalInt.of(winner), selfDraw ? OptionalInt.empty() : OptionalInt.of(source),
                robbed, breakdown, ledger.scores());
    }
}
