package top.focess.mahjong.sichuan.hand;

import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SichuanHandEvaluatorTest {

    @Test
    void winningSequencesNeedConsecutiveRanksInTheSameSuit() {
        final List<Tile> hand = List.of(
                Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_3,
                Tile.DOTS_4, Tile.DOTS_5, Tile.DOTS_6,
                Tile.BAMBOO_6, Tile.BAMBOO_7, Tile.BAMBOO_8,
                Tile.BAMBOO_9, Tile.BAMBOO_9, Tile.BAMBOO_9,
                Tile.DOTS_9);
        final List<Tile> gapped = List.of(
                Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_4,
                Tile.DOTS_5, Tile.DOTS_6, Tile.DOTS_7,
                Tile.BAMBOO_6, Tile.BAMBOO_7, Tile.BAMBOO_8,
                Tile.BAMBOO_9, Tile.BAMBOO_9, Tile.BAMBOO_9,
                Tile.DOTS_9);

        final SichuanHandEvaluator evaluator = new SichuanHandEvaluator(Suit.CHARACTERS);
        assertEquals(1, evaluator.evaluateClaim(hand, List.of(), Tile.DOTS_9).orElseThrow().points());
        assertTrue(evaluator.evaluateClaim(gapped, List.of(), Tile.DOTS_9).isEmpty());
        assertTrue(new SichuanHandEvaluator(Suit.DOTS).evaluateClaim(hand, List.of(), Tile.DOTS_9).isEmpty());
    }

    @Test
    void scoresSevenPairsWithAFourOfAKind() {
        final List<Tile> hand = List.of(
                Tile.DOTS_1, Tile.DOTS_1, Tile.DOTS_1, Tile.DOTS_1,
                Tile.DOTS_3, Tile.DOTS_3, Tile.DOTS_5, Tile.DOTS_5,
                Tile.BAMBOO_1, Tile.BAMBOO_1, Tile.BAMBOO_4, Tile.BAMBOO_4,
                Tile.BAMBOO_9, Tile.BAMBOO_9);

        assertEquals(8, new SichuanHandEvaluator(Suit.CHARACTERS).evaluate(hand, List.of()).orElseThrow().points());
    }

    @Test
    void countsDeclaredKongsAsOneSetAndIncludesTheirTilesInScoring() {
        final List<Meld> melds = List.of(
                new Meld(MeldType.CONCEALED_KONG, Tile.DOTS_1),
                new Meld(MeldType.PUNG, Tile.DOTS_2),
                new Meld(MeldType.DISCARD_KONG, Tile.DOTS_3),
                new Meld(MeldType.PUNG, Tile.DOTS_4));
        final List<Tile> hand = List.of(Tile.DOTS_9);

        final SichuanHandEvaluator evaluator = new SichuanHandEvaluator(Suit.BAMBOO);
        assertEquals(64, evaluator.evaluateClaim(hand, melds, Tile.DOTS_9).orElseThrow().points());
        assertTrue(new SichuanHandEvaluator(Suit.DOTS).evaluateClaim(hand, melds, Tile.DOTS_9).isEmpty());
    }
}
