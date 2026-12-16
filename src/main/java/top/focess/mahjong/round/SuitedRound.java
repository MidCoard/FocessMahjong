package top.focess.mahjong.round;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.ActionType;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.action.DeclareKong;
import top.focess.mahjong.action.DeclareMissingSuit;
import top.focess.mahjong.action.Discard;
import top.focess.mahjong.action.ExchangeTiles;
import top.focess.mahjong.hand.HandEvaluator;
import top.focess.mahjong.hand.Meld;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;
import top.focess.mahjong.round.opening.MissingSuitDeclarations;
import top.focess.mahjong.round.opening.OpeningExchange;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.round.view.RoundPhase;
import top.focess.mahjong.round.view.SeatView;
import top.focess.mahjong.round.view.TableView;
import top.focess.mahjong.scoring.RoundSettlement;
import top.focess.mahjong.tile.Suit;
import top.focess.mahjong.tile.Tile;

import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Round lifecycle for numbered-tile games. The engine owns turn
 * order, private replies, tile movement and the action log. A family supplies its actions,
 * eligibility rules, payments, stopping conditions and immutable public details.
 *
 * @param <F> public family-specific details
 * @param <S> intrinsic hand score
 */
public abstract class SuitedRound<F, S> implements MahjongRound<Action, PlayerView<Action, F>> {

    private static final Tile[] FACES = Tile.values();
    private static final Set<Tile> ALL_FACES = Set.of(SuitedRound.FACES);

    private final int dealer;
    private final Set<ActionType> actions;
    private final @Nullable OpeningExchange exchange;
    private final @Nullable MissingSuitDeclarations declarations;
    private final Deque<Tile> wall;
    private final List<PlayerHand> hands;
    private final List<RoundAction<Action>> moves = new ArrayList<>();
    private final List<ResolvedClaim> claims = new ArrayList<>();
    private int actor;
    private @Nullable Tile drawn;
    private boolean replacement;
    private @Nullable ClaimWindow pending;
    private Optional<RoundResult> result = Optional.empty();

    protected SuitedRound(final SuitedSetup<?> setup) {
        this.dealer = setup.dealer();
        this.actions = ActionType.validated(setup.actions());
        this.wall = new ArrayDeque<>(setup.drawOrder());
        this.hands = PlayerHand.deal(this.wall, setup.playerCount(), this.dealer);
        this.exchange = this.actions.contains(ActionType.EXCHANGE_TILES)
                ? new OpeningExchange(this.hands, setup.exchangeOffset()) : null;
        this.declarations = this.actions.contains(ActionType.DECLARE_MISSING_SUIT)
                ? new MissingSuitDeclarations(setup.playerCount()) : null;
        this.actor = this.exchange != null || this.declarations != null ? 0 : this.dealer;
    }

    /** Spectators see no concealed kong faces during play and no responder before an offer resolves. */
    public final TableView<F> view() {
        return this.tableView(null);
    }

    private TableView<F> tableView(final @Nullable PlayerHand viewer) {
        final RoundSettlement payments = this.settlement();
        final List<SeatView> seats = new ArrayList<>(this.hands.size());
        for (int seat = 0; seat < this.hands.size(); seat++) {
            final PlayerHand hand = this.hands.get(seat);
            final boolean reveal = hand == viewer || this.result.isPresent();
            final List<Optional<Meld>> slots = new ArrayList<>(4);
            for (final Meld meld : hand.melds())
                slots.add(reveal || meld.type() != MeldType.CONCEALED_KONG ? Optional.of(meld) : Optional.empty());
            seats.add(new SeatView(hand.handSize(), hand.discards(), slots,
                    payments.score(seat), !payments.isActive(seat)));
        }
        final OptionalInt visible = this.pending == null && this.result.isEmpty()
                ? OptionalInt.of(this.actor) : OptionalInt.empty();
        final RoundPhase phase = this.phase();
        return new TableView<>(this.revision(), this.dealer, phase, visible, this.wall.size(),
                this.exchange == null ? OptionalInt.empty() : this.exchange.visibleOffset(),
                this.declarations == null ? List.of() : this.declarations.visible(),
                Optional.ofNullable(this.pending).map(ClaimWindow::offer), seats, payments.transfers(),
                this.claims, this.details());
    }

    private RoundPhase phase() {
        if (this.exchange != null && !this.exchange.complete())
            return RoundPhase.EXCHANGING;
        if (this.declarations != null && !this.declarations.complete())
            return RoundPhase.DECLARING;
        if (this.result.isPresent())
            return RoundPhase.FINISHED;
        return this.pending == null ? RoundPhase.TURN : RoundPhase.REACTING;
    }

    @Override
    public final Optional<PlayerView<Action, F>> decision() {
        return this.result.isPresent() ? Optional.empty() : Optional.of(this.viewFor(this.actor));
    }

    /** Each player sees their own concealed kongs. Only the acting player sees choices and a private draw. */
    public final PlayerView<Action, F> viewFor(final int seat) {
        final PlayerHand hand = this.hands.get(seat);
        final boolean acting = this.result.isEmpty() && seat == this.actor;
        final Optional<Tile> draw = acting && this.pending == null ? Optional.ofNullable(this.drawn) : Optional.empty();
        return new PlayerView<>(seat, this.tableView(hand), hand.sortedHand(), draw,
                acting ? this.legalActions() : List.of());
    }

    @Override
    public final Optional<RoundResult> result() {
        return this.result;
    }

    @Override
    public final void step(final int seat, final long expectedRevision, final Action action) {
        if (this.result.isPresent() || expectedRevision != this.revision())
            throw new IllegalStateException("The decision is no longer current");
        if (seat != this.actor)
            throw new IllegalArgumentException("Seat " + seat + " cannot act at this decision");
        final List<Action> choices = this.legalActions();
        if (action == null || choices.stream().noneMatch(choice -> choice.equals(action)))
            throw new IllegalArgumentException("Illegal action for seat " + seat);

        this.moves.add(new RoundAction<>(seat, action));
        if (this.pending != null && action instanceof Call call)
            this.reply(this.pending, call, choices.contains(Call.WIN));
        else
            this.play(action);
    }

    /** Owner shortcut for the current decision. */
    public final void step(final Action action) {
        this.step(this.actor, this.revision(), action);
    }

    /** The full private deal and choices for owner-side replay and dataset generation. */
    public abstract RoundReplay<Action, ? extends SuitedRound<F, S>, ?> replay();

    /** Snapshot for the owner, including the acting seat for every private reply. */
    protected final List<RoundAction<Action>> history() {
        return List.copyOf(this.moves);
    }

    protected final long revision() {
        return this.moves.size();
    }

    protected final List<PlayerHand> hands() {
        return this.hands;
    }

    protected final int wallSize() {
        return this.wall.size();
    }

    /** A settlement may reveal the next tile after the winning move. */
    protected final Optional<Tile> revealTile() {
        return Optional.ofNullable(this.wall.pollFirst());
    }

    protected final List<ResolvedClaim> claims() {
        return List.copyOf(this.claims);
    }

    /** Remains available internally during reactions for final-tile and kong scoring. */
    protected final @Nullable Tile drawnTile() {
        return this.drawn;
    }

    protected final boolean replacementDraw() {
        return this.replacement;
    }

    protected abstract F details();

    protected abstract RoundSettlement settlement();

    protected abstract HandEvaluator<S> evaluator(int seat);

    private List<Action> legalActions() {
        return switch (this.phase()) {
            case EXCHANGING -> Objects.requireNonNull(this.exchange).choices();
            case DECLARING -> Objects.requireNonNull(this.declarations).choices();
            case REACTING -> List.copyOf(this.reactions(this.actor, Objects.requireNonNull(this.pending)));
            case TURN -> this.turnActions();
            case FINISHED -> List.of();
        };
    }

    private List<Action> turnActions() {
        final PlayerHand hand = this.hands.get(this.actor);
        final boolean mayDeclare = this.drawn != null || !hand.hasDeclaredMelds();
        final List<Action> choices = new ArrayList<>();
        if (mayDeclare && this.actions.contains(ActionType.WIN) && this.evaluate(this.actor, null).isPresent()) {
            if (this.mustWin())
                return List.of(Call.WIN);
            choices.add(Call.WIN);
        }

        final Set<Tile> allowed = this.discardable(this.actor);
        for (final Tile tile : SuitedRound.FACES) {
            final int count = hand.copiesInHand(tile);
            if (count == 0)
                continue;
            if (allowed.contains(tile))
                choices.add(new Discard(tile));
            if (!mayDeclare || this.wall.isEmpty() || !this.canUseTile(this.actor, tile))
                continue;
            final ActionType kind;
            if (count == 4)
                kind = ActionType.CONCEALED_KONG;
            else if (this.drawn != null && hand.hasPung(tile))
                kind = ActionType.pungUpgrade(tile, this.drawn);
            else
                continue;
            if (this.actions.contains(kind))
                choices.add(new DeclareKong(kind, tile));
        }
        return List.copyOf(choices);
    }

    private List<Call> reactions(final int seat, final ClaimWindow window) {
        final TileOffer offer = window.offer();
        if (!this.settlement().isActive(seat) || !this.canUseTile(seat, offer.tile()))
            return List.of();
        final boolean win = this.actions.contains(ActionType.WIN) && this.evaluate(seat, offer)
                .filter(score -> this.canClaimWin(seat, offer, score)).isPresent();
        if (win && this.mustWin())
            return List.of(Call.WIN);
        return window.choices(this.hands.get(seat), win, this.wall.size(), this.actions,
                this.actions.contains(ActionType.CHOW) && seat == this.nextActive(offer.source()));
    }

    private void play(final Action action) {
        final PlayerHand hand = this.hands.get(this.actor);
        switch (action) {
            case ExchangeTiles exchangeTiles -> {
                Objects.requireNonNull(this.exchange).submit(this.actor, exchangeTiles);
                if (!this.exchange.complete())
                    this.actor++;
                else
                    this.actor = this.declarations == null ? this.dealer : 0;
            }
            case DeclareMissingSuit declaration -> {
                Objects.requireNonNull(this.declarations).submit(this.actor, declaration);
                this.actor = this.declarations.complete() ? this.dealer : this.actor + 1;
            }
            case Discard discard -> {
                hand.discard(discard.tile(), this.revision());
                this.openOffer(discard.tile(), OfferKind.DISCARD);
            }
            case DeclareKong kong -> {
                if (kong.type() == ActionType.CONCEALED_KONG)
                    this.meld(this.actor, this.actor, kong.tile(), MeldType.CONCEALED_KONG);
                else
                    this.openOffer(kong.tile(), OfferKind.ADDED_KONG);
            }
            case Call call -> {
                // WIN is the only call offered outside a reaction window.
                this.settleWin(this.actor, Optional.empty());
                this.advance(this.actor);
            }
        }
    }

    private void openOffer(final Tile tile, final OfferKind kind) {
        final ClaimWindow window = new ClaimWindow(new TileOffer(this.actor, tile, kind), this.revision());
        this.pending = window;
        this.askNext(window);
    }

    private void reply(final ClaimWindow window, final Call call, final boolean winOffered) {
        if (winOffered && call != Call.WIN)
            this.declinedWin(this.actor, window.offer(), this.evaluate(this.actor, window.offer()).orElseThrow());
        window.record(this.actor, call);
        if (call == Call.WIN && !this.allowMultipleWinners())
            this.resolve(window);
        else
            this.askNext(window);
    }

    private void askNext(final ClaimWindow window) {
        final OptionalInt next = window.nextResponder(this.actor, this.hands.size(),
                seat -> !this.reactions(seat, window).isEmpty());
        if (next.isPresent())
            this.actor = next.getAsInt();
        else
            this.resolve(window);
    }

    private void resolve(final ClaimWindow window) {
        this.pending = null;
        final TileOffer offer = window.offer();
        final int source = offer.source();
        final Tile tile = offer.tile();
        final Optional<ResolvedClaim> outcome = window.resolve(this.revision());
        if (outcome.isEmpty()) {
            if (offer.kind() == OfferKind.ADDED_KONG)
                this.meld(source, source, tile, MeldType.ADDED_KONG);
            else
                this.advance(source);
            return;
        }

        final ResolvedClaim claim = outcome.orElseThrow();
        this.claims.add(claim);
        final int first = claim.recipients().getFirst();
        switch (claim.call()) {
            case WIN -> {
                if (offer.kind() == OfferKind.ADDED_KONG)
                    this.hands.get(source).loseRobbedTile(tile);
                this.settleWin(first, outcome);
                this.advance(source);
            }
            case KONG -> this.meld(first, source, tile, MeldType.DISCARD_KONG);
            case PUNG -> this.meld(first, source, tile, MeldType.PUNG);
            case CHOW_LOW, CHOW_MIDDLE, CHOW_HIGH -> {
                this.hands.get(first).chow(claim.call().chowStart(tile).orElseThrow(), tile);
                this.finishMeld(first, source, MeldType.CHOW);
            }
            case PASS -> throw new IllegalStateException("A pass cannot resolve an offer");
        }
    }

    /** Only an unclaimed upgrade reaches this point. A pung grants a discard without a draw. */
    private void meld(final int seat, final int source, final Tile tile, final MeldType type) {
        final PlayerHand hand = this.hands.get(seat);
        if (type == MeldType.ADDED_KONG)
            hand.upgradePung(tile);
        else
            hand.formMeld(tile, type);
        this.finishMeld(seat, source, type);
    }

    private void finishMeld(final int seat, final int source, final MeldType type) {
        this.settlement().settleMeld(this.revision(), seat, source, type);
        if (type == MeldType.PUNG || type == MeldType.CHOW) {
            this.actor = seat;
            this.drawn = null;
            this.replacement = false;
        } else {
            this.draw(seat, true);
        }
    }

    private void advance(final int source) {
        final RoundSettlement payments = this.settlement();
        final boolean enoughWinners = payments.activeCount() <= this.remainingSeatsToFinish();
        if (enoughWinners || this.wall.isEmpty()) {
            if (!enoughWinners)
                this.onWallExhausted();
            this.result = Optional.of(payments.result());
            return;
        }
        this.draw(this.nextActive(source), false);
    }

    private int nextActive(final int source) {
        for (int offset = 1; offset <= this.hands.size(); offset++) {
            final int next = (source + offset) % this.hands.size();
            if (this.settlement().isActive(next))
                return next;
        }
        throw new IllegalStateException("No active player in an unfinished round");
    }

    private void draw(final int seat, final boolean replacement) {
        this.actor = seat;
        final Tile tile = this.wall.removeFirst();
        this.drawn = tile;
        this.replacement = replacement;
        this.hands.get(seat).draw(tile);
        this.onDraw(seat, replacement);
    }

    private Optional<S> evaluate(final int seat, final @Nullable TileOffer offer) {
        final PlayerHand hand = this.hands.get(seat);
        if (this.hasMissingSuit(seat))
            return Optional.empty();
        final HandEvaluator<S> evaluator = this.evaluator(seat);
        if (offer == null)
            return evaluator.evaluate(hand.concealed(), hand.melds());
        return evaluator.evaluateClaim(hand.concealed(), hand.melds(), offer.tile());
    }

    /** Settle every winning reply before applying transfers that depend on the whole group. */
    private void settleWin(final int first, final Optional<ResolvedClaim> claim) {
        final List<Integer> winners = claim.map(ResolvedClaim::recipients).orElseGet(() -> List.of(first));
        final @Nullable TileOffer offer = claim.map(ResolvedClaim::offer).orElse(null);
        for (final int winner : winners) {
            final S score = this.evaluate(winner, offer).orElseThrow();
            final int points = this.scoreWin(winner, score, claim);
            this.settlement().settleWin(this.revision(), winner, claim, points);
        }
        this.afterWin(claim);
    }

    /** Record the family-specific win and return its points per payer. */
    protected abstract int scoreWin(int seat, S score, Optional<ResolvedClaim> claim);

    /** Continue polling the remaining seats after a winning reply on the same offer. */
    protected boolean allowMultipleWinners() {
        return false;
    }

    /** By default play ends at the first win. */
    protected int remainingSeatsToFinish() {
        return this.hands.size() - 1;
    }

    protected void afterWin(final Optional<ResolvedClaim> claim) {
        // Optional additional payments after all winners have been paid.
    }

    protected void onWallExhausted() {
        // Optional readiness checks and refunds.
    }

    protected boolean canClaimWin(final int seat, final TileOffer offer, final S score) {
        return true;
    }

    protected boolean mustWin() {
        return false;
    }

    protected final @Nullable Suit missingSuit(final int seat) {
        return this.declarations == null ? null : this.declarations.visible().get(seat);
    }

    protected final boolean hasMissingSuit(final int seat) {
        final @Nullable Suit suit = this.missingSuit(seat);
        return suit != null && this.hands.get(seat).concealed().stream().anyMatch(tile -> tile.suit() == suit);
    }

    private Set<Tile> discardable(final int seat) {
        final @Nullable Suit suit = this.missingSuit(seat);
        return suit == null ? SuitedRound.ALL_FACES
                : MissingSuitDeclarations.discardableTiles(this.hands.get(seat).concealed(), suit);
    }

    /** Whether a tile may be claimed or used for a kong, independent of discard restrictions. */
    private boolean canUseTile(final int seat, final Tile tile) {
        return tile.suit() != this.missingSuit(seat);
    }

    protected void declinedWin(final int seat, final TileOffer offer, final S score) {
        // Override for profiles that restrict later wins after a pass.
    }

    protected void onDraw(final int seat, final boolean replacement) {
        // Families with draw-scoped restrictions reset them here.
    }
}
