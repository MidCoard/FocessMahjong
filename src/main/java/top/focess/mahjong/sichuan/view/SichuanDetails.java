package top.focess.mahjong.sichuan.view;

import top.focess.mahjong.sichuan.event.RoundWin;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.tile.Suit;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** Public Sichuan opening and settlement. Missing suits appear together, in seat order. */
public record SichuanDetails(SichuanRules rules, OptionalInt exchangeOffset, List<Suit> missingSuits,
                             List<RoundWin> wins, Optional<RoundEnd> end, List<WallCheck> wallChecks) {

    public SichuanDetails {
        missingSuits = List.copyOf(missingSuits);
        wins = List.copyOf(wins);
        wallChecks = List.copyOf(wallChecks);
    }
}
