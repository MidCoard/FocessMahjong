package top.focess.mahjong.guiyang;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.action.DeclareKong;
import top.focess.mahjong.action.Discard;
import top.focess.mahjong.guiyang.hand.GuiyangHandEvaluator;
import top.focess.mahjong.guiyang.scoring.ChickenResult;
import top.focess.mahjong.guiyang.scoring.GuiyangPattern;
import top.focess.mahjong.guiyang.scoring.GuiyangWin;
import top.focess.mahjong.guiyang.view.GuiyangDetails;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.round.RoundResult;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.round.view.SeatView;
import top.focess.mahjong.round.view.TableView;
import top.focess.mahjong.scoring.PointTransfer;
import top.focess.mahjong.scoring.StandardPayment;
import top.focess.mahjong.tile.Tile;
import top.focess.mahjong.tile.TileSet;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiyangRoundTest {

    @Test
    void dealerCanWinWithThreeSuitsAndRevealsGoldenChickenOnlyAtSettlement() {
        final GuiyangRound round = GuiyangRoundTest.deal("B9", "D1 D2 D3 D4 D5 D6 B1 B2 B3 C1 C2 C3 D8 D8");
        final PlayerView<Action, GuiyangDetails> opening = round.decision().orElseThrow();
        assertEquals(55, opening.table().wallSize());
        assertTrue(opening.table().details().chickens().isEmpty());
        assertTrue(round.viewFor(1).legalActions().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> round.step(1, 0, Call.WIN));
        assertThrows(IllegalStateException.class, () -> round.step(0, 1, Call.WIN));
        assertEquals(opening, round.decision().orElseThrow());

        GuiyangRoundTest.play(round, Call.WIN);
        final TableView<GuiyangDetails> view = round.view();
        assertTrue(view.finished());
        assertTrue(round.decision().isEmpty());
        assertEquals(54, view.wallSize());
        final GuiyangWin win = view.details().win().orElseThrow();
        assertEquals(GuiyangPattern.HEAVENLY, win.pattern());
        assertEquals(66, win.pointsPerPayer());
        final ChickenResult chickens = view.details().chickens().orElseThrow();
        assertEquals(Tile.BAMBOO_1, chickens.chicken().orElseThrow());
        assertEquals(6, chickens.points().getFirst());
        assertEquals(List.of(216, -72, -72, -72), round.result().orElseThrow().scores());
        assertEquals(view, round.replay().restore().view());
    }

    @Test
    void plainDiscardWinRequiresABeanButSelfDrawDoesNot() {
        final GuiyangRound round = GuiyangRoundTest.deal("D5", "D5",
                "D1 D2 D3 D4 D5 D6 B1 B2 B3 C1 C2 C3 D5");
        GuiyangRoundTest.play(round, new Discard(Tile.DOTS_5));
        final PlayerView<Action, GuiyangDetails> first = round.decision().orElseThrow();
        assertFalse(first.seat() == 1 && first.legalActions().contains(Call.WIN));
        GuiyangRoundTest.play(round, Call.PASS);
        while (round.view().offer().isPresent())
            GuiyangRoundTest.play(round, Call.PASS);
        final PlayerView<Action, GuiyangDetails> draw = round.decision().orElseThrow();
        assertEquals(1, draw.seat());
        assertTrue(draw.legalActions().contains(Call.WIN));
        GuiyangRoundTest.play(round, Call.WIN);
        assertEquals(GuiyangPattern.EARTHLY, round.view().details().win().orElseThrow().pattern());
    }

    @Test
    void aLaterLargeHandBeatsAPungAndOnlyOneSeatWins() {
        final GuiyangRound round = GuiyangRoundTest.deal("B9", "C9", "C9 C9",
                "D1 D1 D1 B3 B3 B3 C4 C4 C4 C6 C6 C6 C9");
        GuiyangRoundTest.play(round, new Discard(Tile.CHARACTERS_9));
        assertTrue(round.view().actingSeat().isEmpty());
        GuiyangRoundTest.play(round, Call.PUNG);
        assertTrue(round.view().claims().isEmpty());
        GuiyangRoundTest.play(round, Call.WIN);
        assertEquals(List.of(2), round.result().orElseThrow().winners());
        assertEquals(GuiyangPattern.ALL_TRIPLETS, round.view().details().win().orElseThrow().pattern());
        assertEquals(new PointTransfer(3, 0, 2, 5, StandardPayment.DISCARD_WIN), round.view().transfers().getFirst());
        assertTrue(round.view().seats().get(1).melds().isEmpty());
    }

    @Test
    void concealedKongThenReplacementWinPaysEachComponentOnce() {
        final GuiyangRound round = GuiyangRoundTest.deal("D5 C9", "D9 D9 D9 D9 B1 B2 B3 C1 C2 C3 B4 B5 B6 D5");
        GuiyangRoundTest.play(round, new DeclareKong(ActionType.CONCEALED_KONG, Tile.DOTS_9));
        assertEquals(3, round.view().transfers().size());
        assertEquals(6, round.view().seats().getFirst().score());
        GuiyangRoundTest.play(round, Call.WIN);
        final GuiyangWin win = round.view().details().win().orElseThrow();
        assertEquals(GuiyangPattern.PLAIN, win.pattern());
        assertEquals(1, win.beans());
        assertTrue(win.replacement());
        assertEquals(6, win.pointsPerPayer());
        assertEquals(round.result(), round.replay().restore().result());
    }

    @Test
    void concealedKongKeepsItsSlotWithoutRevealingItsFaceUntilSettlement() {
        final GuiyangRound round = GuiyangRoundTest.deal("C9 B9 C1", "D9 D9 D9 D9 B9 B9 B9 D1 D2 D3 B1 B2 B3 C1");
        final Meld hidden = new Meld(MeldType.CONCEALED_KONG, Tile.DOTS_9);
        final Meld exposed = new Meld(MeldType.DISCARD_KONG, Tile.BAMBOO_9);
        round.step(new DeclareKong(ActionType.CONCEALED_KONG, hidden.tile()));
        round.step(new Discard(Tile.CHARACTERS_9));
        GuiyangRoundTest.passRemaining(round);
        assertEquals(List.of(hidden), round.viewFor(0).table().seats().getFirst().melds());
        assertTrue(round.decision().orElseThrow().table().seats().getFirst().melds().isEmpty());

        round.step(new Discard(exposed.tile()));
        while (round.decision().orElseThrow().seat() != 0)
            round.step(Call.PASS);
        round.step(Call.KONG);
        final SeatView spectator = round.view().seats().getFirst();
        assertEquals(List.of(Optional.empty(), Optional.of(exposed)), spectator.meldSlots());
        assertEquals(List.of(exposed), spectator.melds());
        for (int seat = 1; seat < 4; seat++)
            assertEquals(spectator, round.viewFor(seat).table().seats().getFirst());
        final SeatView owner = round.decision().orElseThrow().table().seats().getFirst();
        assertEquals(List.of(hidden, exposed), owner.melds());
        final GuiyangRound restored = round.replay().restore();
        assertEquals(round.view(), restored.view());
        assertEquals(round.decision(), restored.decision());

        round.step(Call.WIN);
        assertEquals(owner.meldSlots(), round.view().seats().getFirst().meldSlots());
        assertEquals(round.view(), round.viewFor(1).table());
        assertTrue(spectator.meldSlots().getFirst().isEmpty());
    }

    @Test
    void aBeanUnlocksAPlainDiscardWin() {
        final GuiyangRound round = GuiyangRoundTest.deal("C9 B9 C8", "D9 D9 D9 D9 B1 B2 B3 C1 C2 C3 B4 B5 B6 D5", "D5");
        GuiyangRoundTest.play(round, new DeclareKong(ActionType.CONCEALED_KONG, Tile.DOTS_9));
        GuiyangRoundTest.play(round, new Discard(Tile.CHARACTERS_9));
        GuiyangRoundTest.passRemaining(round);
        GuiyangRoundTest.play(round, new Discard(Tile.DOTS_5));
        while (round.decision().orElseThrow().seat() != 0)
            GuiyangRoundTest.play(round, Call.PASS);
        GuiyangRoundTest.play(round, Call.WIN);
        final GuiyangWin win = round.view().details().win().orElseThrow();
        assertEquals(GuiyangPattern.PLAIN, win.pattern());
        assertEquals(2, win.pointsPerPayer());
        assertEquals(1, win.claim().orElseThrow().offer().source());
    }

    @Test
    void robbedKongRetainsThePungWithoutPayingForAnUpgrade() {
        final GuiyangRound round = GuiyangRoundTest.deal("B7 B8 B6 C9 D6", "C9", "C9 C9 B9",
                "C1 C2 C3 C1 C2 C3 C4 C5 C6 C7 C8 C5 C5");
        GuiyangRoundTest.play(round, new Discard(Tile.CHARACTERS_9));
        GuiyangRoundTest.play(round, Call.PUNG);
        GuiyangRoundTest.passRemaining(round);
        GuiyangRoundTest.play(round, new Discard(Tile.BAMBOO_9));
        GuiyangRoundTest.passRemaining(round);
        for (final Tile tile : List.of(Tile.BAMBOO_7, Tile.BAMBOO_8, Tile.BAMBOO_6)) {
            GuiyangRoundTest.play(round, new Discard(tile));
            GuiyangRoundTest.passRemaining(round);
        }
        GuiyangRoundTest.play(round, new DeclareKong(ActionType.ADDED_KONG, Tile.CHARACTERS_9));
        assertEquals(List.of(Call.WIN, Call.PASS), round.decision().orElseThrow().legalActions());
        GuiyangRoundTest.play(round, Call.WIN);
        assertEquals(StandardPayment.ROBBING_KONG_WIN, round.view().transfers().getFirst().reason());
        assertEquals(3, round.view().seats().get(1).melds().getFirst().type().size());
        assertEquals(10, round.viewFor(1).hand().size());
        assertEquals(List.of(2), round.result().orElseThrow().winners());
    }

    private static void passRemaining(final GuiyangRound round) {
        while (round.view().offer().isPresent())
            GuiyangRoundTest.play(round, Call.PASS);
    }

    @Test
    void chowOffersAllSequencesOnlyToTheNextSeatAndPreservesTheHandOnPass() {
        final GuiyangSetup setup = GuiyangRoundTest.deal("B1", "D5", "D3 D4 D6 D7", "D4 D6").replay().setup();
        final GuiyangRound round = setup.withActions(Set.of(ActionType.DISCARD, ActionType.CHOW, ActionType.PASS)).start();
        round.step(new Discard(Tile.DOTS_5));
        assertEquals(List.of(Call.CHOW_LOW, Call.CHOW_MIDDLE, Call.CHOW_HIGH, Call.PASS),
                round.viewFor(1).legalActions());
        final GuiyangRound passed = round.replay().restore();
        passed.step(Call.PASS);
        assertEquals(1, passed.decision().orElseThrow().seat());
        assertEquals(Tile.BAMBOO_1, passed.viewFor(1).drawnTile().orElseThrow());
        assertEquals(14, passed.viewFor(1).hand().size());
        assertTrue(passed.view().claims().isEmpty());

        final List<Tile> expected = new ArrayList<>(round.viewFor(1).hand());
        assertTrue(expected.remove(Tile.DOTS_4));
        assertTrue(expected.remove(Tile.DOTS_6));
        round.step(Call.CHOW_MIDDLE);
        assertEquals(expected, round.viewFor(1).hand());
        assertTrue(round.viewFor(1).drawnTile().isEmpty());
        assertEquals(55, round.view().wallSize());
        assertEquals(1, round.decision().orElseThrow().seat());
        assertTrue(round.viewFor(1).legalActions().stream().allMatch(Discard.class::isInstance));
        assertTrue(round.view().transfers().isEmpty());
        final Meld chow = round.view().seats().get(1).melds().getFirst();
        assertEquals(List.of(Tile.DOTS_4, Tile.DOTS_5, Tile.DOTS_6), chow.tiles());
        assertEquals(0, GuiyangHandEvaluator.beans(List.of(chow)));
        assertEquals(round.decision(), round.replay().restore().decision());
    }

    @Test
    void aLaterPungBeatsAChowAndDisablingPassMakesTheClaimRequired() {
        final GuiyangSetup setup = GuiyangRoundTest.deal("B1", "D1", "D2 D3", "D1 D1").replay().setup();
        final GuiyangRound round = setup.withActions(Set.of(ActionType.DISCARD, ActionType.CHOW, ActionType.PUNG)).start();
        round.step(new Discard(Tile.DOTS_1));
        assertEquals(List.of(Call.CHOW_LOW), round.viewFor(1).legalActions());
        assertThrows(IllegalArgumentException.class, () -> round.step(Call.PASS));
        round.step(Call.CHOW_LOW);
        assertEquals(List.of(Call.PUNG), round.viewFor(2).legalActions());
        round.step(Call.PUNG);
        assertTrue(round.view().seats().get(1).melds().isEmpty());
        assertEquals(13, round.viewFor(1).hand().size());
        assertEquals(2, round.decision().orElseThrow().seat());
        assertEquals(Call.PUNG, round.view().claims().getFirst().call());
        assertTrue(Call.CHOW_LOW.chowStart(Tile.DOTS_9).isEmpty());
        assertTrue(Call.CHOW_HIGH.chowStart(Tile.BAMBOO_1).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new Meld(MeldType.CHOW, Tile.DOTS_8));
    }

    @Test
    void chowCountsEveryFaceAndPrecludesAllTriplets() {
        final List<Meld> melds = List.of(new Meld(MeldType.CHOW, Tile.DOTS_1));
        final List<Tile> concealed = List.of(Tile.DOTS_1, Tile.DOTS_1, Tile.DOTS_1,
                Tile.BAMBOO_1, Tile.BAMBOO_1, Tile.BAMBOO_1, Tile.BAMBOO_2, Tile.BAMBOO_2, Tile.BAMBOO_2,
                Tile.DOTS_2, Tile.DOTS_2);
        assertEquals(GuiyangPattern.PLAIN, GuiyangHandEvaluator.INSTANCE.evaluate(concealed, melds).orElseThrow());
        final List<Tile> impossible = List.of(Tile.DOTS_2, Tile.DOTS_2, Tile.DOTS_2,
                Tile.DOTS_2, Tile.DOTS_3, Tile.DOTS_4, Tile.BAMBOO_1, Tile.BAMBOO_1, Tile.BAMBOO_1,
                Tile.BAMBOO_2, Tile.BAMBOO_2);
        assertTrue(GuiyangHandEvaluator.INSTANCE.evaluate(impossible, melds).isEmpty());
    }

    @Test
    void disablingWinsSuppressesBothSelfDrawAndDiscardWin() {
        final GuiyangSetup setup = GuiyangRoundTest.deal("B1", "D1 D2 D3 D4 D5 D6 B1 B2 B3 C1 C2 C3 D8 D8",
                "D1 D1 D1 B3 B3 B3 C4 C4 C4 C6 C6 C6 D8").replay().setup();
        final GuiyangRound regular = setup.start();
        assertTrue(regular.viewFor(0).legalActions().contains(Call.WIN));
        regular.step(new Discard(Tile.DOTS_8));
        assertTrue(regular.viewFor(1).legalActions().contains(Call.WIN));
        final GuiyangRound round = setup.withActions(Set.of(ActionType.DISCARD)).start();
        assertThrows(IllegalArgumentException.class, () -> round.step(Call.WIN));
        round.step(new Discard(Tile.DOTS_8));
        assertTrue(round.view().offer().isEmpty());
        assertEquals(Tile.BAMBOO_1, round.viewFor(1).drawnTile().orElseThrow());
    }

    @Test
    void seededRoundsReplayAndBalanceAcrossDealers() {
        assertThrows(IllegalArgumentException.class, () -> GuiyangRules.GUIYANG_ZHUOJI.start(0, 3, 0));
        int wins = 0;
        for (int seed = 0; seed < 64; seed++) {
            final GuiyangRound round = GuiyangRules.GUIYANG_ZHUOJI.start(seed, 4, seed % 4);
            final SplittableRandom random = new SplittableRandom(seed);
            while (round.decision().isPresent()) {
                final PlayerView<Action, GuiyangDetails> decision = round.decision().orElseThrow();
                assertTrue(decision.revision() < 300);
                final List<Action> choices = decision.legalActions();
                final Action selected = choices.stream().filter(action -> !(action instanceof Discard))
                        .findFirst().orElseGet(() -> choices.get(random.nextInt(choices.size())));
                round.step(decision.seat(), decision.revision(), selected);
            }
            final RoundResult result = round.result().orElseThrow();
            assertTrue(result.winners().size() <= 1);
            wins += result.winners().size();
            assertEquals(0, result.scores().stream().mapToInt(Integer::intValue).sum());
            assertEquals(round.view(), round.replay().restore().view());
            if (result.winners().isEmpty()) {
                assertTrue(round.view().details().chickens().isEmpty());
                assertEquals(0, round.view().wallSize());
            }
        }
        assertTrue(wins > 0 && wins < 64);
    }

    private static void play(final GuiyangRound round, final Action action) {
        final PlayerView<Action, GuiyangDetails> decision = round.decision().orElseThrow();
        assertTrue(decision.legalActions().contains(action), () -> action + " absent for " + decision);
        round.step(decision.seat(), decision.revision(), action);
    }

    /** Reserves the supplied tiles before filling the rest of each hand from a seeded wall. */
    private static GuiyangRound deal(final String draws, final String... hands) {
        final List<Tile> remaining = TileSet.SUITED.shuffled(new SplittableRandom(74));
        final List<Tile> next = GuiyangRoundTest.reserve(remaining, draws);
        final List<List<Tile>> players = new ArrayList<>();
        for (int seat = 0; seat < 4; seat++)
            players.add(seat < hands.length ? GuiyangRoundTest.reserve(remaining, hands[seat]) : new ArrayList<>());
        final List<Tile> order = new ArrayList<>();
        for (int i = 0; i < 53; i++) {
            final List<Tile> player = players.get(i % 4);
            order.add(player.isEmpty() ? remaining.removeLast() : player.removeFirst());
        }
        order.addAll(next);
        order.addAll(remaining);
        return new GuiyangRound(new GuiyangSetup(0, order));
    }

    private static List<Tile> reserve(final List<Tile> remaining, final String names) {
        final List<Tile> selected = new ArrayList<>();
        for (final String name : names.split(" ")) {
            final String suit = switch (name.charAt(0)) {
                case 'D' -> "DOTS";
                case 'C' -> "CHARACTERS";
                case 'B' -> "BAMBOO";
                default -> throw new IllegalArgumentException(name);
            };
            final Tile tile = Tile.valueOf(suit + "_" + name.charAt(1));
            assertTrue(remaining.remove(tile), "Excess tile " + tile);
            selected.add(tile);
        }
        return selected;
    }
}
