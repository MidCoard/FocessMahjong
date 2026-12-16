package top.focess.mahjong.tile;

/**
 * The 27 numbered faces in the three suits. Declaration order determines seeded Sichuan deals.
 */
public enum Tile implements TileFace {
    DOTS_1(Suit.DOTS, 1),
    DOTS_2(Suit.DOTS, 2),
    DOTS_3(Suit.DOTS, 3),
    DOTS_4(Suit.DOTS, 4),
    DOTS_5(Suit.DOTS, 5),
    DOTS_6(Suit.DOTS, 6),
    DOTS_7(Suit.DOTS, 7),
    DOTS_8(Suit.DOTS, 8),
    DOTS_9(Suit.DOTS, 9),
    BAMBOO_1(Suit.BAMBOO, 1),
    BAMBOO_2(Suit.BAMBOO, 2),
    BAMBOO_3(Suit.BAMBOO, 3),
    BAMBOO_4(Suit.BAMBOO, 4),
    BAMBOO_5(Suit.BAMBOO, 5),
    BAMBOO_6(Suit.BAMBOO, 6),
    BAMBOO_7(Suit.BAMBOO, 7),
    BAMBOO_8(Suit.BAMBOO, 8),
    BAMBOO_9(Suit.BAMBOO, 9),
    CHARACTERS_1(Suit.CHARACTERS, 1),
    CHARACTERS_2(Suit.CHARACTERS, 2),
    CHARACTERS_3(Suit.CHARACTERS, 3),
    CHARACTERS_4(Suit.CHARACTERS, 4),
    CHARACTERS_5(Suit.CHARACTERS, 5),
    CHARACTERS_6(Suit.CHARACTERS, 6),
    CHARACTERS_7(Suit.CHARACTERS, 7),
    CHARACTERS_8(Suit.CHARACTERS, 8),
    CHARACTERS_9(Suit.CHARACTERS, 9);

    private final Suit suit;
    private final int rank;

    Tile(final Suit suit, final int rank) {
        this.suit = suit;
        this.rank = rank;
    }

    public Suit suit() {
        return this.suit;
    }

    public int rank() {
        return this.rank;
    }
}
