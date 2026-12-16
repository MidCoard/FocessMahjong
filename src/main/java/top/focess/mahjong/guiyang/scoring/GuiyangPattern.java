package top.focess.mahjong.guiyang.scoring;

import top.focess.mahjong.hand.HandPattern;

/** Mutually exclusive base values before kong bonuses and the self-draw multiplier. */
public enum GuiyangPattern {
    PLAIN(1),
    ALL_TRIPLETS(5),
    SEVEN_PAIRS(7),
    PURE_SUIT(10),
    DRAGON_SEVEN_PAIRS(10),
    PURE_TRIPLETS(15),
    PURE_SEVEN_PAIRS(17),
    PURE_DRAGON_SEVEN_PAIRS(20),
    EARTHLY(23),
    HEAVENLY(33);

    private final int points;

    GuiyangPattern(final int points) {
        this.points = points;
    }

    public int points() {
        return this.points;
    }

    /** Classifies a structurally complete hand before opening-turn bonuses. */
    public static GuiyangPattern classify(final HandPattern hand) {
        return switch (hand.shape()) {
            case STANDARD -> hand.pureSuit() ? PURE_SUIT : PLAIN;
            case ALL_TRIPLETS -> hand.pureSuit() ? PURE_TRIPLETS : ALL_TRIPLETS;
            case SEVEN_PAIRS -> {
                if (hand.roots() > 0)
                    yield hand.pureSuit() ? PURE_DRAGON_SEVEN_PAIRS : DRAGON_SEVEN_PAIRS;
                yield hand.pureSuit() ? PURE_SEVEN_PAIRS : SEVEN_PAIRS;
            }
        };
    }

    /** The bean requirement only restricts wins on another player's tile. */
    public boolean canClaim(final int beans) {
        return beans > 0 || this.points >= 5;
    }
}
