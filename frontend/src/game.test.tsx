import { describe, it, expect } from "vitest";
import { renderToStaticMarkup } from "react-dom/server";
import { Face } from "./Cards";
import {
  suits,
  seatName,
  ranks,
  normalizeRoom,
  newRoom,
  canMatch,
  cardName,
  type Suit,
  type Card,
} from "./game";

describe("room codes", () => {
  it("validates and normalizes codes before joining", () => {
    expect(normalizeRoom("  table_2-a ")).toBe("TABLE_2-A");
    for (const bad of ["", "a b", "a".repeat(25), "a/b"])
      expect(normalizeRoom(bad)).toBeNull();
    expect(newRoom()).toMatch(/^[A-Z2-9]{6}$/);
  });
});
describe("playing cards", () => {
  it("renders 52 distinct and named faces", () => {
    const deck = (Object.keys(suits) as Suit[]).flatMap((s) =>
      ranks.map((r) => (r + s) as Card),
    );
    const faces = deck.map((code) =>
      renderToStaticMarkup(<Face code={code} />),
    );
    expect(new Set(faces).size).toBe(52);
    expect(new Set(deck.map(cardName)).size).toBe(52);
    expect(cardName("TC")).toBe("10 of Clubs");
    expect(cardName("S")).toBe("Spades");
  });
  it("highlights matching suits, matching ranks, and wild eights", () => {
    expect(canMatch("3H", "QH")).toBe(true);
    expect(canMatch("3H", "3D")).toBe(true);
    expect(canMatch("8C", "D")).toBe(true);
    expect(canMatch("AH", "H")).toBe(true);
    expect(canMatch("JS", "C")).toBe(false);
    expect(canMatch("JS", "3H")).toBe(false);
    expect(canMatch("8H", null)).toBe(false);
  });
});

describe("table seats", () => {
  it("numbers bots after human seats for each supported table size", () => {
    for (let players = 2; players <= 6; players++) {
      for (let bots = 0; bots < players; bots++) {
        const humans = players - bots;
        const settings = { players, bots, difficulty: "MEDIUM" as const };
        expect(seatName(humans, settings)).toBe("Player " + humans);
        if (bots > 0) {
          expect(seatName(humans + 1, settings)).toBe("Bot 1");
          expect(seatName(players, settings)).toBe("Bot " + bots);
        }
      }
    }
  });
});
