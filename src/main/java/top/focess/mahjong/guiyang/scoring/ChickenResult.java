package top.focess.mahjong.guiyang.scoring;

import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/** Public reveal and payable chicken values, in seat order. */
public record ChickenResult(Optional<Tile> indicator, List<Integer> readySeats, List<Integer> points) {

    public ChickenResult {
        readySeats = List.copyOf(readySeats);
        points = List.copyOf(points);
    }

    /** The next number in the same suit, wrapping nine back to one. */
    public Optional<Tile> chicken() {
        return this.indicator.map(ChickenResult::successor);
    }

    public static Tile successor(final Tile indicator) {
        return Tile.values()[indicator.ordinal() + (indicator.rank() == 9 ? -8 : 1)];
    }
}
