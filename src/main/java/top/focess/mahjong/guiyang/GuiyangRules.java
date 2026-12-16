package top.focess.mahjong.guiyang;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.round.SuitedRules;

import java.util.Set;

/** Four-player Guiyang chicken Mahjong with one winner per deal. */
public enum GuiyangRules implements SuitedRules<GuiyangRound> {
    GUIYANG_ZHUOJI;

    @Override
    public Set<ActionType> actions() {
        return Set.of(ActionType.DISCARD, ActionType.WIN, ActionType.PASS, ActionType.PUNG,
                ActionType.DISCARD_KONG, ActionType.CONCEALED_KONG, ActionType.ADDED_KONG, ActionType.DELAYED_KONG);
    }

    @Override
    public GuiyangSetup setup(final long seed, final int playerCount, final int dealer) {
        this.validateTable(playerCount);
        return new GuiyangSetup(dealer, this.tileSet().shuffled(this.seedVersion().generator(seed)));
    }
}
