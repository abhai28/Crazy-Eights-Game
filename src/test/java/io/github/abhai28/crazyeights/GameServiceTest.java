package io.github.abhai28.crazyeights;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import static io.github.abhai28.crazyeights.GameEvent.*;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class GameServiceTest {
    private final GameData table = new GameData();
    private final GameService game = new GameService(new GameLogic(), table);

    @BeforeEach
    void prepareTable() {
        assertNull(game.start("p1"));
        for (int i = 1; i <= 4; i++) {
            assertEquals(i, game.join("p" + i));
        }
        assertNull(game.join("p5"));
        assertNull(game.start("p2"));
        assertNotNull(game.start("p1"));
        assertNull(game.start("p1"));
        table.setTopCard(card("KC"));
        table.getPlayers().forEach(player -> hand(player.getID(), "4H"));
    }

    @Test
    void concurrentJoinsCannotOverbookOrDuplicateSeats() {
        for (int i = 1; i <= 4; i++) {
            game.leave("p" + i);
        }
        var ids = IntStream.range(0, 32).parallel().mapToObj(i -> game.join("s" + i))
                .filter(Objects::nonNull).sorted().toList();
        assertEquals(List.of(1, 2, 3, 4), ids);
        assertEquals(31, table.getCards().size());
    }

    @Test
    void invalidMovesCannotMutateState() {
        hand(1, "6C", "4D");
        assertNull(game.play("p2", "1 6C"));
        assertNull(game.draw("p2", "1"));
        assertNull(game.draw("p1", "2"));
        assertNull(game.changeSuit("p1", "H"));
        for (String command : new String[]{null, "", "1", "1 8H", "1 4D", "9 6C", "1 6C extra"}) {
            assertEquals(INVALID, game.play("p1", command));
        }
        assertEquals(2, table.getPlayers().get(0).handSize());
        assertEquals(31, table.getCards().size());
        assertEquals("K", table.getTopCard().getRank());
        assertEquals(PLAYED, game.play("p1", "1 6C"));
    }

    @Test
    void onlyEightOwnerCanChooseSuitAndPlayPausesUntilThen() {
        hand(1, "8D", "6C");
        assertEquals(EIGHT, game.play("p1", "1 8D"));
        assertNull(game.changeSuit("p2", "H"));
        assertNull(game.changeSuit("p1", "invalid"));
        assertNull(game.draw("p1", "1"));
        assertNull(game.play("p2", "2 4H"));
        assertNotNull(game.changeSuit("p1", "H"));
        assertEquals(2, table.getCurrentPlayer());
        assertNull(game.changeSuit("p1", "C"));
        assertEquals(ROUND_OVER, game.play("p2", "2 4H"));
    }

    @Test
    void reverseAndSkipWrapAround() {
        hand(1, "AC", "3D");
        hand(4, "QC", "6D");
        assertNotNull(game.play("p1", "1 AC"));
        assertEquals(4, table.getCurrentPlayer());
        assertEquals(Direction.RIGHT, table.getDirection());
        assertNotNull(game.play("p4", "4 QC"));
        assertEquals(2, table.getCurrentPlayer());
    }

    @Test
    void playableDrawMustBePlayed() {
        hand(1, "6C", "7D");
        deck("8S", "5D");
        assertEquals(MUST_PLAY, game.draw("p1", "1"));
        assertNull(game.draw("p1", "1"));
        assertEquals(INVALID, game.play("p1", "1 6C"));
        assertEquals(EIGHT, game.play("p1", "1 8S"));
    }

    @Test
    void thirdMissPassesUnlessHandHasPlayableCard() {
        hand(2, "3C", "5H");
        deck("3S", "7H", "9D", "4S", "5D", "6S", "9C");
        for (int i = 1; i <= 2; i++) {
            String id = String.valueOf(i);
            assertEquals(DREW, game.draw("p" + id, id));
            assertEquals(DREW, game.draw("p" + id, id));
            assertEquals(i == 1 ? PASSED : PLAYABLE, game.draw("p" + id, id));
        }
        assertNull(game.draw("p2", "2"));
        assertNotNull(game.play("p2", "2 3C"));
        assertEquals(3, table.getCurrentPlayer());
    }

    @Test
    void twoFindsLegalSequenceRegardlessOfHandOrder() {
        hand(1, "2C", "9H");
        hand(2, "4S", "4C", "5C");
        assertEquals(PLAYED, game.play("p1", "1 2C"));
        assertEquals(FIRST_OF_PAIR, game.play("p2", "2 4C"));
        assertNotNull(game.play("p2", "2 4S"));
        assertEquals(3, table.getCurrentPlayer());
    }

    @Test
    void consecutiveTwosDrawTwoThenFour() {
        hand(1, "2C", "9H");
        deck("2H", "9D", "5S", "6D", "6H", "7C");
        assertEquals(PENALTY, game.play("p1", "1 2C"));
        assertEquals(PENALTY, game.play("p2", "2 2H"));
        assertEquals(5, table.getPlayers().get(2).handSize());
        assertTrue(table.getCards().isEmpty());
    }

    @Test
    void emptyDeckScoresOnceAndRedealsForNextStarter() {
        deck();
        GameEvent result = game.draw("p1", "1");
        assertEquals(ROUND_OVER, result);
        assertEquals(4, table.getPlayers().get(0).getScore());
        assertEquals(2, table.getNextRound());
        assertNull(game.draw("p2", "2"));
        assertNull(game.start("p1"));
        assertNotNull(game.start("p2"));
        assertEquals(31, table.getCards().size());
        assertTrue(table.getPlayers().stream().allMatch(player -> player.handSize() == 5));
    }

    @Test
    void gameEndsAtThresholdEvenWhenDeckRunsOut() {
        deck();
        table.getPlayers().get(0).setScore(96);
        assertEquals(GAME_OVER, game.draw("p1", "1"));
        assertNull(game.draw("p1", "1"));
        assertNull(game.start("p1"));
        assertEquals(100, table.getPlayers().get(0).getScore());
    }

    private void deck(String... codes) {
        table.getCards().clear();
        for (String code : codes) {
            table.getCards().add(card(code));
        }
    }

    private void hand(int id, String... codes) {
        Player player = table.getPlayers().get(id - 1);
        player.resetCards();
        for (String code : codes) {
            player.addCard(card(code));
        }
    }

    private Card card(String code) {
        return new Card(code.substring(1), code.substring(0, 1));
    }
}
