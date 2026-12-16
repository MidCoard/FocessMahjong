package top.focess.mahjong.action;

/** A concrete player choice, including any tiles or suit needed to execute it. */
public sealed interface Action permits ExchangeTiles, DeclareMissingSuit, Discard, DeclareKong, Call {

    ActionType type();
}
