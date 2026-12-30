import { useEffect, useRef, useState } from "react";
import {
  normalizeRoom,
  type Move,
  type TableSettings,
  type Snapshot,
} from "./game";

type Connection = "Connecting" | "Online" | "Reconnecting" | "Closed";

export function useGame() {
  const channel = useRef<WebSocket | null>(null);
  const [connection, setConnection] = useState<Connection>("Connecting");
  const [snapshot, setSnapshot] = useState<Snapshot | null>(null);
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  useEffect(() => {
    let disposed = false;
    let timer: number | undefined;
    let delay = 500;
    function connect() {
      const protocol = location.protocol === "https:" ? "wss:" : "ws:";
      const ws = new WebSocket(protocol + "//" + location.host + "/game");
      channel.current = ws;
      ws.onopen = () => {
        if (disposed) return;
        setConnection("Online");
        setError("");
        const token = sessionStorage.getItem("seat");
        if (token) {
          setPending(true);
          ws.send(
            JSON.stringify({
              action: "JOIN",
              room: sessionStorage.getItem("room"),
              token,
            }),
          );
        }
      };
      ws.onmessage = (e) => {
        if (disposed) return;
        delay = 500;
        setPending(false);
        const update: Snapshot | { error: string } = JSON.parse(e.data);
        if ("error" in update) {
          if (
            update.error === "Seat expired" ||
            update.error === "Room expired"
          ) {
            sessionStorage.removeItem("seat");
            setSnapshot(null);
          }
          setError(
            update.error === "Invalid Selection"
              ? "That card can’t be played. Try another card."
              : update.error,
          );
          return;
        }
        sessionStorage.setItem("seat", update.token);
        sessionStorage.setItem("room", update.room);
        setSnapshot(update);
        setError("");
      };
      ws.onclose = (e) => {
        if (disposed) return;
        setPending(false);
        if (e.code === 1000) {
          setConnection("Closed");
          setError("Session closed. Refresh to reconnect.");
          return;
        }
        setConnection("Reconnecting");
        timer = window.setTimeout(connect, delay);
        delay = Math.min(10000, delay * 2);
      };
    }
    connect();
    return () => {
      disposed = true;
      window.clearTimeout(timer);
      channel.current?.close();
    };
  }, []);
  const busy = connection !== "Online" || pending;
  function send(
    command:
      | Move
      | { action: "JOIN"; room: string }
      | { action: "CREATE"; room: string; settings: TableSettings },
  ) {
    if (busy || channel.current?.readyState !== WebSocket.OPEN) return;
    setPending(true);
    setError("");
    channel.current.send(JSON.stringify(command));
  }
  function join(value: string, settings?: TableSettings) {
    const room = normalizeRoom(value);
    if (!room)
      return setError("Use 1–24 letters, numbers, dashes or underscores.");
    if (settings) send({ action: "CREATE", room, settings });
    else send({ action: "JOIN", room });
  }
  return { connection, snapshot, error, busy, join, send };
}
