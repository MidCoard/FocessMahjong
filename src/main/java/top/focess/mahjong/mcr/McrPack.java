package top.focess.mahjong.mcr;

import top.focess.mahjong.hand.MeldType;
import top.focess.mahjong.tile.TileFace;

/**
 * An MCR set. For a chow the face is the middle tile and offer is the one-based claimed
 * position. Otherwise offer is the relative source seat, or zero for a concealed kong.
 */
public record McrPack(MeldType type, TileFace tile, int offer) {
}
