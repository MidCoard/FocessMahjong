package top.focess.mahjong.sichuan.hand;

import java.util.Objects;

/**
 * Intrinsic hand bonuses before situational bonuses, caps, or self-draw adjustments.
 */
public record HandScore(WinningShape shape, boolean pureSuit, int roots) {

    public HandScore {
        Objects.requireNonNull(shape, "shape");
        if (roots < 0 || roots > 4)
            throw new IllegalArgumentException("A hand must have zero to four roots");
    }

    /**
     * Returns the intrinsic value before situational bonuses, the cap, and the self-draw adjustment.
     */
    public int points() {
        return this.shape.points() * (this.pureSuit ? 4 : 1) * (1 << this.roots);
    }
}
