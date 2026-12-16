package top.focess.mahjong.action;

import top.focess.mahjong.tile.TileFace;

import java.util.Objects;
import java.util.Set;

/** Action kinds shared by suited profiles and competition responses. */
public enum ActionType {
    EXCHANGE_TILES,
    DECLARE_MISSING_SUIT,
    DISCARD,
    CHOW,
    PUNG,
    DISCARD_KONG,
    CONCEALED_KONG,
    /** Upgrade a pung with the current draw. */
    ADDED_KONG,
    /** Upgrade a pung with a fourth tile retained from an earlier turn. */
    DELAYED_KONG,
    WIN,
    PASS;

    /** Classify an upgrade after the caller verifies the pung and possession of the fourth tile. */
    public static ActionType pungUpgrade(final TileFace pung, final TileFace draw) {
        return Objects.requireNonNull(pung).equals(Objects.requireNonNull(draw)) ? ADDED_KONG : DELAYED_KONG;
    }

    /** Every turn must be able to end. An upgrade requires an existing pung. */
    public static Set<ActionType> validated(final Set<ActionType> actions) {
        final Set<ActionType> enabled = Set.copyOf(actions);
        if (!enabled.contains(DISCARD))
            throw new IllegalArgumentException("A suited round requires DISCARD");
        if (!enabled.contains(PUNG) && (enabled.contains(ADDED_KONG) || enabled.contains(DELAYED_KONG)))
            throw new IllegalArgumentException("Upgrading a pung requires PUNG");
        return enabled;
    }
}
