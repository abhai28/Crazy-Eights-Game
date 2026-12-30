package io.github.abhai28.crazyeights;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class GameLogic {
    private static final int HAND_SIZE = 5;

    public Card startGame(List<Card> cards, List<Player> players) {
        Card top = startSetTopCard(cards);
        players.forEach(Player::resetCards);
        dealCards(cards, players);
        return top;
    }

    public void startDealCards(List<Card> cards, List<Player> players, int index) {
        Player player = players.get(index);
        player.resetCards();
        dealHand(cards, player);
    }

    public Card startSetTopCard(List<Card> cards) {
        for (int remaining = cards.size(); remaining > 0; remaining--) {
            Card top = cards.remove(0);
            if (top.rank() != Card.Rank.EIGHT) {
                return top;
            }
            cards.add(top);
        }
        throw new IllegalArgumentException("Opening card must be a non-eight");
    }

    public void populateDeck(List<Card> cards) {
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                cards.add(new Card(suit, rank));
            }
        }
    }

    public void shuffleDeck(List<Card> cards) {
        Collections.shuffle(cards);
    }

    public boolean dealCards(List<Card> cards, List<Player> players) {
        if (cards.size() < players.size() * HAND_SIZE) {
            return false;
        }
        players.forEach(player -> dealHand(cards, player));
        return true;
    }

    private void dealHand(List<Card> cards, Player player) {
        for (int i = 0; i < HAND_SIZE; i++) {
            drawCard(cards, player);
        }
    }

    public boolean drawCard(List<Card> cards, Player player) {
        if (cards.isEmpty()) {
            return false;
        }
        player.addCard(cards.remove(0));
        return true;
    }

    boolean matches(Card card, Card top) {
        return card.rank() == Card.Rank.EIGHT || card.rank() == top.rank() || card.suit() == top.suit();
    }

    boolean canFollow(Player player, Card first) {
        return player.hand().stream().anyMatch(other -> other != first
                && (first.rank() == Card.Rank.EIGHT || matches(other, first)));
    }

    boolean canPlayPair(Player player, Card top) {
        return player.hand().stream().anyMatch(first -> matches(first, top) && canFollow(player, first));
    }

    public void calculateScore(List<Player> players) {
        for (Player player : players) {
            player.addScore(player.hand().stream().mapToInt(this::points).sum());
        }
    }

    private int points(Card card) {
        return card.rank().points;
    }
}
