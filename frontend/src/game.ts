export type Suit = "C" | "D" | "H" | "S";
export const suits = {
  H: { name: "Hearts", id: "heart" },
  S: { name: "Spades", id: "spade" },
  D: { name: "Diamonds", id: "diamond" },
  C: { name: "Clubs", id: "club" },
} as const;
export const ranks = [
  "A",
  "2",
  "3",
  "4",
  "5",
  "6",
  "7",
  "8",
  "9",
  "T",
  "J",
  "Q",
  "K",
] as const;
export type Rank = (typeof ranks)[number];
export type Card = `${Rank}${Suit}`;
export type Game = {
  phase: "WAITING" | "PLAYING" | "CHOOSING_SUIT" | "FINISHED";
  seat: number;
  turn: number;
  direction: "left" | "right";
  top: Card | Suit | null;
  hand: Card[];
  scores: number[];
  canDraw: boolean;
  canStart: boolean;
  required: Card | null;
  winner: number;
};
export const difficulties = ["EASY", "MEDIUM", "HARD"] as const;
export type TableSettings = {
  players: number;
  bots: number;
  difficulty: (typeof difficulties)[number];
};
export function seatName(seat: number, settings: TableSettings) {
  const humans = settings.players - settings.bots;
  return seat > humans ? "Bot " + (seat - humans) : "Player " + seat;
}
export type Snapshot = {
  settings: TableSettings;
  room: string;
  token: string;
  connected: number;
  revision: number;
  game: Game;
};
export type Move =
  | { action: "PLAY"; value: Card }
  | { action: "SUIT"; value: Suit }
  | { action: "START" | "DRAW" };
export function cardName(code: Card | Suit) {
  const suit = suits[code.slice(-1) as Suit].name;
  if (code.length === 1) return suit;
  const names: Partial<Record<Rank, string>> = {
    A: "Ace",
    T: "10",
    J: "Jack",
    Q: "Queen",
    K: "King",
  };
  return `${names[code[0] as Rank] ?? code[0]} of ${suit}`;
}
export function canMatch(card: Card, top: Game["top"]) {
  return (
    !!top &&
    (card[0] === "8" ||
      card[1] === top.slice(-1) ||
      (top.length === 2 && card[0] === top[0]))
  );
}
export function normalizeRoom(value: string) {
  const code = value.trim().toUpperCase();
  return /^[A-Z0-9_-]{1,24}$/.test(code) ? code : null;
}
export function newRoom() {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  return Array.from(
    crypto.getRandomValues(new Uint8Array(6)),
    (n) => alphabet[n % alphabet.length],
  ).join("");
}
