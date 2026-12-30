package io.github.abhai28.crazyeights;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

public class GameTest {
    GameLogic game = new GameLogic();
    GameData gd = new GameData();
    @Test
    void testPopulateDeck(){
        game.populateDeck(gd.getCards());
        assertEquals(52,gd.getCards().size());
    }
    @Test
    void testDealCards(){
        ArrayList<Player> ps = new ArrayList<>();
        for(int i=0;i<4;i++){
            Player p = new Player(i+1);
            ps.add(p);
        }
        gd.setPlayers(ps);
        assertFalse(game.dealCards(gd.getCards(),gd.getPlayers()));
        game.populateDeck(gd.getCards());
        game.shuffleDeck(gd.getCards());
        assertTrue(game.dealCards(gd.getCards(),gd.getPlayers()));
        for(Player p :gd.getPlayers()){
            assertEquals(5,p.handSize());
        }
    }
    @Test
    void testDrawCard(){
        for(int i=0;i<4;i++){
            Player p = new Player(i+1);
            gd.getPlayers().add(p);
        }
        assertFalse(game.drawCard(gd.getCards(),gd.getPlayers().get(0)));
        game.populateDeck(gd.getCards());
        game.shuffleDeck(gd.getCards());
        assertTrue(game.drawCard(gd.getCards(),gd.getPlayers().get(0)));
        assertEquals(1,gd.getPlayers().get(0).handSize());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "QD, QS, true", "2D, 2S, true", "AD, AS, true", "8S, 2D, true",
            "4S, 2S, true", "4D, 2S, false", "QC, AD, false"
    })
    void matchesByRankSuitOrWildEight(String code, String top, boolean expected) {
        Card candidate = new Card(code.substring(1), code.substring(0, 1));
        Card pile = new Card(top.substring(1), top.substring(0, 1));
        assertEquals(expected, game.matches(candidate, pile));
    }

    @Test
    void deckHasNoDuplicatesAndOpeningCardCannotBeEight() {
        game.populateDeck(gd.getCards());
        assertEquals(52, gd.getCards().stream().distinct().count());
        var deck = new ArrayList<>(java.util.List.of(new Card("H", "8"), new Card("S", "Q")));
        assertEquals(Card.Rank.QUEEN, game.startSetTopCard(deck).rank());
        assertThrows(IllegalArgumentException.class, () -> game.startSetTopCard(deck));
    }

    @Test
    void testCalculateScore(){
        for(int i=0;i<4;i++){
            Player p = new Player(i+1);
            gd.getPlayers().add(p);
        }
        Card c1 = new Card("D","Q");
        Card c2 = new Card("D","5");
        Card c3 = new Card("D","8");
        Card c4 = new Card("D","T");
        Card c5 = new Card("D","2");

        for(int i=1;i<gd.getPlayers().size();i++){
            gd.getPlayers().get(i).addCard(c1);
            gd.getPlayers().get(i).addCard(c2);
            gd.getPlayers().get(i).addCard(c3);
            gd.getPlayers().get(i).addCard(c4);
            gd.getPlayers().get(i).addCard(c5);
        }
        game.calculateScore(gd.getPlayers());
        assertEquals(0,gd.getPlayers().get(0).getScore());
        for(int i=1;i<gd.getPlayers().size();i++){
            assertEquals(77,gd.getPlayers().get(i).getScore());
        }
    }

    @Test
    void testStartSetTopCard(){
        ArrayList<Card> cs = new ArrayList<>();
        Card t = new Card("S","4");
        cs.add(t);
        gd.setCards(cs);
        gd.setTopCard(game.startSetTopCard(gd.getCards()));
        assertEquals("4",gd.getTopCard().getRank());
    }

    @Test
    void testStartDealCards(){
        for(int i=0;i<4;i++){
            Player p = new Player(i+1);
            gd.addPlayer(p);
        }
        game.populateDeck(gd.getCards());
        game.shuffleDeck(gd.getCards());
        for(int i=0;i<4;i++){
            game.startDealCards(gd.getCards(),gd.getPlayers(),i);
        }
        assertEquals(32,gd.getCards().size());
        for(Player p :gd.getPlayers()){
            assertEquals(5,p.handSize());
        }
    }
}
