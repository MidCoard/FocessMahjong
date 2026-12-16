package top.focess.mahjong.round;

import java.util.List;

/**
 * Final scores in seat order, winning seats in settlement order, and the suggested next dealer.
 */
public record RoundResult(List<Integer> scores, List<Integer> winners, int nextDealer) {

    public RoundResult {
        scores = List.copyOf(scores);
        winners = List.copyOf(winners);
    }
}
