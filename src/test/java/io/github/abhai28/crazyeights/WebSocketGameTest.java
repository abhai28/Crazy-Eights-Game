package io.github.abhai28.crazyeights;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketGameTest {
    @LocalServerPort int port;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void roomsIsolateSecretsAndReconnectRestoresThePrivateHand() throws Exception {
        try (var first = new Browser(); var second = new Browser(); var third = new Browser();
             var fourth = new Browser(); var other = new Browser(); var resumed = new Browser()) {
            first.join("A");
            String token = first.next().get("token").asString();
            other.join("B");
            assertEquals(1, other.next().get("game").get("seat").asInt());
            second.join("A");
            first.next();
            assertEquals(2, second.next().get("game").get("seat").asInt());
            third.join("A");
            first.next();
            second.next();
            third.next();
            fourth.join("A");
            for (Browser browser : new Browser[]{first, second, third, fourth}) {
                assertEquals(4, browser.next().get("connected").asInt());
            }
            second.send(Map.of("action", "START"));
            assertTrue(second.next().has("error"));
            first.send(Map.of("action", "START"));
            JsonNode hand = first.next().get("game").get("hand");
            assertEquals(5, hand.size());
            JsonNode peer = second.next();
            assertFalse(peer.toString().contains(token));
            for (JsonNode card : hand) assertFalse(peer.toString().contains("\"" + card.asString() + "\""));
            assertTrue(other.messages.isEmpty());
            second.send(Map.of("action", "DRAW"));
            assertTrue(second.next().has("error"));
            first.close();
            assertEquals(3, second.next().get("connected").asInt());
            resumed.send(Map.of("action", "JOIN", "room", "A", "token", token));
            assertEquals(hand, resumed.next().get("game").get("hand"));
            resumed.send(Map.of("action", "DRAW"));
            assertEquals(6, resumed.next().get("game").get("hand").size());
            assertTrue(other.messages.isEmpty());
        }
    }

    @Test
    void mixedTableWaitsForHumansAndResumesAfterDisconnection() throws Exception {
        try (var host = new Browser(); var friend = new Browser(); var extra = new Browser();
             var resumed = new Browser()) {
            var create = Map.of("action", "CREATE", "room", "MIXED",
                    "settings", Map.of("players", 6, "bots", 4, "difficulty", "EASY"));
            host.send(create);
            assertEquals(4, host.next().get("settings").get("bots").asInt());
            host.send(Map.of("action","START"));
            assertTrue(host.next().has("error"));
            friend.send(create);
            assertTrue(friend.next().has("error"));
            friend.join("MIXED");
            var key = friend.next().get("token").asString();
            assertEquals(2, host.next().get("connected").asInt());
            extra.join("MIXED");
            assertTrue(extra.next().has("error"));
            host.send(Map.of("action","START"));
            assertEquals(6,host.next().get("game").get("scores").size());
            friend.close();
            assertEquals(1,host.next().get("connected").asInt());
            host.send(Map.of("action","DRAW"));
            assertTrue(host.next().has("error"));
            resumed.send(Map.of("action","JOIN","room","MIXED","token",key));
            assertEquals("EASY",resumed.next().get("settings").get("difficulty").asString());
            assertEquals(2,host.next().get("connected").asInt());
        }
    }

    @Test
    void soloTableAutomaticallyPlaysTheBotTurn() throws Exception {
        try (var human = new Browser()) {
            human.send(Map.of("action", "CREATE", "room", "SOLO",
                    "settings", Map.of("players", 1, "bots", 0, "difficulty", "MEDIUM")));
            assertTrue(human.next().has("error"));
            human.send(Map.of("action", "CREATE", "room", "SOLO",
                    "settings", Map.of("players", 2, "bots", 1, "difficulty", "MEDIUM")));
            assertEquals(1,human.next().get("connected").asInt());
            var table = controller.table("SOLO");
            table.setTopCard(new Card("D","3"));
            var first = table.getPlayers().get(0);
            var second = table.getPlayers().get(1);
            first.resetCards();
            second.resetCards();
            first.addCard(new Card("D","4"));
            first.addCard(new Card("C","6"));
            second.addCard(new Card("D","5"));
            second.addCard(new Card("S","9"));
            human.send(Map.of("action","START"));
            human.next();
            human.send(Map.of("action","PLAY","value","4D"));
            assertEquals(2,human.next().get("game").get("turn").asInt());
            var next = human.next().get("game");
            assertEquals("5D",next.get("top").asString());
            assertEquals(1,next.get("turn").asInt());
        }
    }

    @org.springframework.beans.factory.annotation.Autowired GameController controller;

    private class Browser implements WebSocket.Listener, AutoCloseable {
        final LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();
        final StringBuilder buffer = new StringBuilder();
        final WebSocket socket = client.newWebSocketBuilder()
                .buildAsync(URI.create("ws://localhost:" + port + "/game"), this).join();

        void join(String room) { send(Map.of("action", "JOIN", "room", room)); }
        void send(Map<String, ?> data) { socket.sendText(json.writeValueAsString(data), true).join(); }

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                messages.add(buffer.toString());
                buffer.setLength(0);
            }
            ws.request(1);
            return null;
        }

        JsonNode next() throws Exception {
            String message = messages.poll(5, TimeUnit.SECONDS);
            assertNotNull(message, "Timed out waiting for a game update");
            return json.readTree(message);
        }

        @Override
        public void close() {
            if (!socket.isOutputClosed()) socket.sendClose(1000, "").join();
        }
    }
}
