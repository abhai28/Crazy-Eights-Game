import { difficulties, type TableSettings } from "./game";
import { Bot } from "lucide-react";

const levels = {
  EASY: "Picks a random legal card.",
  MEDIUM: "Plays high-point cards first.",
  HARD: "Plans follow-ups and saves wild cards.",
};

export function Setup({
  settings,
  onChange,
}: {
  settings: TableSettings;
  onChange: (settings: TableSettings) => void;
}) {
  const { players, bots, difficulty } = settings;
  const humans = players - bots;
  function resize(total: number) {
    onChange({
      ...settings,
      players: total,
      bots: Math.max(0, total - humans),
    });
  }
  return (
    <section aria-label="Table settings" className="setup">
      <div className="sizes">
        <label>
          Players
          <select
            id="players"
            value={players}
            onChange={(e) => resize(Number(e.target.value))}
          >
            {[2, 3, 4, 5, 6].map((n) => (
              <option key={n} value={n}>
                {n} total
              </option>
            ))}
          </select>
        </label>
        <label>
          AI opponents
          <select
            id="bots"
            value={bots}
            onChange={(e) =>
              onChange({ ...settings, bots: Number(e.target.value) })
            }
          >
            {Array.from({ length: players }, (_, i) => (
              <option key={i} value={i}>
                {i === 0 ? "None" : i + " bot" + (i > 1 ? "s" : "")}
              </option>
            ))}
          </select>
        </label>
      </div>
      <p className="summary">
        You
        {humans > 1
          ? " + " + (humans - 1) + (humans === 2 ? " friend" : " friends")
          : ""}
        {bots > 0 ? " + " + bots + (bots === 1 ? " bot" : " bots") : ""}
      </p>
      {bots > 0 && (
        <fieldset>
          <legend>
            <Bot size={18} />
            Bot difficulty
          </legend>
          <div className="levels">
            {difficulties.map((level) => (
              <button
                key={level}
                type="button"
                aria-pressed={difficulty === level}
                onClick={() => onChange({ ...settings, difficulty: level })}
              >
                {level[0] + level.slice(1).toLowerCase()}
              </button>
            ))}
          </div>
          <p className="summary">{levels[difficulty]}</p>
        </fieldset>
      )}
    </section>
  );
}
