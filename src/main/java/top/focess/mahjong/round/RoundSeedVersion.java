package top.focess.mahjong.round;

import java.util.Random;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/**
 * Selects how a seed is turned into a deal and exchange direction.
 */
public enum RoundSeedVersion {
    LEGACY_48_V1,
    FULL_64_V2;

    /**
     * Creates the generator for the selected seeded deal format.
     */
    public RandomGenerator generator(final long seed) {
        return switch (this) {
            case LEGACY_48_V1 -> new Random(seed);
            case FULL_64_V2 -> new SplittableRandom(seed);
        };
    }
}
