package top.focess.mahjong.round;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.action.DeclareMissingSuit;
import top.focess.mahjong.action.Discard;
import top.focess.mahjong.action.ExchangeTiles;
import top.focess.mahjong.action.PlayAction;
import top.focess.mahjong.guiyang.GuiyangRound;
import top.focess.mahjong.guiyang.GuiyangSetup;
import top.focess.mahjong.guiyang.view.GuiyangDetails;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.opening.MissingSuitDeclarations;
import top.focess.mahjong.round.opening.OpeningExchange;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.scoring.StandardPayment;
import top.focess.mahjong.sichuan.SichuanRound;
import top.focess.mahjong.sichuan.SichuanSetup;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.view.SichuanDetails;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;
import top.focess.mahjong.tile.TileSet;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitedRoundTest {

    @Test
    void identicalKongAndReplacementDrawUseDifferentPaymentsAndEndConditions() {
        final List<Tile> wall = SuitedRoundTest.wall();
        final SichuanRound sichuan = SuitedRoundTest.openSichuan(wall);
        final GuiyangRound guiyang = new GuiyangRound(new GuiyangSetup(0, wall));
        for (int seat = 0; seat < 4; seat++)
            assertEquals(guiyang.viewFor(seat).hand(), sichuan.viewFor(seat).hand());

        final Discard discard = new Discard(Tile.BAMBOO_9);
        sichuan.step(0, 8, discard);
        guiyang.step(0, 0, discard);
        assertEquals(sichuan.view().offer(), guiyang.view().offer());
        assertTrue(sichuan.view().actingSeat().isEmpty());
        assertTrue(guiyang.view().actingSeat().isEmpty());
        assertEquals(List.of(Call.KONG, Call.PUNG, Call.PASS), sichuan.viewFor(1).legalActions());
        assertEquals(sichuan.viewFor(1).legalActions(), guiyang.viewFor(1).legalActions());

        final SichuanRound restoredSichuan = sichuan.replay().restore();
        final GuiyangRound restoredGuiyang = guiyang.replay().restore();
        assertEquals(sichuan.decision(), restoredSichuan.decision());
        assertEquals(guiyang.decision(), restoredGuiyang.decision());
        restoredSichuan.step(1, 9, Call.KONG);
        restoredGuiyang.step(1, 1, Call.KONG);
        final PlayerView<Action, SichuanDetails> first = restoredSichuan.decision().orElseThrow();
        final PlayerView<PlayAction, GuiyangDetails> second = restoredGuiyang.decision().orElseThrow();
        assertEquals(first.hand(), second.hand());
        assertEquals(Optional.of(Tile.BAMBOO_4), first.drawnTile());
        assertEquals(first.drawnTile(), second.drawnTile());
        assertEquals(54, first.table().wallSize());
        assertEquals(first.table().wallSize(), second.table().wallSize());
        assertTrue(restoredSichuan.viewFor(0).drawnTile().isEmpty());
        assertTrue(restoredGuiyang.viewFor(0).drawnTile().isEmpty());
        final List<Meld> expected = List.of(new Meld(MeldType.DISCARD_KONG, Tile.BAMBOO_9));
        assertEquals(expected, first.table().seats().get(1).melds());
        assertEquals(expected, second.table().seats().get(1).melds());
        assertEquals(2, first.table().seats().get(1).score());
        assertEquals(1, second.table().seats().get(1).score());
        assertEquals(StandardPayment.DISCARD_KONG, first.table().transfers().getFirst().reason());
        assertEquals(StandardPayment.DISCARD_KONG, second.table().transfers().getFirst().reason());

        restoredSichuan.step(Call.WIN);
        restoredGuiyang.step(Call.WIN);
        assertEquals(2, restoredSichuan.decision().orElseThrow().seat());
        assertTrue(restoredSichuan.view().seats().get(1).hasWon());
        assertTrue(restoredGuiyang.decision().isEmpty());
        assertTrue(restoredGuiyang.view().seats().get(1).hasWon());
        assertEquals(1, restoredGuiyang.result().orElseThrow().nextDealer());
        assertEquals(List.of(1), restoredGuiyang.result().orElseThrow().winners());
        assertTrue(restoredGuiyang.view().details().win().orElseThrow().replacement());
    }

    @Test
    void invalidRepliesCannotAdvanceTheLogOrChangeThePendingDecision() {
        final List<Tile> wall = SuitedRoundTest.wall();
        final SichuanRound sichuan = SuitedRoundTest.openSichuan(wall);
        final GuiyangRound guiyang = new GuiyangRound(new GuiyangSetup(0, wall));
        final Discard discard = new Discard(Tile.BAMBOO_9);
        sichuan.step(discard);
        guiyang.step(discard);
        final PlayerView<Action, SichuanDetails> first = sichuan.decision().orElseThrow();
        final PlayerView<PlayAction, GuiyangDetails> second = guiyang.decision().orElseThrow();
        assertThrows(IllegalStateException.class, () -> sichuan.step(1, 8, Call.PUNG));
        assertThrows(IllegalStateException.class, () -> guiyang.step(1, 0, Call.PUNG));
        assertThrows(IllegalArgumentException.class, () -> sichuan.step(2, 9, Call.PUNG));
        assertThrows(IllegalArgumentException.class, () -> guiyang.step(2, 1, Call.PUNG));
        assertThrows(IllegalArgumentException.class, () -> sichuan.step(Call.WIN));
        assertThrows(IllegalArgumentException.class, () -> guiyang.step(Call.WIN));
        assertEquals(first, sichuan.replay().restore().decision().orElseThrow());
        assertEquals(second, guiyang.replay().restore().decision().orElseThrow());
        assertEquals(first, sichuan.decision().orElseThrow());
        assertEquals(second, guiyang.decision().orElseThrow());
    }

    @Test
    void guiyangReplayChecksTheRecordedSeatEvenWhenTheActionIsLegal() {
        final GuiyangSetup setup = new GuiyangSetup(0, SuitedRoundTest.wall());
        final GuiyangRound round = setup.start();
        final PlayAction discard = new Discard(Tile.BAMBOO_9);
        round.step(discard);
        final RoundReplay<PlayAction, GuiyangRound, GuiyangSetup> replay = round.replay();
        assertEquals(List.of(new RoundAction<>(0, discard)), replay.actions());
        assertThrows(UnsupportedOperationException.class, () -> replay.actions().clear());
        final RoundReplay<PlayAction, GuiyangRound, GuiyangSetup> wrongSeat =
                new RoundReplay<>(setup, List.of(new RoundAction<>(2, discard)));
        assertThrows(IllegalArgumentException.class, wrongSeat::restore);
        assertEquals(round.decision(), replay.restore().decision());
    }

    @Test
    void openingModulesHidePartialChoicesAndRejectInvalidSubmissionsWithoutAdvancing() {
        final PlayerHand first = new PlayerHand();
        final PlayerHand second = new PlayerHand();
        final ExchangeTiles dots = new ExchangeTiles(List.of(Tile.DOTS_1, Tile.DOTS_1, Tile.DOTS_2));
        final ExchangeTiles bamboo = new ExchangeTiles(List.of(Tile.BAMBOO_3, Tile.BAMBOO_4, Tile.BAMBOO_5));
        dots.tiles().forEach(first::draw);
        bamboo.tiles().forEach(second::draw);
        final OpeningExchange exchange = new OpeningExchange(List.of(first, second), 1);
        assertThrows(IllegalArgumentException.class, () -> exchange.submit(1, bamboo));
        exchange.submit(0, dots);
        assertThrows(IllegalArgumentException.class, () -> exchange.submit(1, dots));
        assertEquals(dots.tiles(), first.concealed());
        assertEquals(List.of(bamboo), exchange.choices());
        assertTrue(exchange.visibleOffset().isEmpty());
        exchange.submit(1, bamboo);
        assertEquals(1, exchange.visibleOffset().orElseThrow());
        assertEquals(bamboo.tiles(), first.concealed());
        assertEquals(dots.tiles(), second.concealed());
        assertTrue(exchange.choices().isEmpty());

        final MissingSuitDeclarations declarations = new MissingSuitDeclarations(2);
        declarations.submit(0, new DeclareMissingSuit(Suit.DOTS));
        assertThrows(IllegalArgumentException.class, () -> declarations.submit(0, new DeclareMissingSuit(Suit.BAMBOO)));
        assertTrue(declarations.visible().isEmpty());
        declarations.submit(1, new DeclareMissingSuit(Suit.CHARACTERS));
        assertEquals(List.of(Suit.DOTS, Suit.CHARACTERS), declarations.visible());
        assertThrows(UnsupportedOperationException.class, () -> declarations.visible().clear());
        assertTrue(declarations.choices().isEmpty());
    }

    private static SichuanRound openSichuan(final List<Tile> wall) {
        final SichuanRound round = new SichuanSetup(SichuanRules.SICHUAN, 4, 0, 1, wall).start();
        // The same exchange at all seats leaves the deal unchanged.
        for (int seat = 0; seat < 4; seat++)
            round.step(new ExchangeTiles(List.of(Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_3)));
        for (int seat = 0; seat < 4; seat++)
            round.step(new DeclareMissingSuit(Suit.CHARACTERS));
        return round;
    }

    private static List<Tile> wall() {
        final List<Tile> ordinary = List.of(Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_3, Tile.DOTS_4, Tile.DOTS_5,
                Tile.DOTS_6, Tile.DOTS_7, Tile.DOTS_8, Tile.DOTS_9, Tile.BAMBOO_1, Tile.BAMBOO_2,
                Tile.BAMBOO_5, Tile.BAMBOO_6);
        final List<Tile> claimant = List.of(Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_3, Tile.DOTS_4, Tile.DOTS_5,
                Tile.DOTS_6, Tile.BAMBOO_1, Tile.BAMBOO_2, Tile.BAMBOO_3, Tile.BAMBOO_4,
                Tile.BAMBOO_9, Tile.BAMBOO_9, Tile.BAMBOO_9);
        final List<Tile> order = new ArrayList<>();
        for (int index = 0; index < 13; index++)
            for (int seat = 0; seat < 4; seat++)
                order.add((seat == 1 ? claimant : ordinary).get(index));
        order.add(Tile.BAMBOO_9);
        order.add(Tile.BAMBOO_4);
        final List<Tile> remaining = new ArrayList<>(TileSet.SUITED.tiles());
        for (final Tile tile : order)
            assertTrue(remaining.remove(tile));
        order.addAll(remaining);
        return List.copyOf(order);
    }
}
