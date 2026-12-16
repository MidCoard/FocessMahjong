package top.focess.mahjong.sichuan;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.action.DeclareKong;
import top.focess.mahjong.action.DeclareMissingSuit;
import top.focess.mahjong.action.Discard;
import top.focess.mahjong.action.ExchangeTiles;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.round.RoundResult;
import top.focess.mahjong.round.RoundSeedVersion;
import top.focess.mahjong.round.event.DiscardEvent;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.round.view.RoundPhase;
import top.focess.mahjong.round.view.SeatView;
import top.focess.mahjong.round.view.TableView;
import top.focess.mahjong.scoring.PointTransfer;
import top.focess.mahjong.scoring.StandardPayment;
import top.focess.mahjong.sichuan.hand.SichuanHandEvaluator;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.view.RoundEnd;
import top.focess.mahjong.sichuan.view.SichuanDetails;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SichuanRoundTest {

    @Test
    void exchangesCopiesSimultaneouslyAndRevealsDeclarationsTogether() {
        final SichuanRound round = SichuanRules.SICHUAN.start(42, 4, 2);
        final List<List<Tile>> originalHands = new ArrayList<>();
        final List<ExchangeTiles> selections = new ArrayList<>();
        for (int seat = 0; seat < 4; seat++) {
            final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
            assertEquals(seat, decision.seat());
            assertEquals(seat == 2 ? 14 : 13, decision.hand().size());
            assertEquals(55, decision.table().wallSize());
            assertTrue(decision.table().exchangeOffset().isEmpty());
            assertTrue(decision.table().seats().stream().allMatch(view -> view.discards().isEmpty()));
            final ExchangeTiles selection = (ExchangeTiles) decision.legalActions().getLast();
            originalHands.add(decision.hand());
            selections.add(selection);
            round.step(selection);
        }

        final int offset = round.decision().orElseThrow().table().exchangeOffset().orElseThrow();
        final List<Suit> suits = new ArrayList<>();
        for (int seat = 0; seat < 4; seat++) {
            final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
            final List<Tile> expectedHand = new ArrayList<>(originalHands.get(seat));
            for (final Tile tile : selections.get(seat).tiles())
                assertTrue(expectedHand.remove(tile));
            expectedHand.addAll(selections.get(Math.floorMod(seat - offset, 4)).tiles());
            expectedHand.sort(Comparator.naturalOrder());
            assertEquals(expectedHand, decision.hand());
            assertTrue(decision.table().missingSuits().isEmpty());
            final Suit suit = decision.hand().getFirst().suit();
            suits.add(suit);
            round.step(new DeclareMissingSuit(suit));
        }

        final PlayerView<Action, SichuanDetails> turn = round.decision().orElseThrow();
        assertEquals(2, turn.seat());
        assertTrue(turn.drawnTile().isEmpty());
        assertEquals(suits, turn.table().missingSuits());
        assertTrue(turn.legalActions().stream().filter(Discard.class::isInstance).map(Discard.class::cast)
                .allMatch(discard -> discard.tile().suit() == suits.get(2)));
        final Tile forbidden = turn.hand().stream().filter(tile -> tile.suit() != suits.get(2))
                .findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> round.step(new Discard(forbidden)));
        assertEquals(turn, round.decision().orElseThrow());
        assertThrows(UnsupportedOperationException.class, () -> turn.hand().clear());
        assertThrows(UnsupportedOperationException.class, () -> turn.table().seats().get(0).melds().clear());
    }

    @Test
    void offersPrivateViewsAndRejectsStaleOrWrongSeatActions() {
        final SichuanRound round = SichuanRules.SICHUAN.start(42);
        final TableView<SichuanDetails> opening = round.view();
        final PlayerView<Action, SichuanDetails> dealer = round.viewFor(0);
        final PlayerView<Action, SichuanDetails> opponent = round.viewFor(1);
        assertEquals(RoundPhase.EXCHANGING, opening.phase());
        assertEquals(opening, dealer.table());
        assertEquals(opening, opponent.table());
        assertEquals(14, dealer.hand().size());
        assertEquals(13, opponent.hand().size());
        assertTrue(opponent.legalActions().isEmpty());
        assertTrue(opponent.drawnTile().isEmpty());
        assertThrows(IndexOutOfBoundsException.class, () -> round.viewFor(-1));

        final Action exchange = dealer.legalActions().getFirst();
        assertThrows(IllegalArgumentException.class, () -> round.step(1, opening.revision(), exchange));
        assertThrows(IllegalArgumentException.class, () -> round.step(0, opening.revision(), Call.WIN));
        assertEquals(opening, round.view());

        round.step(0, opening.revision(), exchange);
        final PlayerView<Action, SichuanDetails> next = round.viewFor(1);
        assertEquals(opening.revision() + 1, next.table().revision());
        assertEquals(opponent.hand(), next.hand());
        assertTrue(round.viewFor(0).legalActions().isEmpty());
        final Action nextExchange = next.legalActions().getFirst();
        assertThrows(IllegalStateException.class, () -> round.step(1, opening.revision(), nextExchange));
        assertEquals(next, round.viewFor(1));
        round.step(1, next.table().revision(), nextExchange);
        assertTrue(opening.exchangeOffset().isEmpty());
    }

    @Test
    void bothProfilesSettleTheSameReplacementDrawUsingTheirOwnRules() {
        final SichuanRound base = SichuanRoundTest.legacyRound(8, SichuanRules.SICHUAN);
        final SichuanRound doubled = SichuanRoundTest.legacyRound(8, SichuanRules.SICHUAN2);
        final Predicate<PlayerView<Action, SichuanDetails>> selfDraw = decision ->
                decision.table().offer().isEmpty() && decision.legalActions().contains(Call.WIN);
        final PlayerView<Action, SichuanDetails> before = SichuanRoundTest.playUntil(base, 8, selfDraw);
        final PlayerView<Action, SichuanDetails> doubledBefore = SichuanRoundTest.playUntil(doubled, 8, selfDraw);
        assertEquals(before.seat(), doubledBefore.seat());
        assertEquals(before.hand(), doubledBefore.hand());
        assertEquals(before.table().seats(), doubledBefore.table().seats());
        final int winner = before.seat();
        final SeatView winnerView = before.table().seats().get(winner);
        assertEquals(2, winnerView.score());
        assertEquals(2, new SichuanHandEvaluator(before.table().missingSuits().get(winner))
                .evaluate(before.hand(), winnerView.melds()).orElseThrow().points());

        base.step(Call.WIN);
        doubled.step(Call.WIN);
        final PlayerView<Action, SichuanDetails> baseAfter = base.decision().orElseThrow();
        final PlayerView<Action, SichuanDetails> doubledAfter = doubled.decision().orElseThrow();
        // The replacement draw doubles the hand value before either self-draw adjustment.
        assertEquals(17, baseAfter.table().seats().get(winner).score());
        assertEquals(26, doubledAfter.table().seats().get(winner).score());
        final TableView<SichuanDetails> table = base.view();
        final List<PointTransfer> selfDrawPayments = table.transfers().stream()
                .filter(payment -> payment.revision() == table.revision()).toList();
        assertEquals(3, selfDrawPayments.size());
        assertTrue(selfDrawPayments.stream().allMatch(payment -> payment.recipient() == winner
                && payment.points() == 5 && payment.reason() == StandardPayment.SELF_DRAW_WIN));
        assertTrue(baseAfter.table().seats().get(winner).hasWon());
        assertTrue(doubledAfter.table().seats().get(winner).hasWon());
        assertNotEquals(winner, baseAfter.seat());
    }

    @Test
    void robbingAnAddedKongLeavesThePungAndPreventsKongPayment() {
        final SichuanRound round = SichuanRoundTest.legacyRound(103, SichuanRules.SICHUAN);
        final PlayerView<Action, SichuanDetails> claim = SichuanRoundTest.playUntil(round, 103, decision ->
                decision.table().offer().filter(offer -> offer.kind() == OfferKind.ADDED_KONG).isPresent()
                        && decision.legalActions().contains(Call.WIN));
        final TileOffer offer = claim.table().offer().orElseThrow();
        final SeatView claimant = claim.table().seats().get(claim.seat());
        final SeatView source = claim.table().seats().get(offer.source());
        final int handPoints = new SichuanHandEvaluator(claim.table().missingSuits().get(claim.seat()))
                .evaluateClaim(claim.hand(), claimant.melds(), offer.tile()).orElseThrow().points();
        assertEquals(List.of(Call.WIN, Call.PASS), claim.legalActions());
        final TableView<SichuanDetails> publicClaim = round.view();
        assertEquals(RoundPhase.REACTING, publicClaim.phase());
        assertTrue(publicClaim.actingSeat().isEmpty());
        assertEquals(claim.legalActions(), round.viewFor(claim.seat()).legalActions());
        assertTrue(round.viewFor(offer.source()).legalActions().isEmpty());

        round.step(Call.WIN);
        final PlayerView<Action, SichuanDetails> after = round.decision().orElseThrow();
        final SeatView sourceAfter = after.table().seats().get(offer.source());
        assertTrue(sourceAfter.melds().contains(new Meld(MeldType.PUNG, offer.tile())));
        assertEquals(source.handSize() - 1, sourceAfter.handSize());
        final int paid = Math.min(16, 2 * handPoints);
        assertEquals(source.score() - paid, sourceAfter.score());
        final TableView<SichuanDetails> table = round.view();
        assertEquals(new PointTransfer(table.revision(), offer.source(), claim.seat(), paid,
                StandardPayment.ROBBING_KONG_WIN), table.transfers().getLast());
        final ResolvedClaim resolution = table.claims().getLast();
        assertEquals(offer, resolution.offer());
        assertEquals(List.of(claim.seat()), resolution.recipients());
        assertEquals(resolution, table.details().wins().getLast().claim().orElseThrow());
        assertTrue(after.table().seats().get(claim.seat()).hasWon());
        assertEquals(claim.table().wallSize() - 1, after.table().wallSize());
        assertNotEquals(offer.source(), after.seat());
    }

    @Test
    void multipleWinsSettleTogetherAndEarlierClaimsStayPrivate() {
        final SichuanRound wins = SichuanRoundTest.legacyRound(2288, SichuanRules.SICHUAN);
        final SichuanRound passes = SichuanRoundTest.legacyRound(2288, SichuanRules.SICHUAN);
        final TileOffer offered = new TileOffer(0, Tile.BAMBOO_6, OfferKind.DISCARD);
        final Predicate<PlayerView<Action, SichuanDetails>> firstClaim = decision -> decision.table().offer().filter(offered::equals).isPresent()
                && decision.legalActions().contains(Call.WIN);
        final PlayerView<Action, SichuanDetails> before = SichuanRoundTest.playUntil(wins, 2288, firstClaim);
        assertEquals(before, SichuanRoundTest.playUntil(passes, 2288, firstClaim));
        final List<PointTransfer> initialTransfers = wins.view().transfers();
        wins.step(Call.WIN);
        passes.step(Call.PASS);
        assertEquals(wins.view(), passes.view());
        assertEquals(initialTransfers, wins.view().transfers());

        final PlayerView<Action, SichuanDetails> secondClaim = wins.decision().orElseThrow();
        assertEquals(secondClaim, passes.decision().orElseThrow());
        assertEquals(offered, secondClaim.table().offer().orElseThrow());
        assertTrue(secondClaim.legalActions().contains(Call.WIN));
        assertEquals(before.table().seats(), secondClaim.table().seats());
        wins.step(Call.WIN);
        passes.step(Call.WIN);

        final PlayerView<Action, SichuanDetails> allWins = wins.decision().orElseThrow();
        final PlayerView<Action, SichuanDetails> oneWin = passes.decision().orElseThrow();
        assertTrue(allWins.table().seats().get(before.seat()).hasWon());
        assertTrue(allWins.table().seats().get(secondClaim.seat()).hasWon());
        assertFalse(oneWin.table().seats().get(before.seat()).hasWon());
        assertTrue(allWins.table().seats().get(offered.source()).score() < oneWin.table().seats().get(offered.source()).score());
        final TableView<SichuanDetails> settled = wins.view();
        final List<PointTransfer> newPayments = settled.transfers().subList(initialTransfers.size(),
                settled.transfers().size());
        assertEquals(List.of(before.seat(), secondClaim.seat()), newPayments.stream()
                .map(PointTransfer::recipient).toList());
        assertTrue(newPayments.stream().allMatch(payment -> payment.revision() == settled.revision()
                && payment.payer() == offered.source() && payment.reason() == StandardPayment.DISCARD_WIN));
    }

    @Test
    void aLaterWinOverridesAnEarlierMeldClaim() {
        final SichuanRound round = SichuanRoundTest.legacyRound(86, SichuanRules.SICHUAN);
        final PlayerView<Action, SichuanDetails> meldClaim = SichuanRoundTest.playUntil(round, 86, decision ->
                decision.seat() == 2
                        && decision.table().offer().filter(offer -> offer.tile() == Tile.CHARACTERS_2).isPresent()
                        && decision.legalActions().contains(Call.PUNG));
        final Call meld = meldClaim.legalActions().contains(Call.KONG) ? Call.KONG : Call.PUNG;
        round.step(meld);

        final PlayerView<Action, SichuanDetails> winClaim = round.decision().orElseThrow();
        assertEquals(meldClaim.table().offer(), winClaim.table().offer());
        assertEquals(3, winClaim.seat());
        assertTrue(winClaim.legalActions().contains(Call.WIN));
        round.step(Call.WIN);

        final PlayerView<Action, SichuanDetails> after = round.decision().orElseThrow();
        assertTrue(after.table().seats().get(3).hasWon());
        assertEquals(meldClaim.table().seats().get(2).melds(), after.table().seats().get(2).melds());
    }

    @Test
    void seededDealsUseAllSixtyFourBitsAndKeepTheLegacyFormatExplicit() {
        final long first = 42L;
        final long second = first + (1L << 48);
        final SichuanSetup setup = SichuanRules.SICHUAN.start(first).replay().setup();
        assertEquals(setup, SichuanRules.SICHUAN.start(first).replay().setup());
        assertNotEquals(setup, SichuanRules.SICHUAN.start(second).replay().setup());
        assertEquals(SichuanRoundTest.legacyRound(first, SichuanRules.SICHUAN).replay().setup(),
                SichuanRoundTest.legacyRound(second, SichuanRules.SICHUAN).replay().setup());
    }

    @Test
    void aClaimIdentifiesOneOccurrenceOfARepeatedDiscard() {
        final SichuanRound round = SichuanRoundTest.legacyRound(0, SichuanRules.CHENGDU_BLOOD_BATTLE);
        final Random policy = new Random(0);
        while (round.decision().isPresent()) {
            final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
            final List<Action> legal = decision.legalActions();
            final Action action = legal.stream()
                    .filter(choice -> choice == Call.WIN || choice == Call.KONG || choice == Call.PUNG
                            || choice instanceof DeclareKong)
                    .findFirst().orElseGet(() -> legal.get(policy.nextInt(legal.size())));
            round.step(action);
        }

        final TableView<SichuanDetails> view = round.view();
        final ResolvedClaim claim = view.claims().stream()
                .filter(resolution -> resolution.call() == Call.PUNG
                        && resolution.offer().equals(new TileOffer(3, Tile.DOTS_5, OfferKind.DISCARD)))
                .findFirst().orElseThrow();
        final List<DiscardEvent> matching = view.seats().get(3).discardHistory().stream()
                .filter(discard -> discard.tile() == Tile.DOTS_5).toList();
        assertEquals(2, matching.size());
        assertEquals(new DiscardEvent(33, Tile.DOTS_5), matching.getFirst());
        assertEquals(List.of(matching.getFirst()), matching.stream()
                .filter(discard -> discard.revision() == claim.offerRevision()).toList());
        assertEquals(view, round.replay().restore().view());
    }

    @Test
    void seededRoundsReplayToSettlementAcrossSeatCountsAndCoverAllMelds() {
        final Set<MeldType> observedMelds = EnumSet.noneOf(MeldType.class);
        final Set<RoundEnd> observedEndings = EnumSet.noneOf(RoundEnd.class);
        for (int seatCount = 2; seatCount <= 4; seatCount++) {
            for (int seed = 0; seed < 128; seed++) {
                final SichuanRules rules = SichuanRules.values()[seed % 2];
                final SichuanRound round = rules.start(seed, seatCount, seed % seatCount);
                final SichuanRound replay = rules.start(seed, seatCount, seed % seatCount);
                final Random random = new Random(seed ^ 8743);
                int steps = 0;
                while (round.decision().isPresent()) {
                    final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
                    assertEquals(decision, replay.decision().orElseThrow());
                    assertEquals(0, decision.table().seats().stream().mapToInt(SeatView::score).sum());
                    assertFalse(decision.table().seats().get(decision.seat()).hasWon());
                    for (final SeatView seat : decision.table().seats())
                        for (final Meld meld : seat.melds())
                            observedMelds.add(meld.type());

                    final Action action = SichuanRoundTest.choose(decision, random);
                    round.step(action);
                    replay.step(action);
                    assertTrue(++steps < 500);
                }

                final RoundResult result = round.result().orElseThrow();
                assertEquals(result, replay.result().orElseThrow());
                final TableView<SichuanDetails> settlement = round.view();
                assertEquals(settlement, replay.view());
                assertEquals(RoundPhase.FINISHED, settlement.phase());
                assertTrue(settlement.actingSeat().isEmpty());
                assertTrue(settlement.offer().isEmpty());
                assertEquals(result.scores(), settlement.seats().stream().map(SeatView::score).toList());
                final RoundEnd end = settlement.details().end().orElseThrow();
                observedEndings.add(end);
                if (end == RoundEnd.ONE_ACTIVE_SEAT)
                    assertEquals(seatCount - 1, result.winners().size());
                else
                    assertEquals(0, settlement.wallSize());

                final List<Integer> calculatedScores = new ArrayList<>();
                for (int seat = 0; seat < seatCount; seat++) {
                    calculatedScores.add(0);
                    assertTrue(round.viewFor(seat).legalActions().isEmpty());
                    assertTrue(round.viewFor(seat).drawnTile().isEmpty());
                }
                for (final PointTransfer payment : settlement.transfers()) {
                    assertTrue(payment.revision() > 0 && payment.revision() <= settlement.revision());
                    calculatedScores.set(payment.payer(), calculatedScores.get(payment.payer()) - payment.points());
                    calculatedScores.set(payment.recipient(), calculatedScores.get(payment.recipient()) + payment.points());
                }
                assertEquals(result.scores(), calculatedScores);
                assertTrue(result.winners().size() < seatCount);
                assertThrows(IllegalStateException.class, () -> round.step(Call.PASS));
            }
        }
        assertEquals(Set.of(MeldType.PUNG, MeldType.CONCEALED_KONG, MeldType.DISCARD_KONG, MeldType.ADDED_KONG),
                observedMelds);
        assertEquals(EnumSet.allOf(RoundEnd.class), observedEndings);
    }

    private static SichuanRound legacyRound(final long seed, final SichuanRules rules) {
        return SichuanSetup.shuffled(seed, rules, 4, 0, RoundSeedVersion.LEGACY_48_V1).start();
    }

    /**
     * Reaches a decision in a seeded round using the same deterministic choices as the replay test.
     */
    private static PlayerView<Action, SichuanDetails> playUntil(final SichuanRound round, final long seed, final Predicate<PlayerView<Action, SichuanDetails>> stop) {
        final Random random = new Random(seed ^ 8743);
        PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
        while (!stop.test(decision)) {
            round.step(SichuanRoundTest.choose(decision, random));
            decision = round.decision().orElseThrow();
        }
        return decision;
    }

    /**
     * Exercises available calls and picks a deterministic random exchange or discard.
     */
    private static Action choose(final PlayerView<Action, SichuanDetails> decision, final Random random) {
        final List<Action> options = decision.legalActions();
        if (options.contains(Call.WIN))
            return Call.WIN;
        if (options.getFirst() instanceof DeclareMissingSuit)
            return options.stream().map(DeclareMissingSuit.class::cast)
                    .min(Comparator.comparingLong(choice ->
                            decision.hand().stream().filter(tile -> tile.suit() == choice.suit()).count()))
                    .orElseThrow();

        for (final Action action : options)
            if (action == Call.KONG || action == Call.PUNG || action instanceof DeclareKong)
                return action;
        return options.get(random.nextInt(options.size()));
    }
}
