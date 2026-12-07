package com.mahjong.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BoardState {
    private final List<Tile> hand = new ArrayList<>();
    private final List<Tile> visibleTiles = new ArrayList<>(); // All discards + exposed melds on table
    private final int[] remainingCounts = new int[Tile.values().length];

    public BoardState() {
        reset();
    }

    public void reset() {
        hand.clear();
        visibleTiles.clear();
        for (Tile t : Tile.values()) {
            // Standard tiles have 4 copies; Bonus/Flower tiles have 1 copy each
            remainingCounts[t.ordinal()] = t.isBonus() ? 1 : 4;
        }
    }

    /**
     * Updates the board with your current hand and all visible tiles on the table.
     * Note: Include your own exposed melds inside visibleTableTiles so counts stay accurate.
     */
    public void updateState(List<Tile> currentHand, List<Tile> visibleTableTiles) {
        reset();
        for (Tile t : currentHand) {
            hand.add(t);
            decrementRemaining(t);
        }
        for (Tile t : visibleTableTiles) {
            visibleTiles.add(t);
            decrementRemaining(t);
        }
        Collections.sort(hand);
    }

    private void decrementRemaining(Tile t) {
        int idx = t.ordinal();
        if (remainingCounts[idx] > 0) {
            remainingCounts[idx]--;
        }
    }

    public int getRemainingCount(Tile t) {
        return remainingCounts[t.ordinal()];
    }

    public List<Tile> getHand() {
        return Collections.unmodifiableList(hand);
    }

    /**
     * Helper to quickly parse space-separated tile codes like "1m 2m 3m 5p 5p E E"
     */
    public static List<Tile> parseTiles(String input) {
        List<Tile> list = new ArrayList<>();
        if (input == null || input.isBlank()) return list;
        for (String token : input.trim().split("\\s+")) {
            list.add(Tile.fromCode(token));
        }
        return list;
    }
}
