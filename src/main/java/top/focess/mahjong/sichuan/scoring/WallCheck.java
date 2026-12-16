package top.focess.mahjong.sichuan.scoring;

/**
 * A seat's wall-exhaustion classification. Maximum points are for a discard win
 * without situational bonuses and are zero for a seat that is not ready.
 */
public record WallCheck(int seat, WallStatus status, int maximumDiscardPoints) {
}
