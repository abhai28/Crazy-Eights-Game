import { StrictMode, useRef, useState } from "react";
import { createRoot } from "react-dom/client";
import { ArrowRight, CircleHelp, Shuffle, Users, X } from "lucide-react";
import "@fontsource/caprasimo/latin.css";
import "@fontsource-variable/dm-sans";
import { newRoom, normalizeRoom, type TableSettings } from "./game";
import { useGame } from "./useGame";
import { Setup } from "./Setup";
import { Table } from "./Table";
import mascot from "./mascot.svg";
import "./styles.css";

function Rules() {
  const dialog = useRef<HTMLDialogElement>(null);
  return (
    <>
      <button className="subtle" onClick={() => dialog.current?.showModal()}>
        <CircleHelp size={19} />
        How to play
      </button>
      <dialog
        aria-labelledby="rulesTitle"
        ref={dialog}
        onClick={(e) => {
          if (e.target === e.currentTarget) dialog.current?.close();
        }}
      >
        <article>
          <button
            className="close"
            aria-label="Close rules"
            onClick={() => dialog.current?.close()}
          >
            <X />
          </button>
          <h2 id="rulesTitle">How to play</h2>
          <p>
            Two to six players start with five cards each. Empty your hand first
            to end the round.
          </p>
          <h3>On your turn</h3>
          <p>
            Match the top card’s rank or suit, or play an eight. You can draw up
            to three times. If you draw a match, play that card.
          </p>
          <dl>
            {[
              ["8", "Wild. Choose the next suit."],
              ["A", "Reverse the direction of play."],
              ["Q", "Skip the next player."],
              [
                "2",
                "The next player must play two legal cards in a row if possible. Otherwise they draw two, then take a turn. Consecutive twos increase the penalty by two.",
              ],
            ].map(([rank, rule]) => (
              <div key={rank}>
                <dt>{rank}</dt>
                <dd>{rule}</dd>
              </div>
            ))}
          </dl>
          <h3>Lowest score wins</h3>
          <p>
            Cards left in hand add points. Eights count 50, face cards 10, aces
            1 and other cards their number. The game ends when anyone reaches
            100.
          </p>
        </article>
      </dialog>
    </>
  );
}
function Lobby({
  busy,
  join,
  error,
}: {
  busy: boolean;
  join: (room: string, settings?: TableSettings) => void;
  error: string;
}) {
  const [code, setCode] = useState(
    () =>
      normalizeRoom(new URLSearchParams(location.search).get("room") ?? "") ??
      sessionStorage.getItem("room") ??
      "MAIN",
  );
  const [creating, setCreating] = useState(false);
  const [settings, setSettings] = useState<TableSettings>({
    players: 4,
    bots: 3,
    difficulty: "MEDIUM",
  });
  const [customCode, setCustomCode] = useState(newRoom);
  const roomCode = creating ? customCode : code;
  const editCode = creating ? setCustomCode : setCode;
  return (
    <main className={creating ? "lobby configuring" : "lobby"}>
      <img className="mascot" src={mascot} alt="" />
      <h1>
        Crazy <em>Eights</em>
      </h1>
      <p className="tagline">
        Match the cards. Play your eights. Be first out.
      </p>
      <form
        className="paper join"
        onSubmit={(e) => {
          e.preventDefault();
          join(roomCode, creating ? settings : undefined);
        }}
      >
        <div className="modes" role="group" aria-label="Game mode">
          <button
            type="button"
            aria-pressed={!creating}
            onClick={() => setCreating(false)}
          >
            Join room
          </button>
          <button
            type="button"
            id="newGame"
            aria-pressed={creating}
            onClick={() => setCreating(true)}
          >
            Create game
          </button>
        </div>
        {creating && <Setup settings={settings} onChange={setSettings} />}
        <div className="formTop">
          <label htmlFor="room">Room code</label>
          <button
            type="button"
            className="random"
            onClick={() => editCode(newRoom())}
          >
            <Shuffle size={15} />
            Randomize
          </button>
        </div>
        <div className="entry">
          <input
            id="room"
            spellCheck={false}
            maxLength={24}
            value={roomCode}
            autoComplete="off"
            autoCapitalize="characters"
            placeholder="Enter code"
            onChange={(e) => editCode(e.target.value.toUpperCase())}
          />
          <button className="action" id="joinRoom" disabled={busy}>
            {creating ? "Create room" : "Join room"} <ArrowRight size={21} />
          </button>
        </div>
        {error && <p role="alert">{error}</p>}
        <p className="hint">
          {creating
            ? settings.bots === settings.players - 1
              ? "Ready for solo play. No other tabs needed."
              : "Share this code with the other human players."
            : "Enter a friend’s code or create a game with bots."}
        </p>
      </form>
      <div className="meta">
        <Users size={17} />
        2–6 players <span /> 52 cards <span /> 100 points
      </div>
    </main>
  );
}
function App() {
  const { connection, snapshot, error, busy, join, send } = useGame();
  return (
    <>
      <header>
        <div className="brand">
          <span aria-hidden="true" className="logo">
            8
          </span>
          Crazy Eights
        </div>
        <div className="tools">
          <span
            className="connection"
            data-online={connection === "Online"}
            role="status"
          >
            {connection}
          </span>
          <Rules />
        </div>
      </header>
      {snapshot ? (
        <Table snapshot={snapshot} busy={busy} send={send} error={error} />
      ) : (
        <Lobby busy={busy} join={join} error={error} />
      )}
    </>
  );
}

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
