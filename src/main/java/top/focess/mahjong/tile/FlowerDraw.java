package top.focess.mahjong.tile;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * One draw under a rule that exposes flowers and seasons and replaces them from the back.
 * The playable tile is absent if the wall ran out during the draw.
 */
public record FlowerDraw(List<BonusTile> exposed, Optional<TileFace> tile) {

    public FlowerDraw {
        exposed = List.copyOf(exposed);
        if (tile.filter(BonusTile.class::isInstance).isPresent())
            throw new IllegalArgumentException("A bonus tile must be exposed");
    }

    /**
     * Consumes the front tile, then takes replacements from the back until a playable tile
     * appears or the wall runs out. The caller supplies only the drawable portion of the wall.
     */
    public static FlowerDraw draw(final Deque<? extends TileFace> wall) {
        final List<BonusTile> exposed = new ArrayList<>();
        @Nullable TileFace tile = wall.pollFirst();
        while (tile instanceof BonusTile bonus) {
            exposed.add(bonus);
            tile = wall.pollLast();
        }
        return new FlowerDraw(exposed, Optional.ofNullable(tile));
    }
}
