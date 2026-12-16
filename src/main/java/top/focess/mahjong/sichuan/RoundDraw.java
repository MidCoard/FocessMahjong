package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.scoring.WinBonus;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * The current turn's draw and its scoring context.
 */
record RoundDraw(Tile tile, boolean replacement, boolean last) {

    Set<WinBonus> bonuses(final @Nullable Tile winningTile, final WinBonus replacementBonus) {
        final Set<WinBonus> bonuses = EnumSet.noneOf(WinBonus.class);
        if (this.replacement)
            bonuses.add(replacementBonus);
        if (this.last && winningTile == this.tile)
            bonuses.add(WinBonus.FINAL_WALL_TILE);
        return bonuses;
    }
}
