package top.focess.mahjong.sichuan.hand;

/**
 * The base scoring pattern for a complete Sichuan hand.
 */
public enum WinningShape {
    STANDARD(1),
    ALL_TRIPLETS(2),
    SEVEN_PAIRS(4),
    SINGLE_WAIT_WITH_FOUR_MELDS(4);

    private final int points;

    WinningShape(final int points) {
        this.points = points;
    }

    public int points() {
        return this.points;
    }
}
