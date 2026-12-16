package top.focess.mahjong.guiyang;

import top.focess.mahjong.action.PlayAction;
import top.focess.mahjong.guiyang.hand.GuiyangHandEvaluator;
import top.focess.mahjong.guiyang.scoring.ChickenResult;
import top.focess.mahjong.guiyang.scoring.GuiyangPattern;
import top.focess.mahjong.guiyang.scoring.GuiyangWin;
import top.focess.mahjong.guiyang.view.GuiyangDetails;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.RoundReplay;
import top.focess.mahjong.round.SuitedRound;
import top.focess.mahjong.round.event.ResolvedClaim;

import java.util.List;
import java.util.Optional;

/** Guiyang single-winner round with chicken settlement. */
public final class GuiyangRound extends SuitedRound<PlayAction, GuiyangDetails, GuiyangPattern> {

    private final GuiyangSetup setup;
    private final GuiyangSettlement settlement;
    private Optional<GuiyangWin> win = Optional.empty();
    private Optional<ChickenResult> chickens = Optional.empty();

    /** Starts with the dealer's first turn, without exchanges or suit declarations. */
    public GuiyangRound(final GuiyangSetup setup) {
        super(setup, setup.dealer());
        this.setup = setup;
        this.settlement = new GuiyangSettlement(setup);
    }

    public RoundReplay<PlayAction, GuiyangRound, GuiyangSetup> replay() {
        return new RoundReplay<>(this.setup, this.history());
    }

    @Override
    protected GuiyangSettlement settlement() {
        return this.settlement;
    }

    @Override
    protected GuiyangDetails details() {
        return new GuiyangDetails(this.win, this.chickens);
    }

    @Override
    protected List<PlayAction> legalActions() {
        return this.playActions();
    }

    @Override
    protected GuiyangHandEvaluator evaluator(final int seat) {
        return GuiyangHandEvaluator.INSTANCE;
    }

    @Override
    protected int scoreWin(final int winner, final GuiyangPattern score, final Optional<ResolvedClaim> claim) {
        final PlayerHand hand = this.hands().get(winner);
        GuiyangPattern pattern = score;
        if (this.revision() == 1)
            pattern = GuiyangPattern.HEAVENLY;
        else if (claim.isEmpty() && winner != this.setup.dealer() && hand.discards().isEmpty()
                && this.claims().isEmpty() && this.hands().stream().noneMatch(PlayerHand::hasDeclaredMelds))
            pattern = GuiyangPattern.EARTHLY;
        final boolean replacement = claim.isEmpty() && this.replacementDraw();
        final GuiyangWin result = new GuiyangWin(winner, pattern, GuiyangHandEvaluator.beans(hand.melds()),
                replacement, claim);
        this.win = Optional.of(result);
        return result.pointsPerPayer();
    }

    @Override
    protected void afterWin(final Optional<ResolvedClaim> claim) {
        this.chickens = Optional.of(this.settlement.settleChickens(this.revision(), this.win.orElseThrow(),
                this.hands(), this.claims(), this.revealTile()));
    }
}
