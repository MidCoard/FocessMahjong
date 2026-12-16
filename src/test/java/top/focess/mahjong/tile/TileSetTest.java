package top.focess.mahjong.tile;

import top.focess.mahjong.sichuan.rule.SichuanRules;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TileSetTest {

    @Test
    void inventoriesDistinguishNumberedTilesHonorsAndBonusTiles() {
        assertEquals(108, TileSet.SUITED.tiles().size());
        assertEquals(136, TileSet.STANDARD.tiles().size());
        assertEquals(144, TileSet.WITH_FLOWERS.tiles().size());
        assertEquals(42, TileSet.WITH_FLOWERS.tiles().stream().distinct().count());
        for (final TileFace face : TileSet.WITH_FLOWERS.tiles()) {
            assertEquals(face instanceof Tile ? 4 : 0, TileSet.SUITED.copiesOf(face));
            assertEquals(face instanceof BonusTile ? 0 : 4, TileSet.STANDARD.copiesOf(face));
            assertEquals(face instanceof BonusTile ? 1 : 4, TileSet.WITH_FLOWERS.copiesOf(face));
        }
        assertEquals(28, TileSet.STANDARD.tiles().stream().filter(HonorTile.class::isInstance).count());
        assertThrows(UnsupportedOperationException.class, () -> TileSet.STANDARD.tiles().clear());
    }

    @Test
    void wallValidationChecksCopiesEvenWhenTheLengthMatches() {
        final List<TileFace> wall = TileSet.WITH_FLOWERS.shuffled(new SplittableRandom(42));
        TileSet.WITH_FLOWERS.validateWall(wall);
        wall.set(wall.indexOf(Season.WINTER), Flower.PLUM);
        assertThrows(IllegalArgumentException.class, () -> TileSet.WITH_FLOWERS.validateWall(wall));
        final List<TileFace> suited = new ArrayList<>(TileSet.SUITED.tiles());
        suited.set(0, Wind.NORTH);
        assertThrows(IllegalArgumentException.class, () -> TileSet.SUITED.validateWall(suited));
    }

    @Test
    void sichuanProfilesStillDealOnlyNumberedTiles() {
        for (final SichuanRules rules : SichuanRules.values()) {
            assertSame(TileSet.SUITED, rules.tileSet());
            final List<Tile> order = rules.start(42, 4, 0).replay().setup().drawOrder();
            TileSet.SUITED.validateWall(order);
        }
    }

    @Test
    void replacesConsecutiveBonusesFromTheBackAndKeepsHonorsInHand() {
        final Deque<TileFace> wall = new ArrayDeque<>(List.of(
                Flower.BAMBOO, Dragon.RED, Tile.BAMBOO_1, Wind.EAST, Season.SPRING));
        final FlowerDraw first = FlowerDraw.draw(wall);
        assertEquals(List.of(Flower.BAMBOO, Season.SPRING), first.exposed());
        assertEquals(Wind.EAST, first.tile().orElseThrow());
        final FlowerDraw second = FlowerDraw.draw(wall);
        assertTrue(second.exposed().isEmpty());
        assertEquals(Dragon.RED, second.tile().orElseThrow());
        assertEquals(List.of(Tile.BAMBOO_1), List.copyOf(wall));
    }

    @Test
    void exhaustingReplacementsRetainsTheFlowersWithoutInventingATile() {
        final Deque<TileFace> wall = new ArrayDeque<>(List.of(Flower.PLUM, Season.WINTER));
        final FlowerDraw draw = FlowerDraw.draw(wall);
        assertTrue(draw.tile().isEmpty());
        assertEquals(List.of(Flower.PLUM, Season.WINTER), draw.exposed());
        assertTrue(wall.isEmpty());
    }
}
