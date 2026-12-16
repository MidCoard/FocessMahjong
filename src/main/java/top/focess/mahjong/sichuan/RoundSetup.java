package top.focess.mahjong.sichuan;

import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.tile.Tile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * The complete starting configuration of a round. The draw order includes the initial deal.
 * Only the round owner should have access while play is in progress.
 */
public record RoundSetup(SichuanRules rules, int playerCount, int dealer, int exchangeOffset, List<Tile> drawOrder) {

    public RoundSetup {
        Objects.requireNonNull(rules, "rules");
        RoundSetup.validateSeats(rules, playerCount, dealer);
        if (exchangeOffset < 1 || exchangeOffset >= playerCount)
            throw new IllegalArgumentException("Exchange offset must move tiles to another seat");

        drawOrder = List.copyOf(drawOrder);
        final int[] copies = new int[Tile.values().length];
        for (final Tile tile : drawOrder)
            copies[tile.ordinal()]++;
        for (final int count : copies)
            if (count != 4)
                throw new IllegalArgumentException("The wall must contain exactly four copies of each tile");
    }

    /**
     * Builds the shuffled setup used by the seeded entry points.
     */
    static RoundSetup shuffled(final long seed, final SichuanRules rules, final int playerCount, final int dealer,
                               final RoundSeedVersion seedVersion) {
        RoundSetup.validateSeats(rules, playerCount, dealer);
        final RandomGenerator random = seedVersion.generator(seed);
        final List<Tile> tiles = new ArrayList<>(108);
        for (final Tile tile : Tile.values())
            for (int copy = 0; copy < 4; copy++)
                tiles.add(tile);
        Collections.shuffle(tiles, random);
        return new RoundSetup(rules, playerCount, dealer, 1 + random.nextInt(playerCount - 1), tiles.reversed());
    }

    private static void validateSeats(final SichuanRules rules, final int playerCount, final int dealer) {
        rules.validateTable(playerCount);
        Objects.checkIndex(dealer, playerCount);
    }
}
