package top.focess.mahjong.action;

/** Choices during ordinary turns and reactions in games without chow. */
public sealed interface PlayAction extends Action permits Discard, DeclareKong, Call {
}
