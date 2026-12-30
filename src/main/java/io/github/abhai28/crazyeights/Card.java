package io.github.abhai28.crazyeights;

public record Card(Suit suit, Rank rank) {
    public enum Suit { S, C, D, H }

    public enum Rank {
        ACE("A", 1), TWO("2", 2), THREE("3", 3), FOUR("4", 4), FIVE("5", 5),
        SIX("6", 6), SEVEN("7", 7), EIGHT("8", 50), NINE("9", 9), TEN("T", 10),
        JACK("J", 10), QUEEN("Q", 10), KING("K", 10);

        final String code;
        final int points;

        Rank(String code, int points) {
            this.code = code;
            this.points = points;
        }

        static Rank parse(String value) {
            for (Rank rank : values()) {
                if (rank.code.equals(value)) return rank;
            }
            throw new IllegalArgumentException("Invalid rank");
        }
    }

    public Card(String suit, String rank) {
        this(Suit.valueOf(suit), Rank.parse(rank));
    }

    static Card declaredSuit(String suit) { return new Card(Suit.valueOf(suit), null); }
    public String getSuit() { return suit.name(); }
    public String getRank() { return rank == null ? "" : rank.code; }
    String code() { return getRank() + getSuit(); }
}
