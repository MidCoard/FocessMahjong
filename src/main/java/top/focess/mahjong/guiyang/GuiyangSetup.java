package top.focess.mahjong.guiyang;

import top.focess.mahjong.round.SuitedSetup;
import top.focess.mahjong.tile.Tile;

import java.util.List;

/** Owner-only wall, in draw order including the opening deal. */
public record GuiyangSetup(int dealer, List<Tile> drawOrder) implements SuitedSetup<GuiyangRound> {

    public GuiyangSetup {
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
