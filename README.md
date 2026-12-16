# FocessMahjong

A headless Java 21 Mahjong library. The first rule family is Sichuan Mahjong. Each round runs in memory. The caller supplies one legal action at a time, and the engine advances to the next decision or the final settlement.

## Use the library

Build and test with `./gradlew build`. Run `./gradlew publishToMavenLocal` to publish `top.focess:focess-mahjong:2.0.0-SNAPSHOT` to your local Maven repository.

```java
import java.util.Optional;

import top.focess.mahjong.round.MahjongRound;
import top.focess.mahjong.round.RoundResult;
import top.focess.mahjong.sichuan.action.Action;
import top.focess.mahjong.sichuan.rule.SichuanRules;
import top.focess.mahjong.sichuan.view.PlayerView;

final SichuanRules rules = SichuanRules.CHENGDU_BLOOD_BATTLE;
final MahjongRound<Action, PlayerView> round = rules.start(42L, rules.defaultPlayerCount(), 0);
for (Optional<PlayerView> next = round.decision(); next.isPresent(); next = round.decision()) {
    final PlayerView decision = next.orElseThrow();
    round.step(decision.seat(), decision.revision(), decision.legalActions().getFirst());
}
final RoundResult result = round.result().orElseThrow();
```

The example always picks the first legal action. Use a different seed for each new round and pass `result.nextDealer()` to the next round. Seeded rounds use `FULL_64_V2` by default. Pass `RoundSeedVersion.LEGACY_48_V1` to the five-argument `SichuanRound.start` overload to reproduce an older seeded deal. Explicit walls and saved `RoundReplay` records retain their original tile order.

For the following Sichuan-specific operations, declare the round as `SichuanRound`. The factory returns that concrete type.

- **Play and display.** Send `round.view()` to spectators and send each player only its own `round.viewFor(seat)`. Submit its choice with `round.step(seat, view.table().revision(), action)` to reject stale or out-of-turn actions. The host owns the player-to-seat mapping. Each round needs one owner. Distinct rounds can run concurrently.
- **Inspect outcomes.** The table view records resolved claims, wins, and point transfers. A resolved claim includes the original tile and source. Match its `offerRevision()` to `discardHistory()` for that source seat to identify the exact discard. All recipients share one claim on a multiple-winner discard. Each win reports its hand pattern, bonuses, capped hand value, and payment per payer. Wall-exhaustion classifications are available in the Chengdu profile.
- **Analyze a hand.** Use `HandEvaluator.evaluate(hand, melds, missingSuit)` for a complete hand or `HandEvaluator.waits(hand, melds, missingSuit)` for a one-away hand. Wait scores are intrinsic and check how many copies the seat already holds. Public discards, wall availability, and situational win bonuses do not enter this analysis.
- **Replay a round.** Supply a `RoundSetup` with four copies of each tile in draw order and the desired exchange offset to `SichuanRound.start(setup)`. The order includes 13 rounds of one tile per seat starting at the dealer, followed by the dealer's extra tile and all later draws. `round.replay()` captures the original wall and accepted actions. `restore()` verifies each action in seat order and can resume an unfinished round. Keep replay records with the owner while play is in progress because they include the wall, exchanges, and claim replies.

FocessMahjongSimulator is the separate application for batch play and dataset generation.

## Adding rules

For a variation that keeps the Sichuan turn sequence, add a profile in `sichuan.rule.SichuanRules` and override the policies that differ. For example, `SICHUAN2` changes only the self-draw calculation. The simulator picks up every Sichuan profile.

For a different rule family, implement the contracts in `top.focess.mahjong.round` in a separate package.

1. Define an action type and an immutable `PlayerDecision<A>` with the acting seat, revision, legal choices and the information available to that player.
2. Implement `MahjongRound<A, D>`. Expose a decision while play continues and a `RoundResult` after settlement. Reject stale, out-of-turn and illegal actions before changing state.
3. Implement `MahjongRules<R>` with a stable name, default seat count and a seeded factory that validates the table. Give the family its own dealing, turn order, scoring, views and replay format.

The shared round interfaces have no dependency on a particular tile set or action hierarchy. The `tile` package provides the 27 numbered tiles. The Sichuan implementation uses those tiles and owns its 108-tile wall, exchanges, declarations and settlement.

### Import changes

Under `top.focess.mahjong`, move imports from `action`, `hand` and `scoring` to `sichuan.action`, `sichuan.hand` and `sichuan.scoring`. The former `round.event` and `round.view` types now live in `sichuan.event` and `sichuan.view`. Import `RoundEnd` and `RoundPhase` from `sichuan.view`. `RoundResult` stays in `round`.

## Rules profiles

All profiles use 108 suited tiles, 换三张, 定缺, 碰, 明杠, 暗杠, 补杠, and 抢杠胡. Clearing the declared suit takes discard priority and is required before winning. Wins take priority over kongs and pungs. Every eligible winner on one discard can win, and a winner leaves subsequent play. Equal-priority meld claims are resolved in seat order beginning after the discarder.

Winning patterns include four sets and a pair (including 碰碰胡 and 金钩钓) and seven pairs. 清一色, roots, and situational bonuses contribute to the hand value, which is capped at 16 before the self-draw adjustment. The final-wall-tile bonus applies to a win on the actual final draw or a discard of that tile. 杠上炮 applies to the discard after a replacement draw, even if it is a different tile.

| Profile | Seats | Self-draw | Additional policies |
| --- | --- | --- | --- |
| `SICHUAN` | 2–4 | Capped hand value + 1 | Legacy kong and wall-end settlement |
| `SICHUAN2` | 2–4 | Doubled hand value, capped at 16 | Legacy kong and wall-end settlement |
| `CHENGDU_BLOOD_BATTLE` | 4 | Capped hand value + 1 | Mandatory late wins, fresh-tile added kongs, 呼叫转移, 查花猪, 查大叫, 退杠 |

The two legacy profiles settle wins and kongs as they occur. They compare passed wins by their payable value until the seat draws again. The Chengdu house profile compares passes by uncapped hand value. It requires an available legal win from the last four draws onward and requires the current draw to match the pung for an added kong.

In the Chengdu profile, a discard win after one or more consecutive kongs transfers that turn's kong income from the discarder to the winners. Multiple winners split it, rounding each share up. Already-transferred income is excluded from later refunds. If the wall runs out with two or more active seats, three-suit hands pay each other active non-flower-pig seat 16 points. Active seats that are neither ready nor three-suit pay each ready seat its maximum theoretical discard score. Active non-ready and three-suit seats return any retained kong payments to their original payers. A round that ends with one active seat skips this wall check.

The Chengdu profile is an explicit house ruleset. The [Sichuan competition standard](https://www.ttbz.org.cn/Home/PdfFileStreamGet/c3QsMTEyODcw) informs kong-income transfer, passing restrictions, and wall checks. The [Sichuan venue competition rules](https://www.ssva.org.cn/upload/file/2023-10-08/6383235670424258795805165.pdf) inform the fresh-tile added kong and mandatory late-win rules.
