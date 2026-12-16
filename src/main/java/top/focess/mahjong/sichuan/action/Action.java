package top.focess.mahjong.sichuan.action;

/**
 * A seat's choice at the current decision.
 */
public sealed interface Action permits ExchangeTiles, DeclareMissingSuit, Discard, DeclareKong, Call {
}
