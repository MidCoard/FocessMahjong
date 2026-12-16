package top.focess.mahjong.guiyang.hand;

import top.focess.mahjong.guiyang.scoring.GuiyangPattern;
import top.focess.mahjong.hand.HandAnalysis;
import top.focess.mahjong.hand.HandEvaluator;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.tile.Tile;

import java.util.List;
import java.util.Optional;

/** Guiyang chicken Mahjong hand values and eligibility to win on another seat's tile. */
public final class GuiyangHandEvaluator extends HandEvaluator<GuiyangPattern> {

    public static final GuiyangHandEvaluator INSTANCE = new GuiyangHandEvaluator();

    private GuiyangHandEvaluator() {
    }

    /** Each completed kong contributes one bean to claim eligibility and payment. */
    public static int beans(final List<Meld> melds) {
        return (int) melds.stream().filter(meld -> meld.type() != MeldType.PUNG).count();
    }

    @Override
    protected Optional<GuiyangPattern> score(final HandAnalysis hand) {
        return hand.pattern().map(GuiyangPattern::classify);
    }

    @Override
    protected boolean canClaim(final GuiyangPattern score, final HandAnalysis hand, final Tile offeredTile) {
        return score.canClaim(GuiyangHandEvaluator.beans(hand.melds()));
    }
}
