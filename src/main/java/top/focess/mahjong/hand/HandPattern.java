package top.focess.mahjong.hand;

/** Complete hand structure, including whether it uses one suit and how many faces occur four times. */
public record HandPattern(HandShape shape, boolean pureSuit, int roots) {
}
