package top.focess.mahjong.round;

import top.focess.mahjong.action.Action;
import top.focess.mahjong.action.Call;
import top.focess.mahjong.action.DeclareKong;
import top.focess.mahjong.action.Discard;
import top.focess.mahjong.action.PlayAction;
import top.focess.mahjong.hand.HandEvaluator;
import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.hand.PlayerHand;
import top.focess.mahjong.round.event.OfferKind;
import top.focess.mahjong.round.event.ResolvedClaim;
import top.focess.mahjong.round.event.TileOffer;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.round.view.RoundPhase;
import top.focess.mahjong.round.view.SeatView;
import top.focess.mahjong.round.view.TableView;
import top.focess.mahjong.scoring.RoundSettlement;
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
 * Round lifecycle for numbered-tile games with pungs, kongs and no chow. The engine owns turn
 * order, private replies, tile movement and the action log. A family supplies its opening,
 * eligibility rules, payments, stopping conditions and immutable public details.
 *
 * @param <A> accepted action type
 * @param <F> public family-specific details
 * @param <S> intrinsic hand score
 */
public abstract class SuitedRound<A extends Action, F, S> implements MahjongRound<A, PlayerView<A, F>> {

    private static final Tile[] FACES = Tile.values();
    private static final Set<Tile> ALL_FACES = Set.of(SuitedRound.FACES);

    private final int dealer;
    private final Deque<Tile> wall;
    private final List<PlayerHand> hands;
    private final List<RoundAction<A>> moves = new ArrayList<>();
    private final List<ResolvedClaim> claims = new ArrayList<>();
    private int actor;
    private @Nullable Tile drawn;
    private boolean replacement;
    private @Nullable ClaimWindow pending;
    private Optional<RoundResult> result = Optional.empty();

    protected SuitedRound(final SuitedSetup<?> setup, final int firstActor) {
        this.dealer = setup.dealer();
        this.wall = new ArrayDeque<>(setup.drawOrder());
        this.hands = PlayerHand.deal(this.wall, setup.playerCount(), this.dealer);
        this.actor = Objects.checkIndex(firstActor, setup.playerCount());
    }

    /** Public state never identifies a responder before the offer is resolved. */
    public final TableView<F> view() {
        final RoundSettlement payments = this.settlement();
        final List<SeatView> seats = new ArrayList<>(this.hands.size());
        for (int seat = 0; seat < this.hands.size(); seat++) {
            final PlayerHand hand = this.hands.get(seat);
            seats.add(new SeatView(hand.handSize(), hand.discards(), hand.melds(),
                    payments.score(seat), !payments.isActive(seat)));
        }
        final OptionalInt visible = this.pending == null && this.result.isEmpty()
                ? OptionalInt.of(this.actor) : OptionalInt.empty();
        final RoundPhase phase = this.phase();
        return new TableView<>(this.revision(), this.dealer, phase, visible, this.wall.size(),
                Optional.ofNullable(this.pending).map(ClaimWindow::offer), seats, payments.transfers(),
                this.claims, this.details());
    }

    protected RoundPhase phase() {
        if (this.result.isPresent())
            return RoundPhase.FINISHED;
        return this.pending == null ? RoundPhase.TURN : RoundPhase.REACTING;
    }

    @Override
    public final Optional<PlayerView<A, F>> decision() {
        return this.result.isPresent() ? Optional.empty() : Optional.of(this.viewFor(this.actor));
    }

    /** Only the acting player sees choices and a private draw. An offer hides the preceding draw. */
    public final PlayerView<A, F> viewFor(final int seat) {
        final boolean acting = this.result.isEmpty() && seat == this.actor;
        final Optional<Tile> draw = acting && this.pending == null ? Optional.ofNullable(this.drawn) : Optional.empty();
        return new PlayerView<>(seat, this.view(), this.hands.get(seat).sortedHand(), draw,
                acting ? this.legalActions() : List.of());
    }

    @Override
    public final Optional<RoundResult> result() {
        return this.result;
    }

    @Override
    public final void step(final int seat, final long expectedRevision, final A action) {
        if (this.result.isPresent() || expectedRevision != this.revision())
            throw new IllegalStateException("The decision is no longer current");
        if (seat != this.actor)
            throw new IllegalArgumentException("Seat " + seat + " cannot act at this decision");
        final List<A> choices = this.legalActions();
        if (action == null || choices.stream().noneMatch(choice -> choice.equals(action)))
            throw new IllegalArgumentException("Illegal action for seat " + seat);

        this.moves.add(new RoundAction<>(seat, action));
        if (this.pending != null && action instanceof Call call)
            this.reply(this.pending, call, choices.contains(Call.WIN));
        else if (action instanceof PlayAction play)
            this.play(play);
        else
            this.actor = this.applyOpening(seat, action);
    }

    /** Owner shortcut for the current decision. */
    public final void step(final A action) {
        this.step(this.actor, this.revision(), action);
    }

    /** Snapshot for the owner, including the acting seat for every private reply. */
    protected final List<RoundAction<A>> history() {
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

    /** Return family-specific opening choices or the ordinary choices from playActions(). */
    protected abstract List<A> legalActions();

    /** Apply an opening choice and return the next seat. */
    protected int applyOpening(final int seat, final A action) {
        throw new IllegalArgumentException("This round has no opening choices");
    }

    protected final List<PlayAction> playActions() {
        if (this.pending != null)
            return List.copyOf(this.reactions(this.actor, this.pending));

        final PlayerHand hand = this.hands.get(this.actor);
        final boolean mayDeclare = this.drawn != null || !hand.hasDeclaredMelds();
        final List<PlayAction> choices = new ArrayList<>();
        if (mayDeclare && this.evaluate(this.actor, null).isPresent()) {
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
            if (mayDeclare && !this.wall.isEmpty() && this.canUseTile(this.actor, tile)
                    && (count == 4 || hand.hasPung(tile) && this.canUpgradePung(tile)))
                choices.add(new DeclareKong(tile));
        }
        return List.copyOf(choices);
    }

    private List<Call> reactions(final int seat, final ClaimWindow window) {
        final TileOffer offer = window.offer();
        if (!this.settlement().isActive(seat) || !this.canUseTile(seat, offer.tile()))
            return List.of();
        final boolean win = this.evaluate(seat, offer)
                .filter(score -> this.canClaimWin(seat, offer, score)).isPresent();
        if (win && this.mustWin())
            return List.of(Call.WIN);
        return window.choices(this.hands.get(seat), win, this.wall.size());
    }

    private void play(final PlayAction action) {
        final PlayerHand hand = this.hands.get(this.actor);
        switch (action) {
            case Discard discard -> {
                hand.discard(discard.tile(), this.revision());
                this.openOffer(discard.tile(), OfferKind.DISCARD);
            }
            case DeclareKong kong -> {
                if (hand.hasPung(kong.tile()))
                    this.openOffer(kong.tile(), OfferKind.ADDED_KONG);
                else
                    this.meld(this.actor, this.actor, kong.tile(), MeldType.CONCEALED_KONG);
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
        this.settlement().settleMeld(this.revision(), seat, source, type);
        if (type == MeldType.PUNG) {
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
        for (int offset = 1; offset <= this.hands.size(); offset++) {
            final int next = (source + offset) % this.hands.size();
            if (payments.isActive(next)) {
                this.draw(next, false);
                return;
            }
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

    protected Set<Tile> discardable(final int seat) {
        return SuitedRound.ALL_FACES;
    }

    /** Whether a tile may be claimed or used for a kong, independent of discard restrictions. */
    protected boolean canUseTile(final int seat, final Tile tile) {
        return true;
    }

    protected boolean canUpgradePung(final Tile tile) {
        return true;
    }

    protected void declinedWin(final int seat, final TileOffer offer, final S score) {
        // Override for profiles that restrict later wins after a pass.
    }

    protected void onDraw(final int seat, final boolean replacement) {
        // Families with draw-scoped restrictions reset them here.
    }
}
