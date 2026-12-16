package top.focess.mahjong.hand;

import top.focess.mahjong.tile.Tile;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** A declared set. For a chow, tile is the lowest tile in the sequence. */
public record Meld(MeldType type, Tile tile) {

    public Meld {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(tile, "tile");
        if (type == MeldType.CHOW && tile.rank() > 7)
            throw new IllegalArgumentException("A chow must stay in one suit");
    }

    /** All physical tiles in this set, in face order. */
    public List<Tile> tiles() {
        if (this.type != MeldType.CHOW)
            return Collections.nCopies(this.type.size(), this.tile);
        final Tile[] faces = Tile.values();
        return List.of(this.tile, faces[this.tile.ordinal() + 1], faces[this.tile.ordinal() + 2]);
    }
}
