package top.focess.mahjong.scoring;

/** Points per payer. Zero disables payment for that kind of kong. */
public record KongRates(int concealed, int added, int discard) {

    public KongRates {
        if (concealed < 0 || added < 0 || discard < 0)
            throw new IllegalArgumentException("Kong payments cannot be negative");
    }
}
