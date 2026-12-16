package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.action.Call;
import top.focess.mahjong.sichuan.event.ResolvedClaim;
import top.focess.mahjong.sichuan.event.TileOffer;
import top.focess.mahjong.sichuan.scoring.WinBonus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Retains an offer and the claims submitted in clockwise order.
 */
final class ReactionWindow {

    private final TileOffer offer;
    private final long revision;
    private final Set<WinBonus> bonuses;
    private final List<Integer> winners = new ArrayList<>(3);
    private int kong = -1;
    private int pung = -1;

    ReactionWindow(final TileOffer offer, final long revision, final Set<WinBonus> bonuses) {
        this.offer = offer;
        this.revision = revision;
        this.bonuses = Set.copyOf(bonuses);
    }

    TileOffer offer() {
        return this.offer;
    }

    Set<WinBonus> bonuses() {
        return this.bonuses;
    }

    void record(final int seat, final Call call) {
        switch (call) {
            case WIN -> this.winners.add(seat);
            case KONG -> {
                if (this.kong < 0)
                    this.kong = seat;
            }
            case PUNG -> {
                if (this.pung < 0)
                    this.pung = seat;
            }
            case PASS -> {
                // Only claims participate in resolution.
            }
        }
    }

    /**
     * Chooses all winners, the first kong, or the first pung, in that priority order.
     */
    Optional<ResolvedClaim> resolve(final long settlementRevision) {
        if (!this.winners.isEmpty())
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.WIN, this.winners));
        if (this.kong >= 0)
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.KONG, List.of(this.kong)));
        if (this.pung >= 0)
            return Optional.of(new ResolvedClaim(this.revision, settlementRevision, this.offer, Call.PUNG, List.of(this.pung)));
        return Optional.empty();
    }
}
