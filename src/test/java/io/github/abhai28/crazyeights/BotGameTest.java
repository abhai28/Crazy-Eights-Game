package io.github.abhai28.crazyeights;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Random;

import static io.github.abhai28.crazyeights.GameEvent.*;
import static io.github.abhai28.crazyeights.TableSettings.Difficulty.*;
import static org.junit.jupiter.api.Assertions.*;

class BotGameTest {
    private final GameData table = new GameData();

    private GameService start(int count, int bots) {
        GameService game = new GameService(new GameLogic(), table, new TableSettings(count, bots, HARD));
        for (int id = 1; id <= count - bots; id++) {
            assertNull(game.start("p1"));
            assertEquals(id, game.join("p" + id));
        }
        assertNull(game.join("extra"));
        assertEquals(STARTED, game.start("p1"));
        return game;
    }

    private void hand(int seat, String... codes) {
        Player player = table.getPlayers().get(seat - 1);
        player.resetCards();
        for (String code : codes) player.addCard(new Card(code.substring(1), code.substring(0, 1)));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6})
    void dealReverseSkipAndRotate(int count) {
        var game = start(count, 0);
        assertEquals(51 - 5 * count, table.getCards().size());
        assertEquals(count, game.view("p1").scores().size());
        for (int n = 1; n <= count; n++) hand(n, "3C");
        table.setTopCard(new Card("C","4"));
        hand(1, "AC","3C");
        hand(count, "QC","3C");
        assertEquals(REVERSED, game.play("p1","1 AC"));
        assertEquals(count, table.getCurrentPlayer());
        assertEquals(PLAYED, game.play("p" + count, count + " QC"));
        int next = count == 2 ? 2 : count - 2;
        assertEquals(next, table.getCurrentPlayer());
        assertEquals(ROUND_OVER, game.play("p" + next, next + " 3C"));
        assertEquals(2, table.getCurrentPlayer());
        assertEquals(STARTED, game.start("p2"));
    }

    @Test
    void hostStartsBotRoundAndBotChoosesASuit() {
        var game = start(2,1);
        table.setTopCard(new Card("H","A"));
        hand(1,"5H");
        hand(2,"4D");
        assertEquals(ROUND_OVER, game.play("p1","1 5H"));
        assertTrue(game.view("p1").canStart());
        assertFalse(game.botTurn());
        assertEquals(STARTED, game.start("p1"));
        hand(2,"8S","5C","6C");
        table.setTopCard(new Card("H","A"));
        assertTrue(game.botTurn());
        assertEquals(EIGHT, game.botStep());
        assertEquals(SUIT_CHANGED, game.botStep());
        assertEquals("C",game.view("p1").top());
        assertNull(game.botStep());
    }

    @Test
    void botDrawsAndPlaysRequiredCard() {
        var game = start(6,5);
        table.setTopCard(new Card("H","3"));
        hand(1,"4H","7C");
        hand(2,"3S");
        table.getCards().add(0, new Card("D","4"));
        assertEquals(PLAYED, game.play("p1","1 4H"));
        assertEquals(MUST_PLAY, game.botStep());
        assertEquals(PLAYED, game.botStep());
        assertEquals("4D", game.view("p1").top());
        assertEquals(3, table.getCurrentPlayer());
    }

    @Test
    void botCompletesAPairWithoutGivingTheTurnAway() {
        var game = start(3,1);
        table.setTopCard(new Card("C","4"));
        hand(1,"5C","9H");
        hand(2,"2C","9S");
        hand(3,"4C","4H","6S");
        game.play("p1","1 5C");
        assertEquals(PLAYED, game.play("p2","2 2C"));
        assertEquals(FIRST_OF_PAIR, game.botStep());
        assertEquals(PLAYED, game.botStep());
        assertEquals(1, table.getCurrentPlayer());
    }

    @Test
    void strategiesChooseAmongLegalCards() {
        var choices = List.of(new Card("H","8"), new Card("H","Q"), new Card("H","3"));
        assertEquals("8H", new BotStrategy(MEDIUM,new Random(0)).chooseCard(choices,choices).code());
        assertEquals("QH", new BotStrategy(HARD,new Random(0)).chooseCard(choices,choices).code());
        var easy = new BotStrategy(EASY,new Random(0));
        assertEquals(3, java.util.stream.IntStream.range(0,50)
                .mapToObj(i -> easy.chooseCard(choices,choices)).distinct().count());
    }

    @org.junit.jupiter.params.provider.EnumSource(TableSettings.Difficulty.class)
    @ParameterizedTest
    void soloMatchesFinishAtEverySize(TableSettings.Difficulty difficulty) {
        for (int size = 2; size <= 6; size++) {
            var state = new GameData();
            var game = new GameService(new GameLogic(), state, new TableSettings(size, size - 1, difficulty));
            game.join("host");
            for (int steps = 0; steps < 5000; steps++) {
                var view = game.view("host");
                if (view.phase() == GameService.Phase.FINISHED) break;
                GameEvent event;
                if (view.canStart()) {
                    event = game.start("host");
                } else if (game.botTurn()) {
                    event = game.botStep();
                } else if (view.phase() == GameService.Phase.CHOOSING_SUIT) {
                    event = game.changeSuit("host", view.hand().get(0).substring(1));
                } else {
                    event = INVALID;
                    for (String code : view.hand()) {
                        event = game.play("host", "1 " + code);
                        if (event != INVALID) break;
                    }
                    if (event == INVALID) event = game.draw("host","1");
                }
                assertNotNull(event);
                assertNotEquals(INVALID, event);
            }
            assertEquals(GameService.Phase.FINISHED, game.view("host").phase());
            assertTrue(game.view("host").scores().stream().anyMatch(score -> score >= 100));
        }
    }

    @Test
    void invalidTablesAreRejected() {
        for (int count : new int[]{1,7}) {
            assertThrows(IllegalArgumentException.class, () -> new TableSettings(count,0,EASY));
        }
        assertThrows(IllegalArgumentException.class, () -> new TableSettings(3,3,EASY));
        assertThrows(IllegalArgumentException.class, () -> new TableSettings(3,-1,EASY));
        assertThrows(IllegalArgumentException.class, () -> new TableSettings(3,1,null));
    }
}
