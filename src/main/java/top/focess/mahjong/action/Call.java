package top.focess.mahjong.action;

/**
 * Reacts to an offered tile. WIN can also claim a self-drawn win on the acting seat's turn.
 */
public enum Call implements PlayAction {
    WIN,
    KONG,
    PUNG,
    PASS
}
