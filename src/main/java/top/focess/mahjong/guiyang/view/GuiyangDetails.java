package top.focess.mahjong.guiyang.view;

import top.focess.mahjong.guiyang.scoring.ChickenResult;
import top.focess.mahjong.guiyang.scoring.GuiyangWin;

import java.util.Optional;

/** Public Guiyang settlement, absent until a player wins. */
public record GuiyangDetails(Optional<GuiyangWin> win, Optional<ChickenResult> chickens) {
}
