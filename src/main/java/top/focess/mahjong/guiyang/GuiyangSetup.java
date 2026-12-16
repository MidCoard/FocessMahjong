package top.focess.mahjong.guiyang;

import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.round.SuitedSetup;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Set;

/** Owner-only wall, in draw order including the opening deal. */
public record GuiyangSetup(int dealer, List<Tile> drawOrder, Set<ActionType> actions) implements SuitedSetup<GuiyangRound> {

    public GuiyangSetup(final int dealer, final List<Tile> drawOrder) {
        this(dealer, drawOrder, GuiyangRules.GUIYANG_ZHUOJI.actions());
    }

    @Override
    public GuiyangSetup withActions(final Set<ActionType> actions) {
        return new GuiyangSetup(this.dealer, this.drawOrder, actions);
    }

    public GuiyangSetup {
        actions = ActionType.validated(actions);
        final GuiyangRules rules = GuiyangRules.GUIYANG_ZHUOJI;
        drawOrder = SuitedSetup.validatedWall(rules, rules.defaultPlayerCount(), dealer, drawOrder);
    }

    @Override
    public GuiyangRules rules() {
        return GuiyangRules.GUIYANG_ZHUOJI;
    }

    @Override
    public int playerCount() {
        return this.rules().defaultPlayerCount();
    }

    @Override
    public GuiyangRound start() {
        return new GuiyangRound(this);
    }
}
