package io.github.abhai28.crazyeights;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;

import static io.github.abhai28.crazyeights.Card.Rank.*;
import static io.github.abhai28.crazyeights.TableSettings.Difficulty;

/** A bot sees only its hand and the legal choices supplied by the game. */
final class BotStrategy {
    private final Difficulty level;
    private final RandomGenerator random;

    BotStrategy(Difficulty level, RandomGenerator random) {
        this.level = level;
        this.random = random;
    }

    Card chooseCard(List<Card> legal, List<Card> hand) {
        if (level == Difficulty.EASY) return legal.get(random.nextInt(legal.size()));
        return legal.stream().max(Comparator.comparingInt(card -> priority(card, hand))).orElseThrow();
    }

    private int priority(Card card, List<Card> hand) {
        if (level == Difficulty.MEDIUM) return card.rank().points;
        // Keep a wild escape, prefer a follow-up and put pressure on the next player.
        if (card.rank() == EIGHT) return -1;
        int bonus = switch (card.rank()) {
            case QUEEN -> 14;
            case TWO -> 10;
            default -> 0;
        };
        return card.rank().points + bonus + 4 * suitCount(hand, card.suit());
    }

    Card.Suit chooseSuit(List<Card> hand) {
        Card.Suit[] suits = Card.Suit.values();
        if (level == Difficulty.EASY) {
            return hand.get(random.nextInt(hand.size())).suit();
        }
        return Arrays.stream(suits).max(Comparator.comparingInt(suit -> suitCount(hand, suit))).orElseThrow();
    }

    private int suitCount(List<Card> hand, Card.Suit suit) {
        return (int) hand.stream().filter(card -> card.suit() == suit).count();
    }
}
