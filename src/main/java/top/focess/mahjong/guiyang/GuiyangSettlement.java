package top.focess.mahjong.guiyang;

import top.focess.mahjong.action.Call;
import top.focess.mahjong.guiyang.hand.GuiyangHandEvaluator;
import top.focess.mahjong.guiyang.scoring.ChickenResult;
import top.focess.mahjong.guiyang.scoring.GuiyangPayment;
import top.focess.mahjong.guiyang.scoring.GuiyangWin;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.event.DiscardEvent;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.scoring.KongRates;
import top.focess.mahjong.scoring.RoundSettlement;
import top.focess.mahjong.tile.Tile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntPredicate;

/** Applies bean, win and chicken payments for a four-seat table. */
final class GuiyangSettlement extends RoundSettlement {

    GuiyangSettlement(final GuiyangSetup setup) {
        super(setup.playerCount(), setup.dealer(), new KongRates(2, 3, 1));
    }

    ChickenResult settleChickens(final long revision, final GuiyangWin win, final List<PlayerHand> hands,
                                 final List<ResolvedClaim> claims, final Optional<Tile> indicator,
                                 final IntPredicate hasMissingSuit) {
        final List<Integer> ready = new ArrayList<>();
        final List<Integer> values = new ArrayList<>();
        final Optional<Tile> chicken = indicator.map(ChickenResult::successor);
        final int firstBamboo = GuiyangSettlement.firstDiscarder(Tile.BAMBOO_1, hands, claims);
        final int firstDots = GuiyangSettlement.firstDiscarder(Tile.DOTS_8, hands, claims);
        for (int seat = 0; seat < hands.size(); seat++) {
            final PlayerHand hand = hands.get(seat);
            final boolean winner = seat == win.seat();
            final boolean eligible = winner
                    || !hasMissingSuit.test(seat) && GuiyangHandEvaluator.INSTANCE.isReady(hand.concealed(), hand.melds());
            if (eligible)
                ready.add(seat);
            int points = 0;
            if (eligible && chicken.isPresent()) {
                final Tile target = chicken.orElseThrow();
                for (final Tile tile : hand.concealed())
                    points += GuiyangSettlement.value(tile, target);
                for (final Meld meld : hand.melds())
                    for (final Tile tile : meld.tiles())
                        points += GuiyangSettlement.value(tile, target);
                if (winner && win.claim().isPresent())
                    points += GuiyangSettlement.value(win.claim().orElseThrow().offer().tile(), target);
                if (firstBamboo == seat)
                    points--;
                if (firstDots == seat)
                    points--;
            }
            values.add(Math.max(0, points));
        }
        for (final int recipient : ready)
            if (values.get(recipient) > 0)
                for (int payer = 0; payer < hands.size(); payer++)
                    if (!ready.contains(payer))
                        this.ledger.pay(revision, payer, recipient, values.get(recipient), GuiyangPayment.CHICKENS);
        return new ChickenResult(indicator, ready, values);
    }

    private static int value(final Tile tile, final Tile chicken) {
        if (tile == Tile.BAMBOO_1)
            return tile == chicken ? 2 : 1;
        if (tile == Tile.DOTS_8)
            return tile == chicken ? 4 : 2;
        return tile == chicken ? 1 : 0;
    }

    /** A pung takes over the first discarder’s liability for that exact tile occurrence. */
    private static int firstDiscarder(final Tile special, final List<PlayerHand> hands,
                                      final List<ResolvedClaim> claims) {
        long first = Long.MAX_VALUE;
        int owner = -1;
        for (int seat = 0; seat < hands.size(); seat++)
            for (final DiscardEvent discard : hands.get(seat).discards())
                if (discard.tile() == special && discard.revision() < first) {
                    first = discard.revision();
                    owner = seat;
                }
        for (final ResolvedClaim claim : claims)
            if (claim.offerRevision() == first && claim.call() == Call.PUNG)
                return claim.recipients().getFirst();
        return owner;
    }
}
