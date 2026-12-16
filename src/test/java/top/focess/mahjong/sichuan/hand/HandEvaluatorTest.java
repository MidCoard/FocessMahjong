package top.focess.mahjong.sichuan.hand;

import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HandEvaluatorTest {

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

        assertEquals(1, HandEvaluator.evaluateClaim(hand, List.of(), Suit.CHARACTERS, Tile.DOTS_9).map(HandScore::points).orElse(0));
        assertEquals(0, HandEvaluator.evaluateClaim(gapped, List.of(), Suit.CHARACTERS, Tile.DOTS_9).map(HandScore::points).orElse(0));
        assertEquals(0, HandEvaluator.evaluateClaim(hand, List.of(), Suit.DOTS, Tile.DOTS_9).map(HandScore::points).orElse(0));
    }

    @Test
    void scoresSevenPairsWithAFourOfAKind() {
        final List<Tile> hand = List.of(
                Tile.DOTS_1, Tile.DOTS_1, Tile.DOTS_1, Tile.DOTS_1,
                Tile.DOTS_3, Tile.DOTS_3, Tile.DOTS_5, Tile.DOTS_5,
                Tile.BAMBOO_1, Tile.BAMBOO_1, Tile.BAMBOO_4, Tile.BAMBOO_4,
                Tile.BAMBOO_9, Tile.BAMBOO_9);

        assertEquals(8, HandEvaluator.evaluate(hand, List.of(), Suit.CHARACTERS).orElseThrow().points());
    }

    @Test
    void countsDeclaredKongsAsOneSetAndIncludesTheirTilesInScoring() {
        final List<Meld> melds = List.of(
                new Meld(MeldType.CONCEALED_KONG, Tile.DOTS_1),
                new Meld(MeldType.PUNG, Tile.DOTS_2),
                new Meld(MeldType.DISCARD_KONG, Tile.DOTS_3),
                new Meld(MeldType.PUNG, Tile.DOTS_4));
        final List<Tile> hand = List.of(Tile.DOTS_9);

        assertEquals(64, HandEvaluator.evaluateClaim(hand, melds, Suit.BAMBOO, Tile.DOTS_9).map(HandScore::points).orElse(0));
        assertEquals(0, HandEvaluator.evaluateClaim(hand, melds, Suit.DOTS, Tile.DOTS_9).map(HandScore::points).orElse(0));
    }
}
