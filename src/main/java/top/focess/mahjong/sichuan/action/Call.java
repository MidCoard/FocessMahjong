package top.focess.mahjong.sichuan.action;

/**
 * Reacts to an offered tile. WIN can also claim a self-drawn win on the acting seat's turn.
 */
public enum Call implements Action {
    WIN,
    KONG,
    PUNG,
    PASS
}
