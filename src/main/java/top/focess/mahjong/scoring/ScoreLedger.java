package top.focess.mahjong.scoring;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Keeps one balanced score vector and a chronological transfer history with rule-specific reasons. */
public final class ScoreLedger {

    private final int[] scores;
    private final List<PointTransfer> transfers = new ArrayList<>();

    public ScoreLedger(final int seats) {
        this.scores = new int[seats];
    }

    /** Applies one positive transfer only after validating both sides. */
    public PointTransfer pay(final long revision, final int payer, final int recipient, final int points,
                             final PaymentReason reason) {
        if (points <= 0 || payer == recipient)
            throw new IllegalArgumentException("A transfer requires positive points and distinct seats");
        final int debit = Math.subtractExact(this.scores[payer], points);
        final int credit = Math.addExact(this.scores[recipient], points);
        final PointTransfer transfer = new PointTransfer(revision, payer, recipient, points,
                Objects.requireNonNull(reason));
        this.scores[payer] = debit;
        this.scores[recipient] = credit;
        this.transfers.add(transfer);
        return transfer;
    }

    public int score(final int seat) {
        return this.scores[seat];
    }

    public List<Integer> scores() {
        return Arrays.stream(this.scores).boxed().toList();
    }

    public List<PointTransfer> transfers() {
        return List.copyOf(this.transfers);
    }
}
