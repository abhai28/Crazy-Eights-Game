"use strict";

const element = id => document.getElementById(id);
const visible = (id, show) => element(id).style.visibility = show ? "visible" : "hidden";
const suits = { spade: "S", heart: "H", club: "C", diamond: "D" };
const room = element("room");
const statusLine = element("status");
let socket;
let retry = 500;
let token = sessionStorage.getItem("seat");
room.value = sessionStorage.getItem("room") || "MAIN";

function send(action, value) {
  if (socket.readyState === WebSocket.OPEN) {
    socket.send(JSON.stringify({ action, value }));
  }
}

function join() {
  room.value = room.value.trim().toUpperCase();
  socket.send(JSON.stringify({ action: "JOIN", room: room.value, token }));
  visible("usernameBtn", false);
}

function connect() {
  const scheme = location.protocol === "https:" ? "wss:" : "ws:";
  socket = new WebSocket(scheme + "//" + location.host + "/game");
  socket.onopen = () => {
    retry = 500;
    if (token) return join();
    room.disabled = false;
    element("usernameBtn").disabled = false;
    statusLine.textContent = "Choose a room code and share it with three friends.";
    visible("usernameBtn", true);
  };
  socket.onclose = event => {
    document.querySelectorAll("input,button").forEach(item => item.disabled = true);
    if (event.code === 1000) {
      statusLine.textContent = "Session closed. Refresh to reconnect.";
      return;
    }
    statusLine.textContent = "Connection lost. Reconnecting…";
    setTimeout(connect, retry);
    retry = Math.min(10000, retry * 2);
  };
  socket.onmessage = event => {
    const update = JSON.parse(event.data);
    if (update.error) {
      if (update.error === "Invalid Selection") return alert(update.error);
      if (update.error === "Seat expired") {
        sessionStorage.removeItem("seat");
        token = null;
      }
      statusLine.textContent = update.error;
      visible("usernameBtn", !token);
      room.disabled = !!token;
      element("usernameBtn").disabled = false;
      return;
    }
    token = update.token;
    sessionStorage.setItem("seat", token);
    sessionStorage.setItem("room", update.room);
    room.value = update.room;
    room.disabled = true;
    render(update.game, update.connected);
    document.body.dataset.update = String(update.revision);
  };
}

function render(game, connected) {
  const ready = connected === 4;
  const mine = ready && game.turn === game.seat;
  const playing = game.phase === "PLAYING";
  const choosing = game.phase === "CHOOSING_SUIT";
  const finished = game.phase === "FINISHED";
  element("playerID").textContent = "Player: " + game.seat;
  element("turnID").textContent = finished ? "" : "Turn: " + game.turn;
  element("direction").textContent = game.direction;
  element("winMSG").textContent = finished ? "WINNER IS PLAYER " + game.winner : "";
  statusLine.textContent = !ready ? connected + "/4 connected. Waiting for players."
    : finished ? "Game over" : choosing ? "Player " + game.turn + " chooses a suit"
    : !playing ? "Player " + game.turn + " starts the round"
    : game.required ? "Play the card you just drew." : "";
  visible("startBtn", mine && game.phase === "WAITING");
  element("startBtn").disabled = !mine;
  visible("draw", playing || choosing);
  element("draw").disabled = !ready || !game.canDraw;
  for (const id of Object.keys(suits)) {
    visible(id, mine && choosing);
    element(id).disabled = !mine || !choosing;
  }
  element("scoreList").replaceChildren(...game.scores.map((score, index) => {
    const item = document.createElement("li");
    item.id = "p" + (index + 1);
    item.textContent = "Player " + (index + 1) + ": " + score;
    return item;
  }));
  const pile = element("topCardCol");
  pile.replaceChildren();
  if (game.top) {
    const top = new Image();
    top.className = "topCard";
    top.id = top.alt = game.top;
    top.src = "/cards/" + game.top + (game.top.length === 1 ? ".jpg" : ".svg");
    pile.append(top);
  }
  element("hand").replaceChildren(...game.hand.map(code => {
    const card = document.createElement("input");
    card.type = "image";
    card.className = "card";
    card.id = card.alt = code;
    card.src = "/cards/" + code + ".svg";
    card.disabled = !mine || !playing || (!!game.required && game.required !== code);
    card.onclick = () => send("PLAY", code);
    return card;
  }));
}

element("usernameBtn").onclick = join;
element("startBtn").onclick = () => send("START");
element("draw").onclick = () => send("DRAW");
for (const [id, suit] of Object.entries(suits)) {
  element(id).onclick = () => send("SUIT", suit);
}
connect();
