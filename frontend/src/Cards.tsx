import { type Card, type Rank, type Suit } from "./game";
const paths = {
  H: "M0 32C-6 23-38 6-38-13C-38-33-15-42 0-22C15-42 38-33 38-13C38 6 6 23 0 32Z",
  S: "M0-35C-8-22-33-12-33 7C-33 25-13 29-4 17Q-5 28-14 33H14Q5 28 4 17C13 29 33 25 33 7C33-12 8-22 0-35Z",
  D: "M0-39Q12-20 31 0Q12 20 0 39Q-12 20-31 0Q-12-20 0-39Z",
  C: "M0-33A16 16 0 0 1 11-5A17 17 0 1 1 4 18Q5 28 13 33H-13Q-5 28-4 18A17 17 0 1 1-11-5A16 16 0 0 1 0-33",
};
export function SymbolMark({ suit }: { suit: Suit }) {
  return (
    <svg viewBox="-40 -40 80 80" aria-hidden="true" className={"suit " + suit}>
      <path d={paths[suit]} fill="currentColor" />
    </svg>
  );
}
function Pip({
  suit,
  x = 0,
  y = 0,
  size = 1,
}: {
  suit: Suit;
  x?: number;
  y?: number;
  size?: number;
}) {
  return (
    <path
      transform={`translate(${x} ${y}) scale(${size}) rotate(${y > 0 ? 180 : 0})`}
      fill="currentColor"
      d={paths[suit]}
    />
  );
}

const columns = (...ys: number[]) =>
  ys.flatMap((y) => [
    [-18, y],
    [18, y],
  ]);
const four = columns(-43, 43);
const six = columns(-43, 0, 43);
const pips: Partial<Record<Rank, number[][]>> = {
  "2": [
    [0, -39],
    [0, 39],
  ],
  "3": [
    [0, -44],
    [0, 0],
    [0, 44],
  ],
  "4": four,
  "5": [...four, [0, 0]],
  "6": six,
  "7": [...six, [0, -22]],
  "8": [...six, [0, -22], [0, 22]],
  "9": [...columns(-47, -16, 16, 47), [0, 0]],
  T: [...columns(-47, -16, 16, 47), [0, -32], [0, 32]],
};
function Portrait({ rank, suit }: { rank: Rank; suit: Suit }) {
  const king = rank === "K",
    queen = rank === "Q";
  return (
    <g
      stroke="#102e2d"
      strokeWidth="2.5"
      strokeLinejoin="round"
      strokeLinecap="round"
    >
      <path fill="#ffcd57" d="M0-59 39 0 0 59-39 0Z" />
      <path fill="#122f30" d="M-25 20Q-37-31 0-34Q33-31 26 20L0 32Z" />
      <path fill="currentColor" d="M-30 30Q-23 14 0 14Q23 14 30 30L0 55Z" />
      <path fill="#ffe2aa" d="M-20-22H19V0Q15 20 0 21Q-17 20-20 0Z" />
      <path fill="none" d="M-10-7v4M9-7v4M0-7l-3 7h4m-5 5q4 4 9 0" />
      {king && (
        <path fill="#173a37" d="M-21-4Q-8 8 0 2Q11 8 21-4V14L0 29-21 14Z" />
      )}
      {queen && (
        <g fill="#e95542">
          <circle cx="-22" cy="5" r="4" />
          <circle cx="22" cy="5" r="4" />
        </g>
      )}
      {rank === "J" ? (
        <>
          <path fill="#ffce58" d="M-20-24Q-33-48 4-43Q32-45 21-21L-20-13Z" />
          <path fill="currentColor" d="M5-28Q8-53 28-54Q29-35 5-28Z" />
        </>
      ) : (
        <path
          fill="#ffcd57"
          d={
            queen
              ? "M-20-19L-24-37-10-30 0-50 10-30 24-37 20-19Z"
              : "M-22-18L-25-45-11-34 0-49 11-34 25-45 22-18Z"
          }
        />
      )}
      <g stroke="none">
        <Pip suit={suit} y={-28} size={0.15} />
        <circle cy="36" r="8" fill="#fff7dc" />
        <Pip suit={suit} y={36} size={0.14} />
      </g>
    </g>
  );
}
export function Face({ code }: { code: Card | Suit }) {
  const suit = code.slice(-1) as Suit;
  const rank = code.length === 2 ? (code[0] as Rank) : null;
  const positions = rank && pips[rank];
  return (
    <svg
      className={"face " + suit}
      aria-hidden="true"
      viewBox="-60 -84 120 168"
    >
      <rect x="-59" y="-83" width="118" height="166" rx="10" fill="#fff9e9" />
      {rank &&
        [0, 180].map((angle) => (
          <g key={angle} transform={`rotate(${angle})`}>
            <text
              x="-45"
              y="-53"
              fontSize={rank === "T" ? 22 : 27}
              fontWeight="900"
              textAnchor="middle"
              fill="currentColor"
            >
              {rank === "T" ? "10" : rank}
            </text>
            <Pip suit={suit} x={-45} y={-40} size={0.22} />
          </g>
        ))}
      {positions ? (
        positions.map(([x, y]) => (
          <Pip
            key={x + "," + y}
            x={x}
            y={y}
            size={positions.length < 4 ? 0.46 : 0.3}
            suit={suit}
          />
        ))
      ) : rank && rank !== "A" ? (
        <Portrait rank={rank} suit={suit} />
      ) : (
        <>
          {Array.from({ length: 16 }, (_, i) => (
            <path
              key={i}
              d="M0-38v-7"
              transform={`rotate(${i * 22.5})`}
              stroke="#d6ac56"
              strokeWidth="2.5"
            />
          ))}
          <Pip suit={suit} size={0.84} />
        </>
      )}
    </svg>
  );
}
export function Back() {
  return (
    <svg className="back" aria-hidden="true" viewBox="0 0 120 168">
      <defs>
        <pattern
          id="lattice"
          patternUnits="userSpaceOnUse"
          width="24"
          height="32"
        >
          <path
            d="M12 0 24 16 12 32 0 16Z"
            stroke="#ff9a79"
            strokeWidth="1.4"
            fill="none"
          />
          <circle cx="12" cy="16" r="2.5" fill="#ffb186" />
        </pattern>
      </defs>
      <rect width="120" height="168" rx="10" fill="#fff8dc" />
      <rect x="6" y="6" width="108" height="156" rx="6" fill="#d84232" />
      <rect
        x="9"
        y="9"
        width="102"
        height="150"
        rx="4"
        fill="url(#lattice)"
        stroke="#ffcd93"
        strokeWidth="2"
      />
      <path
        d="M60 35 97 84 60 133 23 84Z"
        fill="#fff3cf"
        stroke="#123832"
        strokeWidth="3"
      />
      <text
        x="60"
        y="101"
        textAnchor="middle"
        fill="#123832"
        fontFamily="Caprasimo"
        fontSize="50"
      >
        8
      </text>
    </svg>
  );
}
