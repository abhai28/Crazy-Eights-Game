package io.github.abhai28.crazyeights;


import java.util.ArrayList;

public class GameData{
    private ArrayList<Player> players;
    private ArrayList<Card> cards;
    private Card topCard;

    private Direction direction;

    private int nextRound;
    private int currentPlayer;

    public GameData(){
        players = new ArrayList<>();
        cards = new ArrayList<>();
        topCard = null;
        this.direction = Direction.LEFT;
        this.currentPlayer = 1;
        nextRound = 1;
    }

    public Card getTopCard() {
        return this.topCard;
    }

    public void setTopCard(Card c) {
        this.topCard = c;
    }

    public ArrayList<Player> getPlayers() {
        return players;
    }

    public void setPlayers(ArrayList<Player> ps) {
        this.players = ps;
    }

    public ArrayList<Card> getCards() {
        return this.cards;
    }

    public void setCards(ArrayList<Card> cs) {
        this.cards = cs;
    }

    public void addPlayer(Player p) {
        this.players.add(p);
    }

    public Direction getDirection() {
        return this.direction;
    }

    public void setDirection(Direction dir) {
        this.direction = dir;
    }
    public void setCurrentPlayer(int id) {
        this.currentPlayer = id;
    }

    public int getCurrentPlayer(){
        return this.currentPlayer;
    }
    public int getNextRound(){return this.nextRound;}
    public void setNextRound(int r){this.nextRound=r;}

}
