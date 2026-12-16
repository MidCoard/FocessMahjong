package top.focess.mahjong.sichuan.rule;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.round.SuitedRules;
import top.focess.mahjong.sichuan.SichuanRound;
import top.focess.mahjong.sichuan.SichuanSetup;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.scoring.WinBonus;
import top.focess.mahjong.sichuan.scoring.WinScore;

import java.util.Set;

/**
 * Sichuan profiles share the same round sequence. Each overrides the policies it changes.
 */
public enum SichuanRules implements SuitedRules<SichuanRound> {
    SICHUAN(false),
    SICHUAN2(false) {
        @Override
        int selfDrawPoints(final int handValue) {
            return this.cap(handValue * 2);
        }
    },
    CHENGDU_BLOOD_BATTLE(true);

    private static final Set<ActionType> ACTIONS = Set.of(ActionType.EXCHANGE_TILES, ActionType.DECLARE_MISSING_SUIT,
            ActionType.DISCARD, ActionType.WIN, ActionType.PASS, ActionType.PUNG, ActionType.DISCARD_KONG,
            ActionType.CONCEALED_KONG, ActionType.ADDED_KONG, ActionType.DELAYED_KONG);

    private final boolean chengdu;

    SichuanRules(final boolean chengdu) {
        this.chengdu = chengdu;
    }

    @Override
    public Set<ActionType> actions() {
        return SichuanRules.ACTIONS;
    }

    @Override
    public SichuanSetup setup(final long seed, final int playerCount, final int dealer) {
        return SichuanSetup.shuffled(seed, this, playerCount, dealer, this.seedVersion());
    }

    /** Checks the number of seats supported by this profile. */
    @Override
    public void validateTable(final int playerCount) {
        if (this.chengdu)
            SuitedRules.super.validateTable(playerCount);
        else if (playerCount < 2 || playerCount > 4)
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
        return this.chengdu && wallSize < 4;
    }

    /** Value a subsequent offer must exceed after passing a win. */
    public int passedWinValue(final WinScore score) {
        return this.chengdu ? score.uncappedHandValue() : score.pointsPerPayer();
    }

    /** Whether to transfer kong income and check hands at wall exhaustion. */
    public boolean hasExtendedSettlements() {
        return this.chengdu;
    }
}
