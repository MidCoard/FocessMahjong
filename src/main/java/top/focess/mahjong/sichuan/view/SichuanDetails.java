package top.focess.mahjong.sichuan.view;

import top.focess.mahjong.sichuan.event.RoundWin;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.WallCheck;

import java.util.List;
import java.util.Optional;

/** Public Sichuan scoring and settlement. */
public record SichuanDetails(SichuanRules rules, List<RoundWin> wins, Optional<RoundEnd> end, List<WallCheck> wallChecks) {

    public SichuanDetails {
        wins = List.copyOf(wins);
        wallChecks = List.copyOf(wallChecks);
    }
}
