package com.mahjong.logic;


import java.util.*;

public class DiscardAdvisor {
    private final ShantenCalculator calculator = new ShantenCalculator();

    public record Recommendation(Tile discard, int resultingShanten, int liveOutsCount, List<Tile> usefulTiles) {}

    public List<Recommendation> getRecommendations(BoardState state, int declaredMeldsCount) {
        List<Tile> hand = new ArrayList<>(state.getHand());
        Set<Tile> uniqueCandidates = new LinkedHashSet<>(hand);
        List<Recommendation> results = new ArrayList<>();

        for (Tile candidate : uniqueCandidates) {
            List<Tile> remainingHand = new ArrayList<>(hand);
            remainingHand.remove(candidate); // Simulate discarding this tile

            int currentShanten = calculator.calculate(remainingHand, declaredMeldsCount);
            int totalLiveOuts = 0;
            List<Tile> useful = new ArrayList<>();

            // Test every playable tile (first 34 tiles) as a potential next draw
            Tile[] allTiles = Tile.values();
            for (int i = 0; i < 34; i++) {
                Tile draw = allTiles[i];
                int liveCount = state.getRemainingCount(draw);
                if (liveCount <= 0) continue;

                remainingHand.add(draw);
                int newShanten = calculator.calculate(remainingHand, declaredMeldsCount);
                remainingHand.remove(remainingHand.size() - 1);

                if (newShanten < currentShanten) {
                    totalLiveOuts += liveCount;
                    useful.add(draw);
                }
            }

            results.add(new Recommendation(candidate, currentShanten, totalLiveOuts, useful));
        }

        // Sort by lowest shanten first, then highest number of live improving tiles
        results.sort(Comparator.comparingInt(Recommendation::resultingShanten)
                .thenComparing(Comparator.comparingInt(Recommendation::liveOutsCount).reversed()));

        return results;
    }

    // Quick test runner on Mac!
    public static void main(String[] args) {
        BoardState board = new BoardState();
        // Example 14-tile hand: 1-2-3m, 4-5-6m, 2-3p, 5-5s, E-E, W, R
        List<Tile> myHand = BoardState.parseTiles("1m 2m 3m 4m 5m 6m 2p 3p 5s 5s E E W R");
        List<Tile> tableDiscards = BoardState.parseTiles("1p 4p 4p E");

        board.updateState(myHand, tableDiscards);

        DiscardAdvisor advisor = new DiscardAdvisor();
        List<Recommendation> recs = advisor.getRecommendations(board, 0);

        System.out.println("=== Top Discard Recommendations ===");
        for (int i = 0; i < Math.min(3, recs.size()); i++) {
            Recommendation r = recs.get(i);
            System.out.printf("%d. Discard [%s] -> Shanten: %d | Live Outs: %d tiles %s%n",
                    i + 1, r.discard().getCode(), r.resultingShanten(), r.liveOutsCount(), r.usefulTiles());
        }
    }
}

