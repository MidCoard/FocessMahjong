package top.focess.mahjong.guiyang.scoring;

import top.focess.mahjong.round.event.ResolvedClaim;

import java.util.Optional;

/** The only winner. An absent claim denotes self-draw, including a dealer opening win. */
public record GuiyangWin(int seat, GuiyangPattern pattern, int beans, boolean replacement,
                         Optional<ResolvedClaim> claim) {

    public int pointsPerPayer() {
        final int value = this.pattern.points() + this.beans + (this.replacement ? 1 : 0);
        return this.claim.isEmpty() ? value * 2 : value;
    }
}
