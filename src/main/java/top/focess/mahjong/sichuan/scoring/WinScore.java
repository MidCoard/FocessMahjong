package top.focess.mahjong.sichuan.scoring;

import top.focess.mahjong.sichuan.hand.HandScore;

import java.util.Set;

/**
 * The intrinsic hand, situational bonuses, capped hand value, and final payment per payer.
 */
public record WinScore(HandScore hand, Set<WinBonus> bonuses, int cappedHandValue, int pointsPerPayer) {

    public WinScore {
        bonuses = Set.copyOf(bonuses);
    }

    public int uncappedHandValue() {
        return this.hand.points() * (1 << this.bonuses.size());
    }
}
