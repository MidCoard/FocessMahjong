package top.focess.mahjong.guiyang;

import top.focess.mahjong.round.SuitedRules;

/** Four-player Guiyang chicken Mahjong with one winner per deal. */
public enum GuiyangRules implements SuitedRules<GuiyangRound> {
    GUIYANG_ZHUOJI;

    @Override
    public GuiyangSetup setup(final long seed, final int playerCount, final int dealer) {
        this.validateTable(playerCount);
        return new GuiyangSetup(dealer, this.tileSet().shuffled(this.seedVersion().generator(seed)));
    }
}
