package io.github.abhai28.crazyeights;

import java.util.List;
import static io.github.abhai28.crazyeights.GameEvent.*;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** One four-seat table. Each command and disconnect updates the table atomically. */
public class GameService {
    private static final int SEATS = 4;
    private static final int SCORE_LIMIT = 100;
    private static final Pattern PLAY = Pattern.compile("[1-4] [A2-9TJQK][SCDH]");

    enum Phase { WAITING, PLAYING, CHOOSING_SUIT, FINISHED }

    private final GameLogic rules;
    private final GameData table;
    private final Map<String, Integer> seats = new HashMap<>();
    private Phase phase = Phase.WAITING;
    private int draws;
    private Card requiredCard;
    private int consecutiveTwos;
    private boolean pairRequired;
    private boolean completingPair;

    public GameService(GameLogic rules, GameData table) {
        this.rules = rules;
        this.table = table;
    }

    synchronized boolean seated(String session) {
        return seats.containsKey(session);
    }

    synchronized Integer join(String session) {
        if (seated(session) || phase != Phase.WAITING || seats.size() == SEATS) {
            return null;
        }
        if (seats.isEmpty()) {
            for (int id = 1; id <= SEATS; id++) {
                table.addPlayer(new Player(id));
            }
            dealRound(1);
        }
        int id = 1;
        while (seats.containsValue(id)) {
            id++;
        }
        seats.put(session, id);
        return id;
    }

    synchronized void leave(String session) {
        if (seats.remove(session) != null && seats.isEmpty()) {
            table.getPlayers().clear();
            phase = Phase.WAITING;
        }
    }

    synchronized GameEvent start(String session) {
        if (phase != Phase.WAITING || seats.size() != SEATS || !ownsTurn(session)) {
            return null;
        }
        phase = Phase.PLAYING;
        return STARTED;
    }

    synchronized GameEvent play(String session, String command) {
        if (phase != Phase.PLAYING || !ownsTurn(session)) {
            return null;
        }
        if (command == null || !PLAY.matcher(command).matches() || !command.startsWith(turn())) {
            return invalidPlay();
        }
        Player actor = player(table.getCurrentPlayer());
        int index = actor.getCardIndex(command.substring(2, 3), command.substring(3));
        if (index < 0) {
            return invalidPlay();
        }
        Card card = actor.getCard(index);
        if (!rules.matches(card, table.getTopCard()) || (requiredCard != null && requiredCard != card)
                || (pairRequired && !rules.canFollow(actor, card))) {
            return invalidPlay();
        }

        actor.removeCard(index);
        table.setTopCard(card);
        resetDraws();
        if (actor.handSize() == 0) {
            return finishRound();
        }

        boolean firstOfPair = pairRequired;
        pairRequired = false;
        completingPair = firstOfPair;
        if (card.rank() != Card.Rank.TWO) {
            consecutiveTwos = 0;
        }
        if (card.rank() == Card.Rank.EIGHT) {
            phase = Phase.CHOOSING_SUIT;
            return EIGHT;
        }
        if (firstOfPair) {
            return FIRST_OF_PAIR;
        }
        boolean reverse = card.rank() == Card.Rank.ACE;
        if (reverse) {
            table.setDirection(table.getDirection().reverse());
        }
        advance(card.rank() == Card.Rank.QUEEN ? 2 : 1);
        if (card.rank() == Card.Rank.TWO) {
            return resolveTwo(card);
        }
        if (reverse) {
            return REVERSED;
        }
        return PLAYED;
    }

    private GameEvent resolveTwo(Card two) {
        consecutiveTwos++;
        Player next = player(table.getCurrentPlayer());
        pairRequired = rules.canPlayPair(next, two);
        if (pairRequired) {
            return PLAYED;
        }
        int penalty = 2 * consecutiveTwos;
        if (table.getCards().size() < penalty) {
            return finishRound();
        }
        for (int i = 0; i < penalty; i++) {
            rules.drawCard(table.getCards(), next);
        }
        return PENALTY;
    }

    synchronized GameEvent changeSuit(String session, String suit) {
        if (phase != Phase.CHOOSING_SUIT || !ownsTurn(session) || suit == null || !suit.matches("[SCDH]")) {
            return null;
        }
        table.setTopCard(Card.declaredSuit(suit));
        phase = Phase.PLAYING;
        if (!completingPair) {
            advance(1);
        }
        return SUIT_CHANGED;
    }

    synchronized GameEvent draw(String session, String id) {
        if (phase != Phase.PLAYING || !ownsTurn(session) || !turn().equals(id)
                || requiredCard != null || draws >= 3 || pairRequired) {
            return null;
        }
        Player actor = player(table.getCurrentPlayer());
        if (!rules.drawCard(table.getCards(), actor)) {
            return finishRound();
        }
        draws++;
        Card drawn = actor.getCard(actor.handSize() - 1);
        if (rules.matches(drawn, table.getTopCard())) {
            requiredCard = drawn;
            return MUST_PLAY;
        }
        if (draws < 3) {
            return DREW;
        }
        if (actor.hand().stream().anyMatch(card -> rules.matches(card, table.getTopCard()))) {
            return PLAYABLE;
        }
        consecutiveTwos = 0;
        completingPair = false;
        advance(1);
        return PASSED;
    }

    private GameEvent finishRound() {
        rules.calculateScore(table.getPlayers());
        if (table.getPlayers().stream().anyMatch(player -> player.getScore() >= SCORE_LIMIT)) {
            phase = Phase.FINISHED;
            winner = table.getPlayers().stream().min(Comparator.comparingInt(Player::getScore)).orElseThrow().getID();
            return GAME_OVER;
        }
        dealRound(table.getNextRound() % SEATS + 1);
        return ROUND_OVER;
    }

    private void dealRound(int starter) {
        table.getCards().clear();
        rules.populateDeck(table.getCards());
        rules.shuffleDeck(table.getCards());
        table.setTopCard(rules.startGame(table.getCards(), table.getPlayers()));
        table.setNextRound(starter);
        table.setCurrentPlayer(starter);
        table.setDirection(Direction.LEFT);
        consecutiveTwos = 0;
        pairRequired = false;
        completingPair = false;
        winner = 0;
        resetDraws();
        phase = Phase.WAITING;
    }

    private void advance(int steps) {
        int delta = table.getDirection().step * steps;
        table.setCurrentPlayer(1 + Math.floorMod(table.getCurrentPlayer() - 1 + delta, SEATS));
        resetDraws();
    }

    private void resetDraws() {
        draws = 0;
        requiredCard = null;
    }

    private boolean ownsTurn(String session) {
        return seats.getOrDefault(session, 0) == table.getCurrentPlayer();
    }

    private GameEvent invalidPlay() {
        return INVALID;
    }

    private Player player(int id) { return table.getPlayers().get(id - 1); }
    private String turn() { return String.valueOf(table.getCurrentPlayer()); }
    private int winner;

    record View(int seat, Phase phase, int turn, String direction, String top, List<String> hand,
                List<Integer> scores, boolean canDraw, String required, int winner) {}

    synchronized View view(String key) {
        int seat = seats.get(key);
        boolean active = phase == Phase.PLAYING || phase == Phase.CHOOSING_SUIT;
        return new View(seat, phase, table.getCurrentPlayer(), table.getDirection().name().toLowerCase(java.util.Locale.ROOT),
                active ? table.getTopCard().code() : null,
                active ? player(seat).hand().stream().map(Card::code).toList() : List.of(),
                table.getPlayers().stream().map(Player::getScore).toList(),
                phase == Phase.PLAYING && ownsTurn(key) && requiredCard == null && draws < 3 && !pairRequired,
                ownsTurn(key) && requiredCard != null ? requiredCard.code() : null, winner);
    }
}
