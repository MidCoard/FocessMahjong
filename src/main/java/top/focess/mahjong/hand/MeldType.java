package top.focess.mahjong.hand;

/**
 * Declared melds, including the source of the fourth tile.
 */
public enum MeldType {
    CHOW(3),
    PUNG(3),
    CONCEALED_KONG(4),
    DISCARD_KONG(4),
    ADDED_KONG(4);

    private final int size;

    MeldType(final int size) {
        this.size = size;
    }

    public int size() {
        return this.size;
    }
}
