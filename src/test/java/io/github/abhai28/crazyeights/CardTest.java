package io.github.abhai28.crazyeights;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class CardTest{
    Card c = new Card("H","A");
    @Test
    void testGetSuit(){
        assertEquals("H",c.getSuit());
    }
    @Test
    void testGetRank(){
        assertEquals("A",c.getRank());
    }
}
