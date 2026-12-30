package io.github.abhai28.crazyeights;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Player {
    private final int playerID;
    private final List<Card> cards = new ArrayList<>();
    private int score;
    private String username;

    public Player(int id) {
        this(id, null);
    }

    public Player(int id, String username) {
        this.playerID = id;
        this.username = username;
    }

    public int getID() { return playerID; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public void addScore(int points) { score += points; }

    public int handSize() { return cards.size(); }
    public Card getCard(int index) { return cards.get(index); }
    public void addCard(Card card) { cards.add(card); }
    public void resetCards() { cards.clear(); }

    List<Card> hand() { return Collections.unmodifiableList(cards); }
    void removeCard(int index) { cards.remove(index); }

    public int getCardIndex(String rank, String suit) {
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            if (card.getSuit().equals(suit) && card.getRank().equals(rank)) {
                return i;
            }
        }
        return -1;
    }
}
