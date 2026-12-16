package top.focess.mahjong.sichuan;

import top.focess.mahjong.round.MahjongRound;
import top.focess.mahjong.round.RoundResult;
import top.focess.mahjong.sichuan.action.Action;
import top.focess.mahjong.sichuan.action.Call;
import top.focess.mahjong.sichuan.action.DeclareKong;
import top.focess.mahjong.sichuan.action.DeclareMissingSuit;
import top.focess.mahjong.sichuan.action.Discard;
import top.focess.mahjong.sichuan.action.ExchangeTiles;
import top.focess.mahjong.sichuan.event.OfferKind;
import top.focess.mahjong.sichuan.event.ResolvedClaim;
import top.focess.mahjong.sichuan.event.RoundWin;
import top.focess.mahjong.sichuan.event.TileOffer;
import top.focess.mahjong.sichuan.hand.HandScore;
import top.focess.mahjong.sichuan.hand.MeldType;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.scoring.TransferReason;
import top.focess.mahjong.sichuan.scoring.WallCheck;
import top.focess.mahjong.sichuan.scoring.WinBonus;
import top.focess.mahjong.sichuan.scoring.WinScore;
import top.focess.mahjong.sichuan.view.PlayerView;
import top.focess.mahjong.sichuan.view.RoundEnd;
import top.focess.mahjong.sichuan.view.RoundPhase;
import top.focess.mahjong.sichuan.view.RoundView;
import top.focess.mahjong.sichuan.view.SeatView;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * A headless Sichuan round for two to four seats. Each round has one owner.
 * Independent rounds can advance concurrently.
 */
public final class SichuanRound implements MahjongRound<Action, PlayerView> {

    private static final Tile[] TILE_TYPES = Tile.values();
    private static final List<Action> DECLARATIONS = List.of(
            new DeclareMissingSuit(Suit.DOTS), new DeclareMissingSuit(Suit.BAMBOO),
            new DeclareMissingSuit(Suit.CHARACTERS));

    private final RoundSetup setup;
    private final List<RoundSeat> seats;
    private final List<Tile> wall;
    private final List<RoundWin> wins = new ArrayList<>(3);
    private final List<ResolvedClaim> settledClaims = new ArrayList<>();
    private final RoundPayments payments;
    private final OpeningExchange openingExchange;
    private List<WallCheck> wallChecks = List.of();
    private RoundPhase phase = RoundPhase.EXCHANGING;
    private @Nullable RoundEnd end;
    private final List<RoundAction> actions = new ArrayList<>();
    private int actingSeat;
    private int nextDealer;
    private @Nullable RoundDraw currentDraw;
    private @Nullable ReactionWindow reaction;

    private SichuanRound(final RoundSetup setup) {
        this.setup = Objects.requireNonNull(setup, "setup");
        this.nextDealer = setup.dealer();
        this.wall = new ArrayList<>(setup.drawOrder().reversed());
        this.payments = new RoundPayments(setup.playerCount(), setup.rules().hasExtendedSettlements());

        final List<RoundSeat> seatedPlayers = new ArrayList<>(setup.playerCount());
        for (int index = 0; index < setup.playerCount(); index++)
            seatedPlayers.add(new RoundSeat());
        this.seats = List.copyOf(seatedPlayers);
        for (int tile = 0; tile < 13; tile++)
            for (int offset = 0; offset < setup.playerCount(); offset++)
                this.seats.get((setup.dealer() + offset) % setup.playerCount()).draw(this.wall.removeLast());
        this.seats.get(setup.dealer()).draw(this.wall.removeLast());
        this.openingExchange = new OpeningExchange(this.seats, setup.exchangeOffset());
    }

    /**
     * Deals a seeded round using SICHUAN rules with four seats and seat zero as dealer.
     */
    public static SichuanRound start(final long seed) {
        return SichuanRules.SICHUAN.start(seed, SichuanRules.SICHUAN.defaultPlayerCount(), 0);
    }

    /**
     * Deals a round with the full-width seed, selected profile, seat count, and zero-based dealer.
     */
    public static SichuanRound start(final long seed, final SichuanRules rules, final int playerCount,
                                     final int dealer) {
        return rules.start(seed, playerCount, dealer);
    }

    /**
     * Deals a round with an explicit seed format, including the format used by older exports.
     */
    public static SichuanRound start(final long seed, final SichuanRules rules, final int playerCount,
                                     final int dealer, final RoundSeedVersion seedVersion) {
        return SichuanRound.start(RoundSetup.shuffled(seed, rules, playerCount, dealer, seedVersion));
    }

    /**
     * Deals a round from an explicit wall and exchange direction.
     */
    public static SichuanRound start(final RoundSetup setup) {
        return new SichuanRound(setup);
    }

    /**
     * Returns the original setup and accepted action sequence for the round owner.
     */
    public RoundReplay replay() {
        return new RoundReplay(this.setup, this.actions);
    }

    /**
     * Returns the current acting seat's private decision and its table revision.
     * Only the round owner should call this method. A finished round has no decision.
     */
    @Override
    public Optional<PlayerView> decision() {
        if (this.phase == RoundPhase.FINISHED)
            return Optional.empty();
        return Optional.of(this.viewFor(this.actingSeat));
    }

    /**
     * Returns the public table state, including settled transfers and the reason play ended.
     */
    public RoundView view() {
        final boolean revealDeclarations = this.phase != RoundPhase.EXCHANGING && this.phase != RoundPhase.DECLARING;
        final List<SeatView> publicSeats = new ArrayList<>(this.seats.size());
        for (int index = 0; index < this.seats.size(); index++)
            publicSeats.add(this.seats.get(index).view(revealDeclarations, this.payments.score(index)));

        final OptionalInt exchange = this.phase == RoundPhase.EXCHANGING
                ? OptionalInt.empty() : OptionalInt.of(this.setup.exchangeOffset());
        final OptionalInt publicActingSeat = this.phase == RoundPhase.REACTING || this.phase == RoundPhase.FINISHED
                ? OptionalInt.empty() : OptionalInt.of(this.actingSeat);
        final Optional<TileOffer> offer = Optional.ofNullable(this.reaction).map(ReactionWindow::offer);
        return new RoundView(this.actions.size(), this.setup.rules(), this.setup.dealer(), this.phase, publicActingSeat,
                this.wall.size(), exchange, offer, publicSeats, this.payments.transfers(), this.settledClaims,
                this.wins, Optional.ofNullable(this.end), this.wallChecks);
    }

    /**
     * Returns the public table and private hand for the selected seat, including after settlement.
     * The round owner is responsible for sending this view only to the selected seat.
     */
    public PlayerView viewFor(final int seat) {
        final RoundSeat player = this.seats.get(seat);
        final boolean canAct = this.phase != RoundPhase.FINISHED && seat == this.actingSeat;
        final Optional<Tile> draw = canAct && this.phase == RoundPhase.TURN
                ? Optional.ofNullable(this.drawnTile()) : Optional.empty();
        final List<Action> actions = canAct ? this.legalActions() : List.of();
        return new PlayerView(seat, this.view(), player.sortedHand(), draw, actions);
    }

    /**
     * Applies an action from a seat's view. The expected revision belongs to this round.
     *
     * @throws IllegalStateException if play ended or the revision is stale
     * @throws IllegalArgumentException if the seat cannot act or its action is illegal
     */
    @Override
    public void step(final int seat, final long expectedRevision, final Action action) {
        if (this.phase == RoundPhase.FINISHED)
            throw new IllegalStateException("The round has finished");
        if (expectedRevision != this.actions.size())
            throw new IllegalStateException("The decision has changed");
        if (seat != this.actingSeat)
            throw new IllegalArgumentException("Seat " + seat + " cannot act at this decision");
        this.step(action);
    }

    /**
     * Applies one action offered by the current decision and advances the round.
     *
     * @throws IllegalArgumentException if the action is illegal at the current decision
     * @throws IllegalStateException if the round has finished
     */
    public void step(final Action action) {
        if (this.phase == RoundPhase.FINISHED)
            throw new IllegalStateException("The round has finished");
        if (action == null || !this.legalActions().contains(action))
            throw new IllegalArgumentException("Illegal action for seat " + this.actingSeat + " in " + this.phase);

        this.actions.add(new RoundAction(this.actingSeat, action));
        switch (action) {
            case ExchangeTiles exchange -> this.submitExchange(exchange.tiles());
            case DeclareMissingSuit declaration -> this.declareMissingSuit(declaration.suit());
            case Discard discard -> this.discard(discard.tile());
            case DeclareKong kong -> this.declareKong(kong.tile());
            case Call call -> {
                if (this.phase == RoundPhase.REACTING)
                    this.submitCall(call);
                else
                    this.winBySelfDraw();
            }
        }
    }

    /**
     * Returns the final settlement once play ends.
     */
    @Override
    public Optional<RoundResult> result() {
        if (this.phase != RoundPhase.FINISHED)
            return Optional.empty();
        return Optional.of(new RoundResult(this.payments.scores(),
                this.wins.stream().map(RoundWin::seat).toList(), this.nextDealer));
    }

    /**
     * Enumerates exactly the actions accepted by step for the current decision.
     */
    private List<Action> legalActions() {
        final RoundSeat seat = this.seats.get(this.actingSeat);
        return switch (this.phase) {
            case EXCHANGING -> OpeningExchange.choices(seat);
            case DECLARING -> SichuanRound.DECLARATIONS;
            case TURN -> this.turnActions(seat);
            case REACTING -> this.reactionActions(seat);
            case FINISHED -> List.of();
        };
    }

    /**
     * Advances to the next exchange selection or begins missing-suit declarations.
     */
    private void submitExchange(final List<Tile> selection) {
        if (this.openingExchange.submit(selection)) {
            this.actingSeat = 0;
            this.phase = RoundPhase.DECLARING;
        } else {
            this.actingSeat++;
        }
    }

    /**
     * Stages declarations privately until every seat has chosen its missing suit.
     */
    private void declareMissingSuit(final Suit suit) {
        this.seats.get(this.actingSeat).declareMissingSuit(suit);
        this.actingSeat++;
        if (this.actingSeat == this.seats.size()) {
            this.actingSeat = this.setup.dealer();
            this.phase = RoundPhase.TURN;
        }
    }

    /**
     * Lists discards, own-turn kongs, and any available self-draw win.
     */
    private List<Action> turnActions(final RoundSeat seat) {
        final List<Action> actions = new ArrayList<>();
        if ((this.currentDraw != null || !seat.hasDeclaredMelds())
                && seat.selfDrawnHand().isPresent()) {
            if (this.setup.rules().mustWin(this.wall.size()))
                return List.of(Call.WIN);
            actions.add(Call.WIN);
        }

        final Set<Tile> discardable = seat.discardableTiles();
        for (final Tile tile : SichuanRound.TILE_TYPES) {
            final int count = seat.copiesInHand(tile);
            if (count == 0)
                continue;
            if (discardable.contains(tile))
                actions.add(new Discard(tile));
            if (!this.wall.isEmpty() && !seat.isMissingSuit(tile)
                    && (this.currentDraw != null || !seat.hasDeclaredMelds())
                    && (count == 4 || seat.hasPung(tile)
                    && this.setup.rules().canUpgradePung(tile, this.drawnTile())))
                actions.add(new DeclareKong(tile));
        }
        return actions;
    }

    /**
     * Offers a discard before the next active seat draws.
     */
    private void discard(final Tile tile) {
        final RoundSeat seat = this.seats.get(this.actingSeat);
        seat.discard(tile, this.actions.size());
        this.openReaction(tile, OfferKind.DISCARD, this.drawBonuses(tile, WinBonus.KONG_DISCARD));
    }

    /**
     * Pays a concealed kong immediately or opens a robbing window for an added kong.
     */
    private void declareKong(final Tile tile) {
        final RoundSeat seat = this.seats.get(this.actingSeat);
        if (seat.hasPung(tile)) {
            this.openReaction(tile, OfferKind.ADDED_KONG, Set.of(WinBonus.ROBBING_KONG));
            return;
        }

        seat.formMeld(tile, MeldType.CONCEALED_KONG);
        this.payFromActiveOpponents(this.actingSeat, 2, TransferReason.CONCEALED_KONG);
        this.drawFor(this.actingSeat, true);
    }

    /**
     * Starts a private reaction window for all eligible opponents.
     */
    private void openReaction(final Tile tile, final OfferKind kind, final Set<WinBonus> bonuses) {
        this.reaction = new ReactionWindow(new TileOffer(this.actingSeat, tile, kind), this.actions.size(), bonuses);
        this.currentDraw = null;
        this.phase = RoundPhase.REACTING;
        this.offerNextCall();
    }

    private ReactionWindow reactionWindow() {
        return Objects.requireNonNull(this.reaction, "No pending offer");
    }

    /**
     * Lists eligible claims from highest to lowest priority, followed by pass.
     */
    private List<Action> reactionActions(final RoundSeat seat) {
        final Tile tile = this.reactionWindow().offer().tile();
        final List<Action> actions = new ArrayList<>();
        if (seat.hasWon() || seat.isMissingSuit(tile))
            return actions;

        if (seat.canClaimWin(this.offeredWinValue(seat))) {
            if (this.setup.rules().mustWin(this.wall.size()))
                return List.of(Call.WIN);
            actions.add(Call.WIN);
        }
        if (this.reactionWindow().offer().kind() == OfferKind.DISCARD && !this.wall.isEmpty()) {
            final int count = seat.copiesInHand(tile);
            if (count == 3)
                actions.add(Call.KONG);
            if (count >= 2)
                actions.add(Call.PUNG);
        }
        if (!actions.isEmpty())
            actions.add(Call.PASS);
        return actions;
    }

    /**
     * Assigns the next eligible seat in clockwise order or settles all replies.
     */
    private void offerNextCall() {
        final int source = this.reactionWindow().offer().source();
        for (int next = this.clockwise(this.actingSeat); next != source; next = this.clockwise(next)) {
            if (!this.reactionActions(this.seats.get(next)).isEmpty()) {
                this.actingSeat = next;
                return;
            }
        }
        this.settleReaction();
    }

    /**
     * Records the reply without publishing it to later claimants.
     */
    private void submitCall(final Call call) {
        final RoundSeat seat = this.seats.get(this.actingSeat);
        if (call != Call.WIN)
            seat.passWin(this.offeredWinValue(seat));
        this.reactionWindow().record(this.actingSeat, call);
        this.offerNextCall();
    }

    /**
     * Applies the response selected by the reaction window before play resumes.
     */
    private void settleReaction() {
        final ReactionWindow finished = this.reactionWindow();
        this.reaction = null;
        final TileOffer offer = finished.offer();
        final int source = offer.source();
        final Tile tile = offer.tile();
        final Optional<ResolvedClaim> resolution = finished.resolve(this.actions.size());
        if (resolution.isEmpty()) {
            if (offer.kind() == OfferKind.ADDED_KONG) {
                this.seats.get(source).upgradePung(tile);
                this.payFromActiveOpponents(source, 1, TransferReason.ADDED_KONG);
                this.drawFor(source, true);
            } else {
                this.advanceFrom(source);
            }
            return;
        }

        final ResolvedClaim claim = resolution.orElseThrow();
        this.settledClaims.add(claim);
        switch (claim.call()) {
            case WIN -> this.settleClaimedWins(finished, claim);
            case KONG -> {
                final int claimant = claim.recipients().getFirst();
                this.payments.endKongSequence();
                this.seats.get(claimant).formMeld(tile, MeldType.DISCARD_KONG);
                this.payments.pay(this.actions.size(), source, claimant, 2, TransferReason.DISCARD_KONG);
                this.drawFor(claimant, true);
            }
            case PUNG -> {
                this.actingSeat = claim.recipients().getFirst();
                this.payments.endKongSequence();
                this.seats.get(this.actingSeat).formMeld(tile, MeldType.PUNG);
                this.phase = RoundPhase.TURN;
            }
            case PASS -> throw new IllegalStateException("A pass cannot resolve an offer");
        }
    }

    /**
     * Pays every winner on the same offer and resumes after its source seat.
     */
    private void settleClaimedWins(final ReactionWindow finished, final ResolvedClaim claim) {
        final TileOffer offer = claim.offer();
        final int source = offer.source();
        final List<Integer> winners = claim.recipients();
        if (this.wins.isEmpty())
            this.nextDealer = winners.size() == 1 ? winners.getFirst() : source;
        final boolean robbed = offer.kind() == OfferKind.ADDED_KONG;
        final TransferReason reason = robbed ? TransferReason.ROBBING_KONG_WIN : TransferReason.DISCARD_WIN;
        for (final int winner : winners) {
            final WinScore score = this.reactionScore(this.seats.get(winner), finished).orElseThrow();
            this.payments.pay(this.actions.size(), source, winner, score.pointsPerPayer(), reason);
            this.recordWinner(new RoundWin(winner, Optional.empty(), Optional.of(claim), score));
        }

        if (robbed)
            this.seats.get(source).loseRobbedTile(offer.tile());
        else
            this.payments.transferKongIncome(this.actions.size(), source, winners);
        this.advanceFrom(source);
    }

    /**
     * Pays a self-drawn win from every other active seat.
     */
    private void winBySelfDraw() {
        final RoundSeat seat = this.seats.get(this.actingSeat);
        final HandScore hand = seat.selfDrawnHand().orElseThrow();
        final WinScore score = this.setup.rules().scoreWin(hand,
                this.drawBonuses(this.drawnTile(), WinBonus.KONG_REPLACEMENT_DRAW), true);
        if (this.wins.isEmpty())
            this.nextDealer = this.actingSeat;
        this.payFromActiveOpponents(this.actingSeat, score.pointsPerPayer(), TransferReason.SELF_DRAW_WIN);
        this.recordWinner(new RoundWin(this.actingSeat, Optional.ofNullable(this.drawnTile()), Optional.empty(), score));
        this.advanceFrom(this.actingSeat);
    }

    /**
     * Scores a claim using the offered tile and its draw context.
     */
    private Optional<WinScore> reactionScore(final RoundSeat seat, final ReactionWindow window) {
        return seat.handWithOffer(window.offer().tile())
                .map(hand -> this.setup.rules().scoreWin(hand, window.bonuses(), false));
    }

    private int offeredWinValue(final RoundSeat seat) {
        return this.reactionScore(seat, this.reactionWindow()).map(this.setup.rules()::passedWinValue).orElse(0);
    }

    private @Nullable Tile drawnTile() {
        return this.currentDraw == null ? null : this.currentDraw.tile();
    }

    private Set<WinBonus> drawBonuses(final @Nullable Tile winningTile, final WinBonus replacementBonus) {
        return this.currentDraw == null ? Set.of() : this.currentDraw.bonuses(winningTile, replacementBonus);
    }

    private void payFromActiveOpponents(final int recipient, final int points, final TransferReason reason) {
        for (int seat = 0; seat < this.seats.size(); seat++)
            if (seat != recipient && !this.seats.get(seat).hasWon())
                this.payments.pay(this.actions.size(), seat, recipient, points, reason);
    }

    /**
     * Removes a winning seat from subsequent turns and payments.
     */
    private void recordWinner(final RoundWin win) {
        this.seats.get(win.seat()).markWon();
        this.wins.add(win);
    }

    /**
     * Ends play when the wall is empty or one seat remains. Otherwise starts the next active turn.
     */
    private void advanceFrom(final int source) {
        final boolean oneActiveSeat = this.wins.size() == this.seats.size() - 1;
        if (oneActiveSeat || this.wall.isEmpty()) {
            this.end = oneActiveSeat ? RoundEnd.ONE_ACTIVE_SEAT : RoundEnd.WALL_EXHAUSTED;
            if (this.end == RoundEnd.WALL_EXHAUSTED && this.setup.rules().hasExtendedSettlements())
                this.wallChecks = WallSettlement.settle(this.seats, this.setup.rules(), this.payments,
                        this.actions.size());
            this.phase = RoundPhase.FINISHED;
            return;
        }
        int next = this.clockwise(source);
        while (this.seats.get(next).hasWon())
            next = this.clockwise(next);
        this.drawFor(next, false);
    }

    /**
     * Draws a tile privately and resets the seat's passed-win restriction.
     */
    private void drawFor(final int seat, final boolean afterKong) {
        this.actingSeat = seat;
        final Tile drawn = this.wall.removeLast();
        this.currentDraw = new RoundDraw(drawn, afterKong, this.wall.isEmpty());
        if (!afterKong)
            this.payments.endKongSequence();
        this.seats.get(seat).draw(drawn);
        this.phase = RoundPhase.TURN;
    }

    /**
     * Returns the following seat in table order.
     */
    private int clockwise(final int seat) {
        return (seat + 1) % this.seats.size();
    }
}
