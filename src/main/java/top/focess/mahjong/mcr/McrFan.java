package top.focess.mahjong.mcr;

import java.util.List;

/** One scoring pattern with its unit value and number of occurrences in the hand. */
public record McrFan(String name, int value, int count) {

    public McrFan {
        if (name.isBlank() || value <= 0 || count <= 0)
            throw new IllegalArgumentException("Invalid fan item " + name + " " + value + " x " + count);
    }

    public static int total(final List<McrFan> items) {
        int total = 0;
        for (final McrFan item : items)
            total = Math.addExact(total, Math.multiplyExact(item.value(), item.count()));
        return total;
    }
}
