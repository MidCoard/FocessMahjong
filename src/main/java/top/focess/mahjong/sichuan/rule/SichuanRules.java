package top.focess.mahjong.sichuan.rule;

import top.focess.mahjong.round.MahjongRules;
import top.focess.mahjong.sichuan.RoundSeedVersion;
import top.focess.mahjong.sichuan.SichuanRound;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.scoring.WinBonus;
import top.focess.mahjong.sichuan.scoring.WinScore;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.Set;

/**
 * Sichuan profiles share the same round sequence. Each overrides the policies it changes.
 */
public enum SichuanRules implements MahjongRules<SichuanRound> {
    SICHUAN,
    SICHUAN2 {
        @Override
        int selfDrawPoints(final int handValue) {
            return this.cap(handValue * 2);
        }
    },
    CHENGDU_BLOOD_BATTLE {
        @Override
        public void validateTable(final int playerCount) {
            if (playerCount != 4)
                throw new IllegalArgumentException("Chengdu Blood Battle requires four seats");
        }

        @Override
        public boolean mustWin(final int wallSize) {
            return wallSize < 4;
        }

        @Override
        public int passedWinValue(final WinScore score) {
            return score.uncappedHandValue();
        }

        @Override
        public boolean canUpgradePung(final Tile tile, final @Nullable Tile drawnTile) {
            return tile == drawnTile;
        }

        @Override
        public boolean hasExtendedSettlements() {
            return true;
        }
    };

    @Override
    public int defaultPlayerCount() {
        return 4;
    }

    /** The deal format used by this profile's seeded factory. */
    public RoundSeedVersion seedVersion() {
        return RoundSeedVersion.FULL_64_V2;
    }

    @Override
    public SichuanRound start(final long seed, final int playerCount, final int dealer) {
        return SichuanRound.start(seed, this, playerCount, dealer, this.seedVersion());
    }

    /** Checks the number of seats supported by this profile. */
    public void validateTable(final int playerCount) {
        if (playerCount < 2 || playerCount > 4)
            throw new IllegalArgumentException("A Sichuan round needs two to four seats");
    }

    /** Caps the hand value before the self-draw adjustment. */
    public int cap(final int handValue) {
        return Math.min(16, handValue);
    }

    int selfDrawPoints(final int handValue) {
        return handValue + 1;
    }

    /** Applies situational bonuses, the cap and the self-draw adjustment. */
    public WinScore scoreWin(final HandScore hand, final Set<WinBonus> bonuses, final boolean selfDraw) {
        final int value = this.cap(hand.points() * (1 << bonuses.size()));
        return new WinScore(hand, bonuses, value, selfDraw ? this.selfDrawPoints(value) : value);
    }

    /** Whether an available win is mandatory with this many tiles left. */
    public boolean mustWin(final int wallSize) {
        return false;
    }

    /** Value a subsequent offer must exceed after passing a win. */
    public int passedWinValue(final WinScore score) {
        return score.pointsPerPayer();
    }

    /** Whether a held tile may upgrade a pung given the current draw, if any. */
    public boolean canUpgradePung(final Tile tile, final @Nullable Tile drawnTile) {
        return true;
    }

    /** Whether to transfer kong income and check hands at wall exhaustion. */
    public boolean hasExtendedSettlements() {
        return false;
    }
}
