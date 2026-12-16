package top.focess.mahjong.tile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * An immutable inventory of physical tiles. The order of the unshuffled copies is significant for
 * seeded deals. Custom inventories may change the faces, copy counts, or both.
 */
public final class TileSet<T extends TileFace> {

    /** Four copies of each numbered face (108 tiles). */
    public static final TileSet<Tile> SUITED;
    /** Numbered tiles plus four copies of each wind and dragon (136 tiles). */
    public static final TileSet<TileFace> STANDARD;
    /** Standard tiles plus one copy of each flower and season (144 tiles). */
    public static final TileSet<TileFace> WITH_FLOWERS;

    static {
        final List<Tile> suited = new ArrayList<>();
        for (final Tile tile : Tile.values())
            suited.addAll(Collections.nCopies(4, tile));
        SUITED = new TileSet<>(suited);

        final List<TileFace> full = new ArrayList<>(suited);
        for (final Wind wind : Wind.values())
            full.addAll(Collections.nCopies(4, wind));
        for (final Dragon dragon : Dragon.values())
            full.addAll(Collections.nCopies(4, dragon));
        STANDARD = new TileSet<>(full);

        Collections.addAll(full, Flower.values());
        Collections.addAll(full, Season.values());
        WITH_FLOWERS = new TileSet<>(full);
    }

    private final List<T> tiles;
    private final Map<TileFace, Integer> counts;

    /** Takes a snapshot of the complete inventory, including repeated faces. */
    public TileSet(final List<T> tiles) {
        this.tiles = List.copyOf(tiles);
        if (this.tiles.isEmpty())
            throw new IllegalArgumentException("A tile set cannot be empty");
        this.counts = Map.copyOf(TileSet.countFaces(this.tiles));
    }

    /** Returns every physical copy in the original order. */
    public List<T> tiles() {
        return this.tiles;
    }

    /** Returns zero for a face outside this inventory. */
    public int copiesOf(final TileFace face) {
        return this.counts.getOrDefault(face, 0);
    }

    /** Returns a new shuffled list. The caller decides which end to draw from. */
    public List<T> shuffled(final RandomGenerator random) {
        final List<T> wall = new ArrayList<>(this.tiles);
        Collections.shuffle(wall, random);
        return wall;
    }

    /** Rejects missing, excess or foreign faces, independent of draw order. */
    public void validateWall(final List<? extends TileFace> wall) {
        if (wall.size() != this.tiles.size() || !this.counts.equals(TileSet.countFaces(wall)))
            throw new IllegalArgumentException("Wall does not match the required tile inventory");
    }

    private static Map<TileFace, Integer> countFaces(final List<? extends TileFace> tiles) {
        final Map<TileFace, Integer> counts = new HashMap<>();
        for (final TileFace tile : tiles)
            counts.merge(tile, 1, Integer::sum);
        return counts;
    }
}
