package com.example.memorycanvas;

import java.util.Arrays;
import java.util.Random;

final class MemoryGame {
    static final int PAIRS = 6;
    static final int CARD_COUNT = PAIRS * 2;

    private final Random random = new Random();
    private final int[] cards = new int[CARD_COUNT];
    private final boolean[] matched = new boolean[CARD_COUNT];
    private int first = -1;
    private int second = -1;
    private int pairsFound;

    MemoryGame() {
        start();
    }

    void start() {
        int[] previousCards = cards.clone();
        do {
            for (int index = 0; index < CARD_COUNT; index++) {
                cards[index] = index / 2;
            }
            for (int index = CARD_COUNT - 1; index > 0; index--) {
                int other = random.nextInt(index + 1);
                int face = cards[index];
                cards[index] = cards[other];
                cards[other] = face;
            }
        } while (Arrays.equals(previousCards, cards));
        Arrays.fill(matched, false);
        first = -1;
        second = -1;
        pairsFound = 0;
    }

    boolean select(int index) {
        if (awaitingResolution() || index < 0 || index >= CARD_COUNT || matched[index] || first == index) {
            return false;
        }
        if (first == -1) {
            first = index;
        } else {
            second = index;
        }
        return true;
    }

    boolean awaitingResolution() {
        return second != -1;
    }

    boolean hasPair() {
        return awaitingResolution() && cards[first] == cards[second];
    }

    void resolve() {
        if (hasPair()) {
            matched[first] = true;
            matched[second] = true;
            pairsFound++;
        }
        first = -1;
        second = -1;
    }

    boolean isFaceUp(int index) {
        return first == index || second == index;
    }

    boolean isMatched(int index) {
        return matched[index];
    }

    int faceAt(int index) {
        return cards[index];
    }

    int pairsFound() {
        return pairsFound;
    }

    boolean isWon() {
        return pairsFound == PAIRS;
    }

    int[] cards() {
        return cards.clone();
    }

    boolean[] matches() {
        return matched.clone();
    }

    int firstCard() {
        return first;
    }

    int secondCard() {
        return second;
    }

    void restore(int[] deck, boolean[] pairs, int firstCard, int secondCard) {
        System.arraycopy(deck, 0, cards, 0, CARD_COUNT);
        System.arraycopy(pairs, 0, matched, 0, CARD_COUNT);
        first = firstCard;
        second = secondCard;
        int matchedCards = 0;
        for (boolean cardMatched : matched) {
            if (cardMatched) {
                matchedCards++;
            }
        }
        pairsFound = matchedCards / 2;
    }
}
