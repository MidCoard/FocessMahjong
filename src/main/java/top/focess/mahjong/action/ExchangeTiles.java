package top.focess.mahjong.action;

import top.focess.mahjong.tile.Tile;

import java.util.List;

/**
 * Three tiles of one suit submitted for the opening exchange. Tile order is immaterial.
 */
public record ExchangeTiles(List<Tile> tiles) implements Action {

    public ExchangeTiles {
        tiles = tiles.stream().sorted().toList();
        if (tiles.size() != 3)
            throw new IllegalArgumentException("Select exactly three tiles");
        if (tiles.getFirst().suit() != tiles.getLast().suit())
            throw new IllegalArgumentException("Exchange tiles must share a suit");
    }

    @Override
    public ActionType type() {
        return ActionType.EXCHANGE_TILES;
    }
}
