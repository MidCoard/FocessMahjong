package top.focess.mahjong.sichuan;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.DeclareMissingSuit;
import top.focess.mahjong.action.ExchangeTiles;
import top.focess.mahjong.round.RoundReplay;
import top.focess.mahjong.round.SuitedRound;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;
import top.focess.mahjong.round.opening.MissingSuitDeclarations;
import top.focess.mahjong.round.opening.OpeningExchange;
import top.focess.mahjong.round.view.RoundPhase;
import top.focess.mahjong.sichuan.event.RoundWin;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.hand.SichuanHandEvaluator;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.sichuan.scoring.WinBonus;
import top.focess.mahjong.sichuan.scoring.WinScore;
import top.focess.mahjong.sichuan.view.RoundEnd;
import top.focess.mahjong.sichuan.view.SichuanDetails;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A headless Sichuan round for two to four seats. Each round has one owner.
 * Independent rounds can advance concurrently.
 */
public final class SichuanRound extends SuitedRound<Action, SichuanDetails, HandScore> {

    private final SichuanSetup setup;
    private final SichuanSettlement settlement;
    private final OpeningExchange exchange;
    private final MissingSuitDeclarations declarations;
    private final List<RoundWin> wins = new ArrayList<>();
    private final int[] passedWinValues;
    private List<WallCheck> wallChecks = List.of();

    public SichuanRound(final SichuanSetup setup) {
        super(setup, 0);
        this.setup = setup;
        this.settlement = new SichuanSettlement(setup);
        this.exchange = new OpeningExchange(this.hands(), setup.exchangeOffset());
        this.declarations = new MissingSuitDeclarations(setup.playerCount());
        this.passedWinValues = new int[setup.playerCount()];
    }

    public RoundReplay<Action, SichuanRound, SichuanSetup> replay() {
        return new RoundReplay<>(this.setup, this.history());
    }

    @Override
    protected SichuanSettlement settlement() {
        return this.settlement;
    }

    @Override
    protected SichuanDetails details() {
        final Optional<RoundEnd> end = this.result().map(result -> this.settlement.activeCount() == 1
                ? RoundEnd.ONE_ACTIVE_SEAT : RoundEnd.WALL_EXHAUSTED);
        return new SichuanDetails(this.setup.rules(), this.exchange.visibleOffset(), this.declarations.visible(),
                this.wins, end, this.wallChecks);
    }

    @Override
    protected RoundPhase phase() {
        if (!this.exchange.complete())
            return RoundPhase.EXCHANGING;
        if (!this.declarations.complete())
            return RoundPhase.DECLARING;
        return super.phase();
    }

    @Override
    protected List<Action> legalActions() {
        return switch (this.phase()) {
            case EXCHANGING -> this.exchange.choices();
            case DECLARING -> this.declarations.choices();
            case TURN, REACTING -> List.copyOf(this.playActions());
            case FINISHED -> List.of();
        };
    }

    @Override
    protected int applyOpening(final int seat, final Action action) {
        if (action instanceof ExchangeTiles selection) {
            this.exchange.submit(seat, selection);
            return this.exchange.complete() ? 0 : seat + 1;
        }
        if (action instanceof DeclareMissingSuit declaration) {
            this.declarations.submit(seat, declaration);
            return this.declarations.complete() ? this.setup.dealer() : seat + 1;
        }
        throw new IllegalArgumentException("Unknown Sichuan opening action");
    }

    @Override
    protected SichuanHandEvaluator evaluator(final int seat) {
        return new SichuanHandEvaluator(this.declarations.visible().get(seat));
    }

    @Override
    protected Set<Tile> discardable(final int seat) {
        return this.evaluator(seat).discardableTiles(this.hands().get(seat).concealed());
    }

    @Override
    protected boolean canUseTile(final int seat, final Tile tile) {
        return tile.suit() != this.evaluator(seat).missingSuit();
    }

    @Override
    protected boolean canUpgradePung(final Tile tile) {
        return this.setup.rules().canUpgradePung(tile, this.drawnTile());
    }

    @Override
    protected int remainingSeatsToFinish() {
        return 1;
    }

    @Override
    protected boolean mustWin() {
        return this.setup.rules().mustWin(this.wallSize());
    }

    @Override
    protected boolean allowMultipleWinners() {
        return true;
    }

    @Override
    protected boolean canClaimWin(final int seat, final TileOffer offer, final HandScore score) {
        return this.offerValue(offer, score) > this.passedWinValues[seat];
    }

    @Override
    protected void declinedWin(final int seat, final TileOffer offer, final HandScore score) {
        this.passedWinValues[seat] = this.offerValue(offer, score);
    }

    private int offerValue(final TileOffer offer, final HandScore score) {
        return this.setup.rules().passedWinValue(this.reactionScore(score, offer));
    }

    @Override
    protected void onDraw(final int seat, final boolean replacement) {
        if (!replacement)
            this.settlement.endKongSequence();
        this.passedWinValues[seat] = 0;
    }

    @Override
    protected int scoreWin(final int seat, final HandScore hand, final Optional<ResolvedClaim> claim) {
        final WinScore score = claim.map(value -> this.reactionScore(hand, value.offer()))
                .orElseGet(() -> this.setup.rules().scoreWin(hand,
                        this.drawBonuses(this.drawnTile(), WinBonus.KONG_REPLACEMENT_DRAW), true));
        final Optional<Tile> draw = claim.isEmpty() ? Optional.ofNullable(this.drawnTile()) : Optional.empty();
        this.wins.add(new RoundWin(seat, draw, claim, score));
        return score.pointsPerPayer();
    }

    @Override
    protected void afterWin(final Optional<ResolvedClaim> claim) {
        claim.filter(value -> value.offer().kind() == OfferKind.DISCARD).ifPresent(value ->
                this.settlement.transferKongIncome(this.revision(), value.offer().source(), value.recipients()));
    }

    private WinScore reactionScore(final HandScore hand, final TileOffer offer) {
        final Set<WinBonus> bonuses = offer.kind() == OfferKind.ADDED_KONG
                ? Set.of(WinBonus.ROBBING_KONG) : this.drawBonuses(offer.tile(), WinBonus.KONG_DISCARD);
        return this.setup.rules().scoreWin(hand, bonuses, false);
    }

    private Set<WinBonus> drawBonuses(final @Nullable Tile winningTile, final WinBonus replacementBonus) {
        final Set<WinBonus> bonuses = EnumSet.noneOf(WinBonus.class);
        if (this.replacementDraw())
            bonuses.add(replacementBonus);
        if (winningTile != null && this.wallSize() == 0 && winningTile == this.drawnTile())
            bonuses.add(WinBonus.FINAL_WALL_TILE);
        return bonuses;
    }

    @Override
    protected void onWallExhausted() {
        if (this.setup.rules().hasExtendedSettlements())
            this.wallChecks = this.settlement.settleWall(this.revision(), this.hands(), this::evaluator,
                    this.setup.rules());
    }
}
