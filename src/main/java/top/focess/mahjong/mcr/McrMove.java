package top.focess.mahjong.mcr;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.tile.HonorTile;
import top.focess.mahjong.tile.Tile;
import top.focess.mahjong.tile.TileFace;

import org.jspecify.annotations.Nullable;

/**
 * One simultaneous response. Tile identifies a chow's middle or a self-declared kong.
 * Discard identifies the outgoing tile, including the discard bundled with a chow or pung.
 */
public record McrMove(ActionType type, @Nullable TileFace tile, @Nullable TileFace discard) {

    public static final McrMove PASS = new McrMove(ActionType.PASS, null, null);
    public static final McrMove WIN = new McrMove(ActionType.WIN, null, null);
    public static final McrMove KONG = new McrMove(ActionType.DISCARD_KONG, null, null);

    /** Validate the shape of a response. The round checks possession and event-specific legality. */
    public McrMove {
        final boolean valid = switch (type) {
            case PASS, WIN, DISCARD_KONG -> tile == null && discard == null;
            case DISCARD, PUNG -> tile == null && McrMove.playable(discard);
            case CHOW -> tile instanceof Tile middle && Call.CHOW_MIDDLE.chowStart(middle).isPresent()
                    && McrMove.playable(discard);
            case ADDED_KONG, DELAYED_KONG, CONCEALED_KONG -> McrMove.playable(tile) && discard == null;
            case EXCHANGE_TILES, DECLARE_MISSING_SUIT -> false;
        };
        if (!valid)
            throw new IllegalArgumentException("Invalid MCR response " + type + " (" + tile + ", " + discard + ")");
    }

    private static boolean playable(final @Nullable TileFace face) {
        return face instanceof Tile || face instanceof HonorTile;
    }

    int priority() {
        return switch (this.type) {
            case WIN -> 3;
            case PUNG, DISCARD_KONG -> 2;
            case CHOW -> 1;
            default -> 0;
        };
    }
}
