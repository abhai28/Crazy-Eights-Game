import { useState } from "react";
import {
  ArrowRight,
  Check,
  Copy,
  RotateCcw,
  RotateCw,
  Trophy,
} from "lucide-react";
import { Face, Back, SymbolMark } from "./Cards";
import {
  canMatch,
  cardName,
  suits,
  type Suit,
  type Move,
  type Snapshot,
} from "./game";
import mascot from "./mascot.svg";

function RoomCode({ room }: { room: string }) {
  const [copied, setCopied] = useState(false);
  async function copy() {
    try {
      await navigator.clipboard.writeText(room);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      window.prompt("Copy the room code", room);
    }
  }
  return (
    <button title="Copy room code" className="code" onClick={copy}>
      Room <strong>{room}</strong>
      {copied ? <Check size={16} /> : <Copy size={16} />}
      <span className="sr" aria-live="polite">
        {copied ? "Copied" : "Copy code"}
      </span>
    </button>
  );
}
type Props = {
  snapshot: Snapshot;
  busy: boolean;
  send: (command: Move) => void;
  error: string;
};
function turnMessage({ game, connected }: Snapshot) {
  const { phase, turn, seat, required } = game;
  if (connected !== 4) return connected + "/4 connected. Waiting for players.";
  if (phase === "WAITING") return "Player " + turn + " starts the round";
  if (phase === "CHOOSING_SUIT") {
    return seat === turn
      ? "Choose a suit"
      : "Player " + turn + " is choosing a suit";
  }
  if (required) return "Play the " + cardName(required);
  return seat === turn ? "Your turn" : "Player " + turn + "’s turn";
}

export function Table({ snapshot, busy, send, error }: Props) {
  const { game, connected, room, revision } = snapshot;
  const { seat, turn, phase, scores, top, hand, direction, required } = game;
  const ready = connected === 4;
  const mine = ready && seat === turn;
  const active = phase === "PLAYING" || phase === "CHOOSING_SUIT";
  const choosing = phase === "CHOOSING_SUIT";
  const finished = phase === "FINISHED";
  return (
    <main className="table" data-update={revision}>
      <div className="info">
        <RoomCode room={room} />
        <span id="playerID">Player: {seat}</span>
        {active && (
          <>
            <span id="turnID">Turn: {turn}</span>
            <span id="direction">
              {direction === "left" ? (
                <RotateCcw size={17} />
              ) : (
                <RotateCw size={17} />
              )}
              {direction}
            </span>
          </>
        )}
      </div>
      <ol className="scores" aria-label="Scores">
        {scores.map((score, i) => (
          <li key={i} className={turn === i + 1 && !finished ? "current" : ""}>
            <SymbolMark suit={Object.keys(suits)[i] as Suit} />
            <span id={"p" + (i + 1)}>
              Player {i + 1}: {score}
            </span>
            {seat === i + 1 && <small>You</small>}
          </li>
        ))}
      </ol>
      <section className={active ? "board" : "waiting"}>
        {!active && !finished && <img className="mascot" src={mascot} alt="" />}
        {finished ? (
          <>
            <Trophy size={58} />
            <h1 id="winMSG">WINNER IS PLAYER {game.winner}</h1>
            <button
              className="action"
              onClick={() => {
                sessionStorage.removeItem("seat");
                sessionStorage.removeItem("room");
                location.assign("/");
              }}
            >
              Back to lobby
            </button>
          </>
        ) : (
          <>
            {!active && (
              <h1>{ready ? "Ready to play!" : "Gather your crew"}</h1>
            )}
            <h2 id="status" role="status">
              {turnMessage(snapshot)}
            </h2>
            {!active && !ready && (
              <p>
                Share room code <strong>{room}</strong> with your friends.
              </p>
            )}
          </>
        )}
        <button
          className="action"
          id="startBtn"
          hidden={phase !== "WAITING" || !mine}
          disabled={busy}
          onClick={() => send({ action: "START" })}
        >
          Start round <ArrowRight size={20} />
        </button>
        <div className="piles" hidden={!active}>
          <button
            id="draw"
            className="pile"
            disabled={busy || !ready || !game.canDraw}
            onClick={() => send({ action: "DRAW" })}
          >
            <Back />
            <span>Draw card</span>
          </button>
          {top && (
            <div className="pile">
              <div
                id={top}
                className="topCard"
                role="img"
                aria-label={cardName(top)}
              >
                <Face code={top} />
              </div>
              <span>
                {top.length === 1 ? suits[top as Suit].name : "Top card"}
              </span>
            </div>
          )}
        </div>
        {mine && choosing && (
          <div className="choices">
            {(Object.keys(suits) as Suit[]).map((suit) => (
              <button
                key={suit}
                disabled={busy}
                id={suits[suit].id}
                onClick={() => send({ action: "SUIT", value: suit })}
              >
                <SymbolMark suit={suit} />
                {suits[suit].name}
              </button>
            ))}
          </div>
        )}
        {error && (
          <p className="notice" role="alert">
            {error}
          </p>
        )}
      </section>
      {active && (
        <section className="hand">
          <h3>
            Your hand <span>{hand.length}</span>
          </h3>
          <div className="cards">
            {hand.map((code) => {
              const enabled =
                mine && !choosing && (!required || required === code);
              return (
                <button
                  key={code}
                  id={code}
                  className="card"
                  disabled={!enabled || busy}
                  aria-label={cardName(code)}
                  data-match={enabled && canMatch(code, top)}
                  onClick={() => send({ action: "PLAY", value: code })}
                >
                  <Face code={code} />
                </button>
              );
            })}
          </div>
        </section>
      )}
    </main>
  );
}
