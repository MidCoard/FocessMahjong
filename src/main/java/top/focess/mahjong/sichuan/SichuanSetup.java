package top.focess.mahjong.sichuan;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.round.RoundSeedVersion;
import top.focess.mahjong.round.SuitedSetup;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The complete starting configuration of a round. The draw order includes the initial deal.
 * Only the round owner should have access while play is in progress.
 */
public record SichuanSetup(SichuanRules rules, int playerCount, int dealer, int exchangeOffset,
                            List<Tile> drawOrder, Set<ActionType> actions) implements SuitedSetup<SichuanRound> {

    public SichuanSetup(final SichuanRules rules, final int playerCount, final int dealer, final int exchangeOffset,
                            final List<Tile> drawOrder) {
        this(rules, playerCount, dealer, exchangeOffset, drawOrder, rules.actions());
    }

    @Override
    public SichuanSetup withActions(final Set<ActionType> actions) {
        return new SichuanSetup(this.rules, this.playerCount, this.dealer, this.exchangeOffset, this.drawOrder, actions);
    }

    public SichuanSetup {
        actions = ActionType.validated(actions);
        drawOrder = SuitedSetup.validatedWall(rules, playerCount, dealer, drawOrder);
        if (exchangeOffset < 1 || exchangeOffset >= playerCount)
            throw new IllegalArgumentException("Exchange offset must move tiles to another seat");
    }

    @Override
    public SichuanRound start() {
        return new SichuanRound(this);
    }

    /**
     * Builds the shuffled setup used by the seeded entry points.
     */
    public static SichuanSetup shuffled(final long seed, final SichuanRules rules, final int playerCount,
                                        final int dealer, final RoundSeedVersion seedVersion) {
        rules.validateTable(playerCount);
        final RandomGenerator random = seedVersion.generator(seed);
        final List<Tile> tiles = rules.tileSet().shuffled(random);
        // Both seeded deal formats draw from the end of the shuffled list.
        return new SichuanSetup(rules, playerCount, dealer, 1 + random.nextInt(playerCount - 1), tiles.reversed());
    }
}
