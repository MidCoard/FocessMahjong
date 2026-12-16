package top.focess.mahjong.sichuan.view;

import top.focess.mahjong.sichuan.event.ResolvedClaim;
import top.focess.mahjong.sichuan.event.RoundWin;
import top.focess.mahjong.sichuan.event.TileOffer;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.PointTransfer;
import top.focess.mahjong.sichuan.scoring.WallCheck;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Immutable public information for a table. Seat positions are zero-based.
 * The public acting seat is absent during reactions, when eligibility depends on concealed tiles.
 * Exchange offset indicates how many seats clockwise each selection moved.
 */
public record RoundView(long revision, SichuanRules rules, int dealer, RoundPhase phase, OptionalInt actingSeat,
                        int wallSize, OptionalInt exchangeOffset, Optional<TileOffer> offer, List<SeatView> seats,
                        List<PointTransfer> transfers, List<ResolvedClaim> claims, List<RoundWin> wins,
                        Optional<RoundEnd> end, List<WallCheck> wallChecks) {

    public RoundView {
        seats = List.copyOf(seats);
        transfers = List.copyOf(transfers);
        claims = List.copyOf(claims);
        wins = List.copyOf(wins);
        wallChecks = List.copyOf(wallChecks);
    }
}
