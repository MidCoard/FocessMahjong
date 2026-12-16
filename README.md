# FocessMahjong

A headless Java 21 Mahjong library. Sichuan Mahjong and Guiyang Zhuoji (贵阳捉鸡麻将) accept one action at a time. The [Chinese Standard competition engine](#competition-replay) handles simultaneous replies using a 136-tile wall and a supplied fan calculator. Each round runs in memory.

## Use the library

Build and test with `./gradlew build`. Run `./gradlew publishToMavenLocal` to publish `top.focess:focess-mahjong:2.0.0-SNAPSHOT` to your local Maven repository.

```java
import top.focess.mahjong.action.Action;
import top.focess.mahjong.round.RoundResult;
import top.focess.mahjong.round.view.PlayerView;
import top.focess.mahjong.sichuan.SichuanRound;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.view.SichuanDetails;

final SichuanRound round = SichuanRules.CHENGDU_BLOOD_BATTLE.start(42L);
while (round.result().isEmpty()) {
    final PlayerView<Action, SichuanDetails> decision = round.decision().orElseThrow();
    round.step(decision.seat(), decision.revision(), decision.legalActions().getFirst());
}
final RoundResult result = round.result().orElseThrow();
```

The example always picks the first legal action. Use a different seed for each new round and pass `result.nextDealer()` to the next round. Seeded rounds use `FULL_64_V2` by default. For an older seeded deal, use `SichuanSetup.shuffled(seed, rules, seats, dealer, RoundSeedVersion.LEGACY_48_V1).start()`. Explicit walls and saved `RoundReplay` records retain their original tile order.

Both rule families support `rules.start(seed)` and `rules.start(seed, seats, dealer)`. Use `rules.setup(seed, seats, dealer)` to inspect the private starting deal before play.

- **Play and display.** Send `round.view()` to spectators and send each player only its own `round.viewFor(seat)`. Submit its choice with `round.step(seat, view.table().revision(), action)` to reject stale or out-of-turn actions. The host owns the player-to-seat mapping. Each round needs one owner. Distinct rounds can run concurrently.
- **Inspect outcomes.** The table view records resolved claims and point transfers. Read Sichuan wins from `round.view().details().wins()` and Guiyang settlement from `round.view().details().win()` and `chickens()`. A resolved claim includes the original tile and source. Match its `offerRevision()` to `discardHistory()` for that source seat to identify the exact discard. All recipients share one claim on a multiple-winner discard. Each win reports its hand pattern, bonuses, capped hand value, and payment per payer. Wall-exhaustion classifications are available in the Chengdu profile.
- **Analyze a hand.** Construct `new SichuanHandEvaluator(missingSuit)` once per declaration. Use its [shared evaluation methods](#shared-hand-evaluation) for wins and waits and `discardableTiles(hand)` for the missing-suit discard rule.
- **Replay a round.** For a fixed wall, construct a `SichuanSetup` or `GuiyangSetup` with four copies of each tile in draw order and call `setup.start()`. Sichuan also requires an exchange offset. The order includes 13 rounds of one tile per seat starting at the dealer, followed by the dealer's extra tile and all later draws. `round.replay()` captures the original wall and accepted actions. `restore()` verifies each action in seat order and can resume an unfinished round. Keep replay records with the owner while play is in progress because they include the wall, exchanges, and claim replies.

FocessMahjongSimulator is the separate application for batch play and dataset generation.

## Competition replay

[McrRound](src/main/java/top/focess/mahjong/mcr/McrRound.java) accepts an ordered 136-tile wall, prevailing wind and a caller-supplied [McrFanCalculator](src/main/java/top/focess/mahjong/mcr/McrFanCalculator.java). The calculator receives the candidate separately from the concealed tiles. It returns scoring patterns with unit values and counts, or an empty list for an incomplete hand. Java sums the products for the eight-point eligibility check and four-seat payments. The library has no Python dependency.

Call `legalActions(seat)` for seats 0 through 3 and submit all four [McrMove](src/main/java/top/focess/mahjong/mcr/McrMove.java) replies in seat order to `step(replies)`, including forced passes. A chow identifies its **middle** tile. Both chow and pung include the outgoing discard. The round checks all four replies before applying the highest-priority one. After settlement, every legal set is empty and `fan(seat)` returns -2. Read final points from `result()` and scoring patterns from `McrResult.breakdown()`.

The round exposes the deal, private draws, `hand(seat)` and `packs(seat)` to the owner. Hide other players’ hands, draws and concealed kong faces from agents. The simulator uses the same observation builder for training exports and live matches.

## Guiyang Zhuoji

```java
import top.focess.mahjong.action.Action;
import top.focess.mahjong.guiyang.GuiyangRound;
import top.focess.mahjong.guiyang.GuiyangRules;
import top.focess.mahjong.guiyang.view.GuiyangDetails;
import top.focess.mahjong.round.view.PlayerView;

final GuiyangRound round = GuiyangRules.GUIYANG_ZHUOJI.start(42L, 4, 0);
while (round.result().isEmpty()) {
    final PlayerView<Action, GuiyangDetails> next = round.decision().orElseThrow();
    round.step(next.seat(), next.revision(), next.legalActions().getFirst());
}
```

The dealer starts with 14 tiles and the other seats have 13 each. The remaining 55 tiles stay hidden. Use `view()` for spectators and `viewFor(seat)` for an individual player. An owner can save `replay()` and call `restore()` to resume. For fixed deals, construct a `GuiyangRound` with a `GuiyangSetup` in draw order.

This four-seat house profile follows the [DoubleWin single-winner description](https://doublewin.me/guides/mahjong-gz) for hand values, chicken types and discard eligibility. [同城游](https://m.tcy365.com/news/d31317.html) describes other local choices, including multiple winners, 报听 and 热炮. Those options are outside this profile.

- **Play** begins without 换三张 or 定缺. All three suits may be used. Players may 碰 or 杠 but cannot 吃. Responses are private. A win beats a kong or pung and the first clockwise winning reply ends play. An added kong is offered for robbing before any payment or replacement draw.
- **Win eligibility** allows a self-draw on any complete hand. A discard or robbed kong requires a completed kong (豆) or a hand worth at least five base points.
- **Base points** are 1 for 平胡, 5 for 大对子, 7 for 七对, 10 for 清一色 or 龙七对, 15 for 清大对, 17 for 清七对 and 20 for 清龙七对. 天胡 earns 33 for a win on the opening deal. 地胡 earns 23 for a nondealer's first draw before that player discards and before any meld. Only the highest applicable pattern counts.
- **Payments** add one per completed kong and one for a replacement-draw win. On self-draw each opponent pays twice that total. On a discard or robbed kong the source pays once. A concealed kong collects 2 from each other seat, an added kong collects 3 from each and a discard kong collects 1 from the source. The winner deals next. Exhaustion without a winner retains kong payments and the dealer.
- **Chicken settlement** reveals the next tile after a win. Advance the rank within its suit, wrapping 9 to 1. Count the winning tile, concealed tiles and declared melds. The target pays one per copy. 一条 and 八筒 always pay one and two respectively, doubled instead of stacked when targeted. For each special face the first discarder loses one chicken point, with responsibility moving to the player who pungs that discard. Values have a floor of zero. The winner and structurally ready players collect their values from every unready opponent. With no tile left to reveal, chicken payments are zero.

## Shared hand evaluation

Both families extend [HandEvaluator<S>](src/main/java/top/focess/mahjong/hand/HandEvaluator.java). Each evaluator returns its own type of intrinsic score. Given a concealed hand one tile short and its declared melds, the same calls work for both families.

```java
final HandEvaluator<HandScore> sichuan = new SichuanHandEvaluator(Suit.CHARACTERS);
final HandEvaluator<GuiyangPattern> guiyang = GuiyangHandEvaluator.INSTANCE;

final Map<Tile, HandScore> sichuanWaits = sichuan.waits(hand, melds);
final Map<Tile, GuiyangPattern> guiyangWaits = guiyang.waits(hand, melds);
final Optional<GuiyangPattern> claim = guiyang.evaluateClaim(hand, melds, offeredTile);
```

Use `evaluate(hand, melds)` when the hand already includes the winning tile. Both `waits` and `isReady` consider possible self-draws. A Guiyang player waiting on 平胡 without a bean is ready for chicken settlement even though `evaluateClaim` rejects the same tile. Wall availability, visible discards and round bonuses stay outside this calculation.

To add a family, implement `score(HandAnalysis hand)`. The evaluator checks hand size and the four-copy limit before calling this method. A kong occupies one set and contributes four physical tiles. Use `hand.pattern()` for sets with a pair or seven pairs, return an empty result to reject a hand, or inspect `hand.copiesOf(tile)` and `hand.melds()` to recognize an extra shape. Override `canClaim` for restrictions specific to another player's tile. The [evaluator tests](src/test/java/top/focess/mahjong/hand/HandEvaluatorTest.java) demonstrate both kinds of extension.

## Shared round engine

Both `SichuanRound` and `GuiyangRound` extend [SuitedRound](src/main/java/top/focess/mahjong/round/SuitedRound.java). This engine supports play with numbered tiles, chows, pungs and kongs. It deals the hands, checks the actor and revision, and logs each accepted action once. It also controls what a seat can see. During a reaction the engine keeps the preceding draw available for scoring and hides it from responders.

During play, `round.view()` hides concealed kong faces and `round.viewFor(seat).table()` reveals just that player's own concealed kongs. Keep the player's table private. Use `SeatView.meldSlots()` to render declared sets in order. An empty slot represents a concealed kong with its face hidden. `SeatView.melds()` lists only visible sets. When the round ends, all views reveal every declared set.

On a discard, `ClaimWindow` polls eligible players clockwise. A win takes priority over a kong or pung. An added kong stays pending until all eligible players have declined to rob it. A completed kong moves the tiles, triggers the family's payment calculation and draws one replacement. A pung gives the claimant a discard without a draw.

| Decision | Sichuan | Guiyang |
| --- | --- | --- |
| Opening | Exchange three tiles and declare a missing suit | Dealer acts immediately |
| Winning replies | Collect every winning reply | Stop at the first winning reply |
| Discard kong | Source pays 2 | Source pays 1 |
| After a win | Skip winners and continue while possible | Reveal the chicken indicator if available and settle |

[RoundSettlement](src/main/java/top/focess/mahjong/scoring/RoundSettlement.java) collects self-draw and concealed or added kong payments from active opponents. Discard and robbed-kong wins charge the source. The first win sets the next dealer. A shared first win assigns the deal to the source. Both profiles use the same seat tracking for turns, payments, public views and results.

[RoundReplay](src/main/java/top/focess/mahjong/round/RoundReplay.java) stores a seat and action for every revision in both families. Restoring a snapshot verifies each seat against the round before accepting the action. The [fixed-wall comparison](src/test/java/top/focess/mahjong/round/SuitedRoundTest.java) plays the same kong in both families and checks the different payments and end conditions.

### Shared actions

Each profile returns a set of [ActionType](src/main/java/top/focess/mahjong/action/ActionType.java) values from `SuitedRules.actions()`. To try a different combination with the same seats, wall and scoring, use `withActions` on the deal.

```java
final GuiyangSetup deal = GuiyangRules.GUIYANG_ZHUOJI.setup(42L, 4, 0);
final Set<ActionType> actions = EnumSet.copyOf(deal.actions());
actions.add(ActionType.CHOW);
actions.add(ActionType.DECLARE_MISSING_SUIT);
final GuiyangRound round = deal.withActions(actions).start();
```

The setup snapshots these choices for replay. Use the concrete `Action` from the decision and inspect `action.type()` to identify its rule setting.

| Phase | Actions | Behavior |
| --- | --- | --- |
| Opening | `EXCHANGE_TILES`, `DECLARE_MISSING_SUIT` | Enable either, both or neither. Exchange precedes declaration. Each phase reveals its result after all seats submit. The dealer then acts. |
| Turn | `DISCARD`, `WIN` | Every round requires discard. Win covers self-draw, discard wins and robbing an upgrade. |
| Discard response | `CHOW`, `PUNG`, `DISCARD_KONG` | Only the next active seat can chow. `Call.CHOW_LOW`, `CHOW_MIDDLE` and `CHOW_HIGH` describe the offered tile's position. Win beats kong, then pung, then chow. |
| Response | `PASS` | Offered only alongside another legal reply. Omitting it requires a reply. Mandatory wins still take priority. |
| Turn declaration | `CONCEALED_KONG`, `ADDED_KONG`, `DELAYED_KONG` | Upgrades require `PUNG` and a draw. The matching draw gives 补杠 and a held fourth tile gives 后杠. Both share the robbing window and settle as `MeldType.ADDED_KONG`. |

The built-in Sichuan and Guiyang profiles allow both upgrade timings and omit chow. A chow stores its lowest face in `Meld.tile()`. Read `Meld.tiles()` for the individual tiles of any declared set.

## Adding rules

For a variation with the Sichuan opening and blood battle sequence, add a profile in `sichuan.rule.SichuanRules` and override the policies that differ. For example, `SICHUAN2` changes only the self-draw calculation. The simulator registers all Sichuan profiles.

For another family that uses the same numbered-tile turn sequence, use `GuiyangRound` as a small example.

1. Implement `SuitedRules<R>` and `SuitedSetup<R>`. Supply the seeded deal and call `SuitedSetup.validatedWall` when building a setup. The defaults provide four seats and the numbered wall.
2. Extend `SuitedRound<F, S>` with immutable public details and the intrinsic hand score. Choose the [shared actions](#shared-actions) in your rules. Include the selected set in the setup and return the setup and history from `replay()`.
3. Return the [family evaluator](#shared-hand-evaluation) for each seat. In `scoreWin`, record the family's win and return the points per payer. Supply a `RoundSettlement` with the family's `KongRates`. Use `afterWin` for group payments and `onWallExhausted` for readiness checks. Override `allowMultipleWinners` and `remainingSeatsToFinish` independently to control simultaneous replies and continued play.
4. Return public information from `details()`. The engine builds seat, table and player views. Keep the setup and history private. Register the family’s policy and encoder in the simulator.

For games with a different turn sequence, implement `MahjongRound<A, D>` directly. The tile inventories, score ledger and simulator remain reusable. The current suited hand evaluator covers sets of numbered tiles and seven pairs.

### Tile inventories and flower replacement

Implement `MahjongRules.tileSet()` to select the inventory. Use the same inventory for `shuffled(random)` and `validateWall(drawOrder)`. Validation checks the count of every face, including single-copy flowers. A custom `TileSet` takes a list containing each physical copy.

| Inventory | Tiles | Contents |
| --- | ---: | --- |
| `TileSet.SUITED` | 108 | Four copies of each numbered tile in 万、筒、条 |
| `TileSet.STANDARD` | 136 | Suited tiles plus four copies each of 东南西北 and 中发白 |
| `TileSet.WITH_FLOWERS` | 144 | Standard tiles plus one each of 梅兰竹菊 and 春夏秋冬 |

Use `TileFace` for a mixed hand. Only the numbered `Tile` enum has a suit and rank. `Wind` and `Dragon` implement `HonorTile`. `Flower` and `Season` implement `BonusTile`. Sichuan hands stay typed as `List<Tile>`, so honors and bonuses cannot enter the Sichuan evaluator.

For a profile that replaces flowers from the back, pass a deque in draw order to `FlowerDraw.draw(wall)`. It draws from the front, exposes any bonuses in order, and takes replacements from the back. If the wall runs out, `tile()` is empty and `exposed()` still contains all revealed bonuses. The rule family decides when to call this operation and how to score the flowers. The current Sichuan profiles use `SUITED` and do not replace flowers.

### Import changes

- Import all actions from `top.focess.mahjong.action`, including `ExchangeTiles` and `DeclareMissingSuit`. Import `Meld` and `MeldType` from `hand`.
- Replace the Sichuan `RoundSetup` with `SichuanSetup`. Use `round.RoundReplay` and `round.RoundAction` for both families. Guiyang replay entries now include the acting seat.
- Use `round.view.PlayerView`, `TableView`, `SeatView` and `RoundPhase`. Read public tile discards with `discards()` and revisioned events with `discardHistory()`. The shared `TableView.missingSuits()` list is empty until all seats declare.
- `scoring.PointTransfer` carries a `PaymentReason`. Ordinary payments use `StandardPayment`. Additional payments use `SichuanPayment` or `GuiyangPayment`.

## Sichuan profiles

All profiles use 108 suited tiles, 换三张, 定缺, 碰, 明杠, 暗杠, 补杠, and 抢杠胡. Clearing the declared suit takes discard priority and is required before winning. Wins take priority over kongs and pungs. Every eligible winner on one discard can win, and a winner leaves subsequent play. Equal-priority meld claims are resolved in seat order beginning after the discarder.

Winning patterns include four sets and a pair (including 碰碰胡 and 金钩钓) and seven pairs. 清一色, roots, and situational bonuses contribute to the hand value, which is capped at 16 before the self-draw adjustment. The final-wall-tile bonus applies to a win on the actual final draw or a discard of that tile. 杠上炮 applies to the discard after a replacement draw, even if it is a different tile.

| Profile | Seats | Self-draw | Additional policies |
| --- | --- | --- | --- |
| `SICHUAN` | 2–4 | Capped hand value + 1 | Legacy kong and wall-end settlement |
| `SICHUAN2` | 2–4 | Doubled hand value, capped at 16 | Legacy kong and wall-end settlement |
| `CHENGDU_BLOOD_BATTLE` | 4 | Capped hand value + 1 | Mandatory late wins, 呼叫转移, 查花猪, 查大叫, 退杠 |

The two legacy profiles settle wins and kongs as they occur. They compare passed wins by their payable value until the seat draws again. Chengdu compares passes by uncapped hand value and requires an available win from the last four draws onward.

In the Chengdu profile, a discard win after one or more consecutive kongs transfers that turn's kong income from the discarder to the winners. Multiple winners split it, rounding each share up. Already-transferred income is excluded from later refunds. If the wall runs out with two or more active seats, three-suit hands pay each other active non-flower-pig seat 16 points. Active seats that are neither ready nor three-suit pay each ready seat its maximum theoretical discard score. Active non-ready and three-suit seats return any retained kong payments to their original payers. A round that ends with one active seat skips this wall check.

The Chengdu profile is an explicit house ruleset. The [Sichuan competition standard](https://www.ttbz.org.cn/Home/PdfFileStreamGet/c3QsMTEyODcw) informs kong-income transfer, passing restrictions, and wall checks. The [Sichuan venue competition rules](https://www.ssva.org.cn/upload/file/2023-10-08/6383235670424258795805165.pdf) inform the mandatory late-win rule.
