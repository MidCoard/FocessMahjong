package top.focess.mahjong.scoring;

/** Payments shared by suited games. */
public enum StandardPayment implements PaymentReason {
    SELF_DRAW_WIN, DISCARD_WIN, ROBBING_KONG_WIN, CONCEALED_KONG, ADDED_KONG, DISCARD_KONG;

    public boolean isKong() {
        return switch (this) {
            case CONCEALED_KONG, ADDED_KONG, DISCARD_KONG -> true;
            case SELF_DRAW_WIN, DISCARD_WIN, ROBBING_KONG_WIN -> false;
        };
    }
}
