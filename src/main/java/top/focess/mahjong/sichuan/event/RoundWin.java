package top.focess.mahjong.sichuan.event;

import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.sichuan.scoring.WinScore;
import top.focess.mahjong.tile.Tile;

import java.util.Optional;

/**
 * A settled win. A claim carries its offered tile and source. A self-draw has a drawn tile when
 * one exists, with the dealer's initial fourteen-tile hand as the exception.
 */
public record RoundWin(int seat, Optional<Tile> drawnTile, Optional<ResolvedClaim> claim, WinScore score) {
}
