package top.focess.mahjong.sichuan.scoring;

/**
 * A settled payment between two seats. Transfers settled by the same action share a revision.
 */
public record PointTransfer(long revision, int payer, int recipient, int points, TransferReason reason) {
}
