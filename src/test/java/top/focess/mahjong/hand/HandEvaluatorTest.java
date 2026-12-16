package top.focess.mahjong.hand;

import top.focess.mahjong.guiyang.hand.GuiyangHandEvaluator;
import top.focess.mahjong.guiyang.scoring.GuiyangPattern;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.hand.SichuanHandEvaluator;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandEvaluatorTest {

    @Test
    void aPlainWaitCanBeDrawnInBothFamiliesButOnlyClaimedInGuiyangWithABean() {
        final List<Tile> hand = List.of(
                Tile.DOTS_1, Tile.DOTS_2, Tile.DOTS_3,
                Tile.DOTS_4, Tile.DOTS_5, Tile.DOTS_6,
                Tile.BAMBOO_1, Tile.BAMBOO_2, Tile.BAMBOO_3,
                Tile.DOTS_9);
        final List<Meld> pung = List.of(new Meld(MeldType.PUNG, Tile.BAMBOO_9));
        final List<Meld> kong = List.of(new Meld(MeldType.CONCEALED_KONG, Tile.BAMBOO_9));
        final HandEvaluator<HandScore> sichuan = new SichuanHandEvaluator(Suit.CHARACTERS);
        final HandEvaluator<GuiyangPattern> guiyang = GuiyangHandEvaluator.INSTANCE;

        assertEquals(sichuan.waits(hand, pung).keySet(), guiyang.waits(hand, pung).keySet());
        assertEquals(1, sichuan.evaluateClaim(hand, pung, Tile.DOTS_9).orElseThrow().points());
        assertTrue(guiyang.isReady(hand, pung));
        assertEquals(GuiyangPattern.PLAIN, guiyang.waits(hand, pung).get(Tile.DOTS_9));
        assertTrue(guiyang.evaluateClaim(hand, pung, Tile.DOTS_9).isEmpty());
        assertEquals(GuiyangPattern.PLAIN, guiyang.evaluateClaim(hand, kong, Tile.DOTS_9).orElseThrow());
        assertFalse(new SichuanHandEvaluator(Suit.BAMBOO).isReady(hand, pung));
    }

    @Test
    void aMissingSuitInOnlyTheDeclaredSetsStillPreventsASichuanWin() {
        final List<Tile> hand = List.of(Tile.DOTS_9);
        final List<Meld> melds = List.of(
                new Meld(MeldType.PUNG, Tile.DOTS_1), new Meld(MeldType.PUNG, Tile.DOTS_2),
                new Meld(MeldType.PUNG, Tile.DOTS_3), new Meld(MeldType.PUNG, Tile.BAMBOO_1));
        final HandEvaluator<HandScore> sichuan = new SichuanHandEvaluator(Suit.BAMBOO);
        assertTrue(sichuan.waits(hand, melds).isEmpty());
        assertTrue(sichuan.evaluateClaim(hand, melds, Tile.DOTS_9).isEmpty());
        assertEquals(GuiyangPattern.ALL_TRIPLETS,
                GuiyangHandEvaluator.INSTANCE.evaluateClaim(hand, melds, Tile.DOTS_9).orElseThrow());
    }

    @Test
    void aFamilyCanAddAWinningShapeWithoutBypassingSizeOrCopyLimits() {
        // Test-only rule awarding a win for all four copies of one dot, regardless of the other sets.
        final HandEvaluator<Integer> evaluator = new HandEvaluator<>() {
            @Override
            protected Optional<Integer> score(final HandAnalysis hand) {
                if (hand.copiesOf(Tile.DOTS_1) >= 4)
                    return Optional.of(10);
                return hand.pattern().map(pattern -> 1);
            }
        };
        final List<Meld> melds = List.of(new Meld(MeldType.PUNG, Tile.DOTS_1));
        final List<Tile> hand = List.of(Tile.DOTS_2, Tile.DOTS_4, Tile.DOTS_6, Tile.DOTS_8,
                Tile.BAMBOO_1, Tile.BAMBOO_3, Tile.BAMBOO_5, Tile.BAMBOO_7, Tile.BAMBOO_9, Tile.CHARACTERS_1);
        assertFalse(GuiyangHandEvaluator.INSTANCE.isReady(hand, melds));
        assertTrue(evaluator.isReady(hand, melds));
        assertEquals(10, evaluator.waits(hand, melds).get(Tile.DOTS_1));
        assertEquals(10, evaluator.evaluateClaim(hand, melds, Tile.DOTS_1).orElseThrow());
        assertTrue(evaluator.evaluateClaim(hand.subList(1, hand.size()), melds, Tile.DOTS_1).isEmpty());

        final List<Meld> kong = List.of(new Meld(MeldType.ADDED_KONG, Tile.DOTS_1));
        assertTrue(evaluator.evaluateClaim(hand, kong, Tile.DOTS_1).isEmpty());
        assertFalse(evaluator.waits(hand, kong).containsKey(Tile.DOTS_1));
    }
}
