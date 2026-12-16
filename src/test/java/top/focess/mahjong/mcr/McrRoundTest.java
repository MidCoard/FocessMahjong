package top.focess.mahjong.mcr;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.tile.Flower;
import top.focess.mahjong.tile.Tile;
import top.focess.mahjong.tile.TileFace;
import top.focess.mahjong.tile.TileSet;
import top.focess.mahjong.tile.Wind;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McrRoundTest {

    private static final List<McrMove> PASS = List.of(McrMove.PASS, McrMove.PASS, McrMove.PASS, McrMove.PASS);

    @Test
    void aResponseBelowEightFanCannotWinAndDoesNotAdvanceTheWall() {
        final McrRound round = new McrRound(TileSet.STANDARD.tiles(), 0,
                (packs, hand, tile, seat, wind, draw, fourth, kong, last) -> List.of(new McrFan("混一色", 6, 1),
                        new McrFan("幺九刻", 1, 1)));
        assertFalse(round.legalActions(0).contains(McrMove.WIN));
        assertThrows(IllegalArgumentException.class, () -> round.step(McrRoundTest.PASS));
        assertEquals(20, round.remaining(0));
        assertEquals(21, round.remaining(1));
        final TileFace first = round.tile();
        final McrMove discard = new McrMove(ActionType.DISCARD, null, first);
        round.step(List.of(discard, McrMove.PASS, McrMove.PASS, McrMove.PASS));
        assertEquals(McrRound.Event.DISCARD, round.event());
        assertThrows(IllegalArgumentException.class, () ->
                round.step(List.of(McrMove.PASS, McrMove.WIN, McrMove.PASS, McrMove.PASS)));
        round.step(McrRoundTest.PASS);
        assertEquals(1, round.source());
        assertEquals(20, round.remaining(1));
        assertEquals(TileSet.STANDARD.tiles().get(54), round.tile());
    }

    @Test
    void nearerWinnerBeatsSimultaneousWinAndPaysFromTheDiscarder() {
        final McrRound round = new McrRound(TileSet.STANDARD.tiles(), 1,
                (packs, hand, tile, seat, wind, draw, fourth, kong, last) -> draw ? List.of()
                        : List.of(new McrFan("混一色", 6, 1), new McrFan("幺九刻", 1, 2)));
        final McrMove discard = new McrMove(ActionType.DISCARD, null, round.tile());
        round.step(List.of(discard, McrMove.PASS, McrMove.PASS, McrMove.PASS));
        round.step(List.of(McrMove.PASS, McrMove.WIN, McrMove.WIN, McrMove.PASS));
        final McrResult result = round.result().orElseThrow();
        assertEquals(8, result.fan());
        assertEquals(new McrFan("幺九刻", 1, 2), result.breakdown().get(1));
        assertEquals(1, result.winner().orElseThrow());
        assertEquals(0, result.discarder().orElseThrow());
        assertEquals(List.of(-16, 32, -8, -8), result.scores());
        for (int seat = 0; seat < 4; seat++) {
            assertEquals(Set.of(), round.legalActions(seat));
            assertEquals(-2, round.fan(seat));
        }
        assertThrows(IndexOutOfBoundsException.class, () -> round.fan(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> round.legalActions(4));
    }

    @Test
    void concealedKongUsesSameSegmentAndReplacementWinPaysThreeTimes() {
        final McrRound round = new McrRound(TileSet.STANDARD.tiles(), 3,
                (packs, hand, tile, seat, wind, draw, fourth, kong, last) -> kong && draw
                        ? List.of(new McrFan("杠上开花", 8, 1), new McrFan("不求人", 4, 1)) : List.of());
        final McrMove kong = round.legalActions(0).stream()
                .filter(move -> move.type() == ActionType.CONCEALED_KONG).findFirst().orElseThrow();
        round.step(List.of(kong, McrMove.PASS, McrMove.PASS, McrMove.PASS));
        assertEquals(McrRound.Event.KONG, round.event());
        round.step(McrRoundTest.PASS);
        assertEquals(19, round.remaining(0));
        assertEquals(TileSet.STANDARD.tiles().get(19), round.tile());
        round.step(List.of(McrMove.WIN, McrMove.PASS, McrMove.PASS, McrMove.PASS));
        assertEquals(List.of(60, -20, -20, -20), round.result().orElseThrow().scores());
        assertTrue(round.result().orElseThrow().discarder().isEmpty());
        assertTrue(round.deal().get(3).contains(Wind.NORTH));
    }

    @Test
    void malformedResponsesCannotEnterTheMoveVocabulary() {
        assertThrows(IllegalArgumentException.class, () -> new McrMove(ActionType.PUNG, null, null));
        assertThrows(IllegalArgumentException.class, () -> new McrMove(ActionType.CHOW, Wind.WEST, Tile.DOTS_5));
        assertThrows(IllegalArgumentException.class, () -> new McrMove(ActionType.CHOW, Tile.DOTS_1, Wind.WEST));
        assertThrows(IllegalArgumentException.class, () -> new McrMove(ActionType.EXCHANGE_TILES, null, null));
        assertThrows(IllegalArgumentException.class, () -> new McrMove(ActionType.PASS, null, Wind.NORTH));
        assertThrows(IllegalArgumentException.class, () -> new McrMove(ActionType.DISCARD, null, Flower.PLUM));
    }

    @Test
    void anHonorPungCanBeUpgradedWithEitherARetainedTileOrANewDraw() {
        final McrMove held = new McrMove(ActionType.DELAYED_KONG, Wind.EAST, null);
        final McrMove drawn = new McrMove(ActionType.ADDED_KONG, Wind.EAST, null);
        for (final boolean retained : List.of(true, false)) {
            final List<TileFace> wall = new ArrayList<>(TileSet.STANDARD.tiles());
            // Move the four east winds to the dealer's draw, two in seat one's hand,
            // and the fourth either in that hand or on top of seat one's remaining wall.
            Collections.swap(wall, 108, 20);
            Collections.swap(wall, 109, 67);
            Collections.swap(wall, 110, 66);
            Collections.swap(wall, 111, retained ? 65 : 54);
            final McrRound round = new McrRound(wall, 0,
                    (packs, hand, tile, seat, wind, draw, fourth, kong, last) -> List.of());
            round.step(List.of(new McrMove(ActionType.DISCARD, null, Wind.EAST), McrMove.PASS,
                    McrMove.PASS, McrMove.PASS));
            round.step(List.of(McrMove.PASS, new McrMove(ActionType.PUNG, null, Tile.BAMBOO_7),
                    McrMove.PASS, McrMove.PASS));
            round.step(McrRoundTest.PASS);
            for (final int seat : List.of(2, 3, 0)) {
                final List<McrMove> replies = new ArrayList<>(McrRoundTest.PASS);
                replies.set(seat, new McrMove(ActionType.DISCARD, null, round.tile()));
                round.step(replies);
                round.step(McrRoundTest.PASS);
            }
            assertEquals(retained, round.legalActions(1).contains(held));
            assertEquals(!retained, round.legalActions(1).contains(drawn));
            round.step(List.of(McrMove.PASS, retained ? held : drawn, McrMove.PASS, McrMove.PASS));
            assertEquals(McrRound.Event.UPGRADE, round.event());
            assertEquals(MeldType.PUNG, round.packs(1).getFirst().type());
            round.step(McrRoundTest.PASS);
            assertEquals(MeldType.ADDED_KONG, round.packs(1).getFirst().type());
            assertEquals(1, round.source());
            assertEquals(19, round.remaining(1));
        }
    }
}
