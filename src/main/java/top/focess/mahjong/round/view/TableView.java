package top.focess.mahjong.round.view;

import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;
import top.focess.mahjong.scoring.PointTransfer;
import top.focess.mahjong.tile.Suit;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** Table snapshot for a spectator or one player. Only the player sees their own concealed kong faces during play. */
public record TableView<F>(long revision, int dealer, RoundPhase phase, OptionalInt actingSeat, int wallSize,
                           OptionalInt exchangeOffset, List<Suit> missingSuits,
                           Optional<TileOffer> offer, List<SeatView> seats, List<PointTransfer> transfers,
                           List<ResolvedClaim> claims, F details) {

    public TableView {
        missingSuits = List.copyOf(missingSuits);
        seats = List.copyOf(seats);
        transfers = List.copyOf(transfers);
        claims = List.copyOf(claims);
    }

    public boolean finished() {
        return this.phase == RoundPhase.FINISHED;
    }
}
