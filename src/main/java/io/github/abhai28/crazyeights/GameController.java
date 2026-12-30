package io.github.abhai28.crazyeights;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GameController extends TextWebSocketHandler {
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final GameLogic rules;
    private final ObjectMapper json;
    private final TaskScheduler scheduler;

    public GameController(GameLogic rules, ObjectMapper json, TaskScheduler scheduler) {
        this.scheduler = scheduler;
        this.rules = rules;
        this.json = json;
    }

    enum Action { CREATE, JOIN, START, PLAY, DRAW, SUIT }
    record Command(Action action, String room, String token, String value, TableSettings settings) {}
    record Update(String room, String token, int connected, long revision, TableSettings settings, GameService.View game) {}
    record Membership(Room room, String token, int seat) {}

    private class Room {
        final GameData table = new GameData();
        final GameService game;
        final TableSettings settings;
        boolean botScheduled;

        Room(TableSettings settings) {
            this.settings = settings;
            game = new GameService(rules, table, settings);
        }

        boolean ready() {
            return online.size() == settings.humans();
        }

        final Map<String, WebSocketSession> online = new HashMap<>();
        Instant lastSeen = Instant.now();
        long revision;
        boolean expired;
    }

    GameData table(String name) {
        return rooms.get(name).table;
    }

    @Override
    protected void handleTextMessage(WebSocketSession socket, TextMessage message) throws IOException {
        if (message.getPayloadLength() > 512) {
            socket.close(CloseStatus.TOO_BIG_TO_PROCESS);
            return;
        }
        Command command;
        try {
            command = json.readValue(message.getPayload(), Command.class);
        } catch (JacksonException ex) {
            command = null;
        }
        if (command == null || command.action() == null) {
            error(socket, "Invalid command");
            return;
        }
        Membership member = (Membership) socket.getAttributes().get("member");
        if (member == null) {
            join(socket, command);
            return;
        }
        Room room = member.room();
        synchronized (room) {
            String key = member.token();
            if (room.online.get(key) != socket) return;
            if (!room.ready()) {
                error(socket, "Waiting for all human players");
                return;
            }
            GameEvent event = switch (command.action()) {
                case START -> room.game.start(key);
                case PLAY -> room.game.play(key, member.seat() + " " + command.value());
                case DRAW -> room.game.draw(key, String.valueOf(member.seat()));
                case SUIT -> room.game.changeSuit(key, command.value());
                case JOIN, CREATE -> null;
            };
            if (event == null || event == GameEvent.INVALID) {
                error(socket, "Invalid Selection");
                return;
            }
            room.revision++;
            publish(room);
        }
    }

    private void join(WebSocketSession socket, Command command) throws IOException {
        String name = command.room();
        boolean creating = command.action() == Action.CREATE;
        if ((!creating && command.action() != Action.JOIN) || name == null || !name.matches("[A-Z0-9_-]{1,24}")) {
            error(socket, "Enter a room code of 1 to 24 letters, numbers, underscores or dashes");
            return;
        }
        if (creating && (command.settings() == null || command.token() != null)) {
            error(socket, "Choose a valid table setup");
            return;
        }
        if (command.token() != null && !rooms.containsKey(name)) {
            error(socket, "Seat expired");
            return;
        }
        Room room;
        if (creating) {
            room = new Room(command.settings());
        } else {
            room = rooms.computeIfAbsent(name, ignored -> new Room(TableSettings.DEFAULT));
        }
        synchronized (room) {
            if (room.expired) {
                error(socket, "Room expired");
                return;
            }
            if (creating && rooms.putIfAbsent(name, room) != null) {
                error(socket, "Room code already in use. Try another code.");
                return;
            }
            String key = command.token();
            Integer seat;
            if (key == null) {
                key = UUID.randomUUID().toString();
                seat = room.game.join(key);
                if (seat == null) {
                    error(socket, "Room full. Choose another code.");
                    return;
                }
            } else if (room.game.seated(key)) {
                seat = room.game.view(key).seat();
            } else {
                error(socket, "Seat expired");
                return;
            }
            socket.getAttributes().put("member", new Membership(room, key, seat));
            socket.getAttributes().put("room", name);
            WebSocketSession old = room.online.put(key, socket);
            publish(room);
            if (old != null) old.close(CloseStatus.NORMAL);
        }
    }

    private void publish(Room room) {
        // Each socket receives only its own credential, hand and permitted actions.
        for (var entry : Map.copyOf(room.online).entrySet()) {
            WebSocketSession socket = entry.getValue();
            String token = entry.getKey();
            String name = (String) socket.getAttributes().get("room");
            try {
                send(socket, new Update(name, token, room.online.size(), room.revision, room.settings, room.game.view(token)));
            } catch (IOException | IllegalStateException ex) {
                room.online.remove(token, socket);
                room.lastSeen = Instant.now();
            }
        }
        scheduleBot(room);
    }

    // At most one pending action per room. Recheck readiness after the thinking delay.
    private void scheduleBot(Room room) {
        if (room.botScheduled || !room.ready() || !room.game.botTurn()) return;
        room.botScheduled = true;
        scheduler.schedule(() -> {
            synchronized (room) {
                room.botScheduled = false;
                if (room.expired || !room.ready() || !room.game.botTurn()) return;
                room.game.botStep();
                room.revision++;
                publish(room);
            }
        }, Instant.now().plusMillis(700));
    }

    private void error(WebSocketSession socket, String message) throws IOException {
        send(socket, Map.of("error", message));
    }

    private void send(WebSocketSession socket, Object payload) throws IOException {
        socket.sendMessage(new TextMessage(json.writeValueAsString(payload)));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession socket, CloseStatus status) {
        Membership member = (Membership) socket.getAttributes().get("member");
        if (member == null) return;
        Room room = member.room();
        synchronized (room) {
            if (room.online.remove(member.token(), socket)) {
                room.lastSeen = Instant.now();
                publish(room);
            }
        }
    }

    @Scheduled(fixedDelay = 60000)
    void cleanup() {
        expireBefore(Instant.now().minus(Duration.ofMinutes(10)));
    }

    void expireBefore(Instant cutoff) {
        rooms.forEach((name, room) -> {
            synchronized (room) {
                if (room.online.isEmpty() && room.lastSeen.isBefore(cutoff)) {
                    room.expired = true;
                    rooms.remove(name, room);
                }
            }
        });
    }
}
