package top.focess.mahjong.action;

import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/** A reply to an offer, or a self-drawn win. Chow positions refer to the offered tile. */
public enum Call implements Action {
    WIN(ActionType.WIN),
    KONG(ActionType.DISCARD_KONG),
    PUNG(ActionType.PUNG),
    CHOW_LOW(ActionType.CHOW),
    CHOW_MIDDLE(ActionType.CHOW),
    CHOW_HIGH(ActionType.CHOW),
    PASS(ActionType.PASS);

    /** Possible positions of an offered face, in decision order. */
    public static final List<Call> CHOW_POSITIONS = List.of(CHOW_LOW, CHOW_MIDDLE, CHOW_HIGH);

    private final ActionType type;

    Call(final ActionType type) {
        this.type = type;
    }

    @Override
    public ActionType type() {
        return this.type;
    }

    /** Lowest tile of the chosen sequence, if it fits within the offered suit. */
    public Optional<Tile> chowStart(final Tile offered) {
        final int position = switch (this) {
            case CHOW_LOW -> 0;
            case CHOW_MIDDLE -> 1;
            case CHOW_HIGH -> 2;
            default -> throw new IllegalStateException("Only a chow has a sequence");
        };
        final int start = offered.rank() - position;
        if (start < 1 || start > 7)
            return Optional.empty();
        return Optional.of(Tile.values()[offered.ordinal() - position]);
    }
}
