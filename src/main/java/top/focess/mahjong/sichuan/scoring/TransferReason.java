package top.focess.mahjong.sichuan.scoring;

/**
 * The rule that caused a point transfer.
 */
public enum TransferReason {
    SELF_DRAW_WIN,
    DISCARD_WIN,
    ROBBING_KONG_WIN,
    CONCEALED_KONG,
    DISCARD_KONG,
    ADDED_KONG,
    KONG_DISCARD_TRANSFER,
    FLOWER_PIG,
    READY_HAND,
    KONG_REFUND
}
