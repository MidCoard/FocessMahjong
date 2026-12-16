package top.focess.mahjong.sichuan.hand;

/**
 * Open and concealed sets that can be declared in Sichuan rules.
 */
public enum MeldType {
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
