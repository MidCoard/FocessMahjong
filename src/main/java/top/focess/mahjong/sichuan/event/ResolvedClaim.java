package top.focess.mahjong.sichuan.event;

import top.focess.mahjong.sichuan.action.Call;

import java.util.List;

/**
 * The outcome of a claim on one offered tile. The offer revision distinguishes repeated discards.
 * Several winners can share one claim. Pung and kong claims have one recipient.
 */
public record ResolvedClaim(long offerRevision, long settlementRevision, TileOffer offer, Call call,
                            List<Integer> recipients) {

    public ResolvedClaim {
        recipients = List.copyOf(recipients);
    }
}
