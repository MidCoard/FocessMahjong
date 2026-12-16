package top.focess.mahjong.mcr;

import top.focess.mahjong.tile.TileFace;

import java.util.List;

/** Independent MCR hand scoring. The concealed hand excludes the candidate tile. */
@FunctionalInterface
public interface McrFanCalculator {

    /** Returns all scoring patterns before the eight-fan gate, or an empty list for an incomplete hand. */
    List<McrFan> evaluate(List<McrPack> packs, List<TileFace> concealed, TileFace candidate, int seat, int prevailingWind,
                          boolean selfDraw, boolean fourthCopy, boolean aboutKong, boolean lastTile);
}
