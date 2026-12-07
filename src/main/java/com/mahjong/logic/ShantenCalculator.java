package com.mahjong.logic;


import java.util.List;

public class ShantenCalculator {
    private int[] counts;
    private int minShanten;

    /**
     * Calculates shanten for a 13-tile (or reduced with melds) closed hand.
     * Returns -1 for a complete winning hand, 0 for Tenpai (ready), 1+ for tiles away.
     */
    public int calculate(List<Tile> hand, int declaredMeldsCount) {
        counts = new int[34]; // Standard 34 playable tile types (excludes bonus flowers)
        for (Tile t : hand) {
            if (!t.isBonus()) {
                counts[t.ordinal()]++;
            }
        }

        minShanten = 8; // Maximum possible shanten

        // 1. Check Seven Pairs (only valid if no melds are declared)
        if (declaredMeldsCount == 0) {
            minShanten = Math.min(minShanten, calculateSevenPairs());
        }

        // 2. Check Standard Hand (4 melds + 1 pair)
        // Try picking every available pair first
        for (int i = 0; i < 34; i++) {
            if (counts[i] >= 2) {
                counts[i] -= 2;
                searchMelds(0, declaredMeldsCount, 0, true);
                counts[i] += 2;
            }
        }
        // Also check standard hand without a pair yet
        searchMelds(0, declaredMeldsCount, 0, false);

        return minShanten;
    }

    private int calculateSevenPairs() {
        int pairs = 0;
        int distinctTypes = 0;
        for (int i = 0; i < 34; i++) {
            if (counts[i] > 0) distinctTypes++;
            if (counts[i] >= 2) pairs++;
        }
        int shanten = 6 - pairs;
        if (distinctTypes < 7) {
            shanten += (7 - distinctTypes);
        }
        return shanten;
    }

    private void searchMelds(int index, int melds, int taatsu, boolean hasPair) {
        // Formula: 8 - 2*melds - taatsu (partial melds) - (1 if pair else 0)
        int effectiveTaatsu = Math.min(taatsu, 4 - melds);
        int currentShanten = 8 - (2 * melds) - effectiveTaatsu - (hasPair ? 1 : 0);
        if (currentShanten < minShanten) {
            minShanten = currentShanten;
        }

        if (index >= 34 || melds + effectiveTaatsu >= 4 && hasPair) {
            return;
        }

        if (counts[index] == 0) {
            searchMelds(index + 1, melds, taatsu, hasPair);
            return;
        }

        // Try Complete Triplet (Pung)
        if (counts[index] >= 3) {
            counts[index] -= 3;
            searchMelds(index, melds + 1, taatsu, hasPair);
            counts[index] += 3;
        }

        // Try Complete Sequence (Chow) for numbered suits (0-8 Wan, 9-17 Tiao, 18-26 Bing)
        if (index < 27 && index % 9 <= 6 && counts[index + 1] > 0 && counts[index + 2] > 0) {
            counts[index]--;
            counts[index + 1]--;
            counts[index + 2]--;
            searchMelds(index, melds + 1, taatsu, hasPair);
            counts[index]++;
            counts[index + 1]++;
            counts[index + 2]++;
        }

        // Try Partial Triplet (Pair acting as taatsu)
        if (counts[index] >= 2 && melds + taatsu < 4) {
            counts[index] -= 2;
            searchMelds(index, melds, taatsu + 1, hasPair);
            counts[index] += 2;
        }

        // Try Partial Sequence (2 consecutive tiles, e.g., 2-3)
        if (index < 27 && index % 9 <= 7 && counts[index + 1] > 0 && melds + taatsu < 4) {
            counts[index]--;
            counts[index + 1]--;
            searchMelds(index, melds, taatsu + 1, hasPair);
            counts[index]++;
            counts[index + 1]++;
        }

        // Try Partial Sequence with gap (e.g., 2-4)
        if (index < 27 && index % 9 <= 6 && counts[index + 2] > 0 && melds + taatsu < 4) {
            counts[index]--;
            counts[index + 2]--;
            searchMelds(index, melds, taatsu + 1, hasPair);
            counts[index]++;
            counts[index + 2]++;
        }

        // Skip this tile as isolated
        searchMelds(index + 1, melds, taatsu, hasPair);
    }
}

