package top.focess.mahjong.sichuan;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.action.DeclareKong;
import top.focess.mahjong.action.DeclareMissingSuit;
import top.focess.mahjong.action.Discard;
import top.focess.mahjong.action.ExchangeTiles;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.round.RoundAction;
import top.focess.mahjong.round.RoundReplay;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.round.view.SeatView;
import top.focess.mahjong.round.view.TableView;
import top.focess.mahjong.scoring.PointTransfer;
import top.focess.mahjong.scoring.StandardPayment;
import top.focess.mahjong.sichuan.event.RoundWin;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.hand.SichuanHandEvaluator;
import top.focess.mahjong.sichuan.hand.WinningShape;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.SichuanPayment;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.sichuan.scoring.WallStatus;
import top.focess.mahjong.sichuan.scoring.WinBonus;
import top.focess.mahjong.sichuan.view.RoundEnd;
import top.focess.mahjong.sichuan.view.SichuanDetails;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FixedWallTest {

    private static final String FINAL_DRAW = """
            C7 B2 D6 C9 D9 B3 D1 C1 B5 D8 C7 C9 D5 C2 B7 D7 B4 C9
            C6 B5 B1 B6 C1 C8 B5 C5 D3 D4 C3 C3 D6 D8 C4 B7 D1 D7
            D2 B6 C8 D3 C3 B4 D2 D5 B6 D4 D2 D7 C3 C4 D4 B9 B9 C8
            C4 B8 C5 D3 D6 D2 B9 C7 D9 D1 B4 D1 B2 B1 D8 C4 C9 D5
            D3 B6 C2 B4 C2 D7 C5 D4 B1 D9 C8 B2 C1 B3 C5 B2 B8 D8
            B8 C1 C6 C7 D5 B3 D9 B5 B3 B1 B8 B7 B9 C6 B7 D6 C6 C2
            """;

    private static final String MANDATORY_WIN = """
            D8 D8 C1 C5 B5 D3 D9 D4 B5 D4 D6 C6 C8 D5 B5 B8 B4 C9
            C8 D9 D8 D2 B4 C7 B9 B5 B2 C2 C2 C9 D8 B6 B3 C8 D2 B2
            D6 B7 C4 D7 B6 C9 C1 D4 C8 C1 B6 D5 C6 C4 B2 C7 C2 D7
            B1 B3 C4 D2 C3 D1 D3 B7 C5 B8 C6 B1 C3 C4 B3 C3 D7 C7
            D2 C5 D9 D3 B1 D6 D9 C1 D1 B8 B9 C5 B4 C3 D3 B6 B2 B9
            D7 B3 D5 C2 D6 B8 C9 B1 D1 C7 C6 D4 B7 B4 D1 D5 B7 B9
            """;

    private static final String KONG_DISCARD = """
            B2 C6 D6 C8 C8 B7 B5 C8 B8 C5 D8 D6 B4 C4 C3 B4 C4 B5
            B7 C1 B6 C2 B5 D2 B1 C3 B6 D4 B9 D2 B3 D4 B1 C1 D2 B3
            C6 C9 D9 D6 D1 C6 B7 D7 C2 B5 D3 C6 B7 D8 C2 D3 B2 D7
            B8 B6 C1 D7 D8 D9 D5 D4 C3 B9 C5 B9 D9 B4 D5 B2 C7 B8
            D5 C7 C8 D9 B1 D8 C4 C9 C7 B2 D6 D4 B3 C5 B4 B1 B3 C3
            D3 C4 C2 D2 B6 B8 B9 C1 D3 D1 D1 D7 D1 C5 D5 C9 C7 C9
            """;

    private static final String WALL_SETTLEMENT = """
            D1 B4 D1 C6 B3 D3 C2 B2 C7 B5 D5 D7 B6 D1 B4 D3 C5 D4
            D8 B6 B6 D3 D8 B7 C3 B7 B3 B9 D1 D4 B7 C5 D6 D8 B1 D3
            B8 D4 C2 B5 C8 B1 D2 C6 D5 C4 B8 D7 D9 C8 C3 D6 D2 B4
            B4 C4 B5 C7 C5 D7 C1 B5 B9 D2 B9 D8 D9 D6 C2 B8 B1 C8
            C4 C9 C4 C9 B2 D5 B6 B9 B3 D7 C7 C1 D2 C9 B2 B7 C7 B1
            D6 B8 C9 D9 C6 C1 C3 B3 D5 C8 B2 C6 C5 C3 C2 C1 D9 D4
            """;

    @Test
    void olderDiscardAfterLastDrawDoesNotDoubleTheHand() {
        final SichuanRound round = FixedWallTest.setup(SichuanRules.SICHUAN, 3,
                FixedWallTest.FINAL_DRAW).start();
        FixedWallTest.playUntil(round, 21, false,
                decision -> decision.table().wallSize() == 0 && decision.drawnTile().isPresent());
        assertEquals(Tile.CHARACTERS_2, round.decision().orElseThrow().drawnTile().orElseThrow());

        round.step(new Discard(Tile.DOTS_5));
        round.step(Call.WIN);
        final RoundWin win = round.view().details().wins().getLast();
        assertEquals(new TileOffer(2, Tile.DOTS_5, OfferKind.DISCARD), win.claim().orElseThrow().offer());
        assertEquals(3, win.seat());
        assertEquals(new HandScore(WinningShape.STANDARD, false, 1), win.score().hand());
        assertEquals(Set.of(), win.score().bonuses());
        assertEquals(2, win.score().pointsPerPayer());
    }

    @Test
    void chengduRequiresAnAvailableWinInTheLastFourDraws() {
        final SichuanRound round = FixedWallTest.setup(SichuanRules.CHENGDU_BLOOD_BATTLE, 1,
                FixedWallTest.MANDATORY_WIN).start();
        FixedWallTest.playUntil(round, 8, true, decision -> decision.table().wallSize() < 4
                && decision.legalActions().contains(Call.WIN));
        final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();

        assertEquals(new TileOffer(3, Tile.BAMBOO_2, OfferKind.DISCARD), decision.table().offer().orElseThrow());
        assertEquals(List.of(Call.WIN), decision.legalActions());
        assertThrows(IllegalArgumentException.class, () -> round.step(Call.PASS));
        assertEquals(decision, round.decision().orElseThrow());
        round.step(Call.WIN);
        assertEquals(2, round.view().details().wins().getLast().seat());
    }

    @Test
    void kongDiscardRetainsItsWinBonusAndPassesOnlyThatTurnsKongIncome() {
        final SichuanRound round = FixedWallTest.setup(SichuanRules.CHENGDU_BLOOD_BATTLE, 1,
                FixedWallTest.KONG_DISCARD).start();
        FixedWallTest.playUntil(round, 117, true, decision -> round.view().revision() == 63);

        round.step(Call.WIN);
        final TableView<SichuanDetails> settled = round.view();
        final RoundWin win = settled.details().wins().getLast();
        assertEquals(Set.of(WinBonus.KONG_DISCARD), win.score().bonuses());
        assertEquals(16, win.score().pointsPerPayer());
        assertEquals(List.of(
                new PointTransfer(64, 2, 1, 16, StandardPayment.DISCARD_WIN),
                new PointTransfer(64, 2, 1, 3, SichuanPayment.KONG_DISCARD_TRANSFER)),
                settled.transfers().stream().filter(payment -> payment.revision() == 64).toList());
    }

    @Test
    void consecutiveKongsSplitTheirIncomeAcrossTwoWinnersOnOneDiscard() {
        final SichuanRound round = FixedWallTest.openedRound(SichuanRules.CHENGDU_BLOOD_BATTLE, List.of(
                "D1 D1 D1 D1 D2 D2 D2 D2 D3 D4 D5 D6 D7 D9",
                "D3 D4 D5 D6 D7 D8 D9 B1 B2 B3 B4 B5 B6",
                "D3 D4 D5 D6 D7 D8 D9 C1 C2 C3 C4 C5 C6",
                "C1 C1 C2 C2 C3 C3 C4 C4 C5 C5 C6 C6 C7"),
                "B7 B8", List.of(Suit.CHARACTERS, Suit.CHARACTERS, Suit.BAMBOO, Suit.BAMBOO));

        round.step(new DeclareKong(ActionType.CONCEALED_KONG, Tile.DOTS_1));
        assertEquals(Tile.BAMBOO_7, round.decision().orElseThrow().drawnTile().orElseThrow());
        round.step(new DeclareKong(ActionType.CONCEALED_KONG, Tile.DOTS_2));
        assertEquals(Tile.BAMBOO_8, round.decision().orElseThrow().drawnTile().orElseThrow());
        round.step(new Discard(Tile.DOTS_9));
        final long offerRevision = round.view().revision();
        assertEquals(1, round.decision().orElseThrow().seat());
        assertEquals(List.of(Optional.empty(), Optional.empty()),
                round.decision().orElseThrow().table().seats().getFirst().meldSlots());
        round.step(Call.WIN);
        assertTrue(round.view().details().wins().isEmpty());
        assertEquals(2, round.decision().orElseThrow().seat());
        round.step(Call.WIN);

        final TableView<SichuanDetails> table = round.view();
        assertTrue(table.seats().getFirst().melds().isEmpty());
        assertEquals(2, round.viewFor(0).table().seats().getFirst().melds().size());
        final long settlement = table.revision();
        final ResolvedClaim sharedClaim = new ResolvedClaim(offerRevision, settlement,
                new TileOffer(0, Tile.DOTS_9, OfferKind.DISCARD), Call.WIN, List.of(1, 2));
        assertEquals(List.of(sharedClaim), table.claims());
        assertEquals(List.of(sharedClaim, sharedClaim),
                table.details().wins().stream().map(win -> win.claim().orElseThrow()).toList());
        assertEquals(List.of(
                new PointTransfer(settlement, 0, 1, 2, StandardPayment.DISCARD_WIN),
                new PointTransfer(settlement, 0, 2, 2, StandardPayment.DISCARD_WIN),
                new PointTransfer(settlement, 0, 1, 6, SichuanPayment.KONG_DISCARD_TRANSFER),
                new PointTransfer(settlement, 0, 2, 6, SichuanPayment.KONG_DISCARD_TRANSFER)),
                table.transfers().stream().filter(payment -> payment.revision() == settlement).toList());
        assertEquals(List.of(-4, 4, 4, -4), table.seats().stream().map(SeatView::score).toList());
    }

    @Test
    void passingSuppressesAnEqualDiscardUntilTheSeatDraws() {
        final SichuanRound round = FixedWallTest.openedRound(SichuanRules.SICHUAN, List.of(
                "C1 C1 C1 C2 C2 C2 C3 C3 C3 C4 C4 C4 C5 D9",
                "C5 C5 C5 C6 C6 C6 C7 C7 C8 C8 B8 B9 D9",
                "B4 B4 B5 B5 B6 B6 B7 B7 D2 D2 D4 D6 D9",
                "D3 D4 D5 D6 D7 D8 D9 B1 B2 B3 D1 D1 D1"),
                "C9 B8 B8 B9 B7 B4", List.of(Suit.BAMBOO, Suit.DOTS, Suit.CHARACTERS, Suit.CHARACTERS));

        round.step(new Discard(Tile.DOTS_9));
        assertEquals(3, round.decision().orElseThrow().seat());
        assertTrue(round.decision().orElseThrow().legalActions().contains(Call.WIN));
        round.step(Call.PASS);

        assertEquals(1, round.decision().orElseThrow().seat());
        round.step(new Discard(Tile.DOTS_9));
        assertEquals(2, round.decision().orElseThrow().seat());
        assertTrue(round.decision().orElseThrow().table().offer().isEmpty());

        for (final Tile discard : List.of(Tile.BAMBOO_8, Tile.BAMBOO_8, Tile.BAMBOO_9,
                Tile.CHARACTERS_7, Tile.DOTS_9))
            round.step(new Discard(discard));

        final PlayerView<Action, SichuanDetails> finalOffer = round.decision().orElseThrow();
        assertEquals(3, finalOffer.seat());
        assertEquals(new TileOffer(2, Tile.DOTS_9, OfferKind.DISCARD), finalOffer.table().offer().orElseThrow());
        assertTrue(finalOffer.legalActions().contains(Call.WIN));
    }

    @Test
    void disablingDelayedKongChangesOnlyTheRetainedTileChoice() {
        final List<String> hands = List.of(
                "D1 D2 D3 D4 D5 D6 D7 D8 D9 D9 D9 B8 B8 B8",
                "D1 D1 D1 D2 D3 D4 D5 D6 D7 D8 B7 B7 B7",
                "C1 C2 C3 C4 C5 C6 C7 C8 C9 C9 C9 B1 B2",
                "C1 C1 C2 C2 C3 C3 C4 C4 C5 C5 C6 B3 B4");
        final List<Suit> suits = List.of(Suit.CHARACTERS, Suit.CHARACTERS, Suit.DOTS, Suit.DOTS);
        final SichuanRound legacy = FixedWallTest.openedRound(SichuanRules.SICHUAN, hands, "B5 B6 B9 D9", suits);
        final SichuanRound delayed = FixedWallTest.openedRound(SichuanRules.CHENGDU_BLOOD_BATTLE,
                hands, "B5 B6 B9 D9", suits);
        final SichuanSetup setup = delayed.replay().setup();
        final Set<ActionType> actions = EnumSet.copyOf(setup.actions());
        actions.remove(ActionType.DELAYED_KONG);
        final SichuanRound strict = new RoundReplay<>(setup.withActions(actions), delayed.replay().actions()).restore();
        final DeclareKong retainedTile = new DeclareKong(ActionType.DELAYED_KONG, Tile.DOTS_1);
        for (final Action action : List.of(new Discard(Tile.DOTS_1), Call.PUNG, new Discard(Tile.BAMBOO_7),
                new Discard(Tile.BAMBOO_5), new Discard(Tile.BAMBOO_6), new Discard(Tile.BAMBOO_9))) {
            legacy.step(action);
            strict.step(action);
            delayed.step(action);
            if (action == Call.PUNG)
                assertFalse(delayed.decision().orElseThrow().legalActions().contains(retainedTile));
        }
        final ResolvedClaim pung = strict.view().claims().getFirst();
        assertEquals(new TileOffer(0, Tile.DOTS_1, OfferKind.DISCARD), pung.offer());
        assertEquals(List.of(1), pung.recipients());
        final PlayerView<Action, SichuanDetails> decision = strict.decision().orElseThrow();
        assertEquals(1, decision.seat());
        assertEquals(Tile.DOTS_9, decision.drawnTile().orElseThrow());
        assertTrue(decision.hand().contains(Tile.DOTS_1));
        assertTrue(legacy.decision().orElseThrow().legalActions().contains(retainedTile));
        assertFalse(decision.legalActions().contains(retainedTile));
        assertThrows(IllegalArgumentException.class, () -> strict.step(retainedTile));

        assertTrue(delayed.decision().orElseThrow().legalActions().contains(retainedTile));
        delayed.step(retainedTile);
        assertEquals(OfferKind.ADDED_KONG, delayed.view().offer().orElseThrow().kind());
        assertEquals(MeldType.PUNG, delayed.view().seats().get(1).melds().getFirst().type());
        assertEquals(0, delayed.view().seats().get(1).score());
        final SichuanRound robbed = delayed.replay().restore();
        robbed.step(Call.WIN);
        assertEquals(MeldType.PUNG, robbed.view().seats().get(1).melds().getFirst().type());
        assertEquals(StandardPayment.ROBBING_KONG_WIN, robbed.view().transfers().getLast().reason());

        delayed.step(Call.PASS);
        assertEquals(MeldType.ADDED_KONG, delayed.view().seats().get(1).melds().getFirst().type());
        assertEquals(3, delayed.view().seats().get(1).score());
        assertEquals(1, delayed.decision().orElseThrow().seat());
        assertTrue(delayed.decision().orElseThrow().drawnTile().isPresent());
        assertEquals(delayed.decision(), delayed.replay().restore().decision());
    }

    @Test
    void fourthTileDrawnAfterPungMayBeKeptUntilAnotherTurn() {
        final List<String> hands = List.of(
                "D1 D2 D3 D4 D5 D6 D7 D8 D9 D9 D9 B8 B8 B8",
                "D1 D1 D2 D2 D3 D4 D5 D6 D7 D8 B7 B7 B7",
                "C1 C2 C3 C4 C5 C6 C7 C8 C9 C9 C9 B1 B2",
                "C1 C1 C2 C2 C3 C3 C4 C4 C5 C5 C6 B3 B4");
        final SichuanRound round = FixedWallTest.openedRound(SichuanRules.CHENGDU_BLOOD_BATTLE, hands,
                "B5 B6 B9 D1 B5 B6 B9 D9", List.of(Suit.CHARACTERS, Suit.CHARACTERS, Suit.DOTS, Suit.DOTS));
        round.step(new Discard(Tile.DOTS_1));
        round.step(Call.PUNG);
        final DeclareKong fresh = new DeclareKong(ActionType.ADDED_KONG, Tile.DOTS_1);
        final DeclareKong delayed = new DeclareKong(ActionType.DELAYED_KONG, Tile.DOTS_1);
        for (final Tile draw : List.of(Tile.DOTS_1, Tile.DOTS_9)) {
            for (final Tile tile : List.of(Tile.BAMBOO_7, Tile.BAMBOO_5, Tile.BAMBOO_6, Tile.BAMBOO_9))
                round.step(new Discard(tile));
            final PlayerView<Action, SichuanDetails> turn = round.decision().orElseThrow();
            assertEquals(draw, turn.drawnTile().orElseThrow());
            assertEquals(draw == Tile.DOTS_1, turn.legalActions().contains(fresh));
            assertEquals(draw != Tile.DOTS_1, turn.legalActions().contains(delayed));
        }
        assertThrows(IllegalArgumentException.class, () -> round.step(fresh));
        round.step(delayed);
        round.step(Call.PASS);
        assertEquals(MeldType.ADDED_KONG, round.view().seats().get(1).melds().getFirst().type());
    }

    @Test
    void chengduExhaustionChecksReadyHandsAndThreeSuitsThenRefundsUnusedKongs() {
        final SichuanRound round = FixedWallTest.setup(SichuanRules.CHENGDU_BLOOD_BATTLE, 1,
                FixedWallTest.WALL_SETTLEMENT).start();
        FixedWallTest.playUntil(round, 470, true, decision -> false);

        final TableView<SichuanDetails> table = round.view();
        assertEquals(RoundEnd.WALL_EXHAUSTED, table.details().end().orElseThrow());
        assertEquals(List.of(
                new WallCheck(0, WallStatus.NOT_READY, 0), new WallCheck(1, WallStatus.NOT_READY, 0),
                new WallCheck(2, WallStatus.READY, 1), new WallCheck(3, WallStatus.THREE_SUITS, 0)),
                table.details().wallChecks());
        assertEquals(List.of(
                new PointTransfer(80, 0, 2, 1, SichuanPayment.READY_HAND),
                new PointTransfer(80, 1, 2, 1, SichuanPayment.READY_HAND),
                new PointTransfer(80, 3, 0, 16, SichuanPayment.FLOWER_PIG),
                new PointTransfer(80, 3, 1, 16, SichuanPayment.FLOWER_PIG),
                new PointTransfer(80, 3, 2, 16, SichuanPayment.FLOWER_PIG),
                new PointTransfer(80, 0, 1, 2, SichuanPayment.KONG_REFUND),
                new PointTransfer(80, 0, 2, 2, SichuanPayment.KONG_REFUND),
                new PointTransfer(80, 0, 3, 2, SichuanPayment.KONG_REFUND)),
                table.transfers().stream().filter(payment -> payment.revision() == 80).toList());
        assertEquals(List.of(15, 15, 18, -48), round.result().orElseThrow().scores());
    }

    @Test
    void replayRestoresTheExplicitWallAndRejectsAnInvalidActionOrTileCount() {
        final SichuanSetup setup = FixedWallTest.setup(SichuanRules.SICHUAN, 3, FixedWallTest.FINAL_DRAW);
        final SichuanRound round = setup.start();
        final Action firstAction = round.decision().orElseThrow().legalActions().getFirst();
        round.step(firstAction);
        final RoundReplay<Action, SichuanRound, SichuanSetup> replay = round.replay();
        assertEquals(setup, replay.setup());
        assertEquals(List.of(new RoundAction<>(0, firstAction)), replay.actions());
        assertThrows(UnsupportedOperationException.class, () -> replay.actions().clear());
        assertEquals(round.view(), replay.restore().view());
        assertEquals(round.decision(), replay.restore().decision());
        assertThrows(IllegalArgumentException.class,
                () -> new RoundReplay<Action, SichuanRound, SichuanSetup>(setup, List.of(new RoundAction<>(1, firstAction))).restore());
        assertThrows(IllegalArgumentException.class,
                () -> new SichuanSetup(SichuanRules.SICHUAN, 4, 0, 3, setup.drawOrder().subList(1, 108)));
        assertThrows(IllegalArgumentException.class,
                () -> new SichuanSetup(SichuanRules.CHENGDU_BLOOD_BATTLE, 3, 0, 1, setup.drawOrder()));

        FixedWallTest.playUntil(round, 51, false, decision -> false);
        final SichuanRound restored = round.replay().restore();
        assertEquals(round.result(), restored.result());
        assertEquals(round.view(), restored.view());
    }

    @Test
    void standAloneWaitsReturnTheIntrinsicBreakdown() {
        final List<Tile> hand = List.of(Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_3, Tile.DOTS_4, Tile.DOTS_5,
                Tile.DOTS_6, Tile.BAMBOO_6, Tile.BAMBOO_7, Tile.BAMBOO_8, Tile.BAMBOO_9, Tile.BAMBOO_9,
                Tile.BAMBOO_9, Tile.DOTS_9);
        final Map<Tile, HandScore> waits = new SichuanHandEvaluator(Suit.CHARACTERS).waits(hand, List.of());
        assertEquals(Map.of(Tile.DOTS_9, new HandScore(WinningShape.STANDARD, false, 0)), waits);
        assertFalse(new SichuanHandEvaluator(Suit.DOTS).waits(hand, List.of()).containsKey(Tile.DOTS_9));
        assertThrows(UnsupportedOperationException.class, waits::clear);
    }

    /**
     * Builds the wall for exact post-exchange hands and the first draws after the opening deal.
     */
    private static SichuanRound openedRound(final SichuanRules rules, final List<String> hands,
                                            final String draws, final List<Suit> suits) {
        final List<List<Tile>> postExchange = hands.stream().map(FixedWallTest::tiles).toList();
        final List<List<Tile>> received = postExchange.stream().map(hand -> hand.subList(0, 3)).toList();
        final List<List<Tile>> opening = new ArrayList<>();
        for (int seat = 0; seat < hands.size(); seat++) {
            final List<Tile> remaining = new ArrayList<>(postExchange.get(seat).subList(3, postExchange.get(seat).size()));
            remaining.addAll(received.get((seat + 1) % hands.size()));
            opening.add(remaining);
        }

        final List<Tile> drawOrder = new ArrayList<>();
        for (int tile = 0; tile < 13; tile++)
            for (final List<Tile> hand : opening)
                drawOrder.add(hand.get(tile));
        drawOrder.add(opening.getFirst().getLast());
        drawOrder.addAll(FixedWallTest.tiles(draws));

        final List<Tile> remaining = new ArrayList<>(rules.tileSet().tiles());
        for (final Tile tile : drawOrder)
            assertTrue(remaining.remove(tile), "Too many copies of " + tile);
        drawOrder.addAll(remaining);
        final SichuanRound round = new SichuanSetup(rules, hands.size(), 0, 1, drawOrder).start();
        for (int seat = 0; seat < hands.size(); seat++)
            round.step(new ExchangeTiles(received.get((seat + 1) % hands.size())));
        for (final Suit suit : suits)
            round.step(new DeclareMissingSuit(suit));
        return round;
    }

    private static SichuanSetup setup(final SichuanRules rules, final int offset, final String order) {
        return new SichuanSetup(rules, 4, 0, offset, FixedWallTest.tiles(order));
    }

    private static List<Tile> tiles(final String ranks) {
        return Arrays.stream(ranks.strip().split("\\s+")).map(FixedWallTest::tile).toList();
    }

    private static Tile tile(final String name) {
        final Suit suit = switch (name.charAt(0)) {
            case 'D' -> Suit.DOTS;
            case 'B' -> Suit.BAMBOO;
            case 'C' -> Suit.CHARACTERS;
            default -> throw new IllegalArgumentException(name);
        };
        return Tile.valueOf(suit.name() + "_" + name.charAt(1));
    }

    /**
     * Plays filler decisions reproducibly before the explicit rule assertions in each fixture.
     */
    private static void playUntil(final SichuanRound round, final long actionSeed, final boolean varySuit,
                                  final Predicate<PlayerView<Action, SichuanDetails>> stop) {
        final Random random = new Random(actionSeed ^ 8743);
        while (round.decision().isPresent()) {
            final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
            if (stop.test(decision))
                return;
            round.step(FixedWallTest.choose(decision, random, varySuit));
        }
    }

    private static Action choose(final PlayerView<Action, SichuanDetails> decision, final Random random, final boolean varySuit) {
        // Keep the scripted discards stable when a retained fourth tile can also be played.
        final List<Action> choices = decision.legalActions().stream()
                .filter(action -> action.type() != ActionType.DELAYED_KONG).toList();
        if (choices.contains(Call.WIN))
            return Call.WIN;
        if (choices.getFirst() instanceof DeclareMissingSuit) {
            final Comparator<DeclareMissingSuit> byCount = Comparator.comparingLong(choice ->
                    decision.hand().stream().filter(tile -> tile.suit() == choice.suit()).count());
            return choices.stream().map(DeclareMissingSuit.class::cast)
                    .min(varySuit && decision.seat() == 3 ? byCount.reversed() : byCount).orElseThrow();
        }
        if (choices.contains(Call.PUNG) && choices.contains(Call.KONG) && random.nextBoolean())
            return Call.PUNG;
        for (final Action action : choices)
            if (action == Call.KONG || action == Call.PUNG || action instanceof DeclareKong)
                return action;
        return choices.get(random.nextInt(choices.size()));
    }
}
