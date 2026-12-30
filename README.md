# Crazy Eights

A card game for 2–6 players built with Java 17, Spring Boot 4.2.1, React 19, TypeScript and browser WebSockets.

## Run locally

Install JDK 17 and Node.js 22.16+ with npm. Maven installs the locked frontend dependencies and packages the React application into the Spring Boot JAR. Use the included Maven wrapper. In PowerShell run

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS or Linux use `./mvnw spring-boot:run`. Open [localhost:8080](http://localhost:8080) and select **Create game**. Pick 2–6 total players, including yourself, and choose how many seats to fill with AI opponents. Select **Create room** and then **Start round** once all human players have joined.

- **Solo play** uses one human seat. For a duel, choose 2 players and 1 bot.
- **Mixed tables** reserve the remaining seats for friends. For example, 5 players with 3 bots needs two people. Each friend selects **Join room** and enters the room code.
- **Human-only tables** use zero bots. Joining an unused code directly still creates the original four-human room.

One difficulty applies to all bots for the match. Easy picks a random legal move. Medium sheds high-point cards first. Hard favors follow-up plays, skips and draw penalties while holding eights in reserve. Bots use only their hand and legal moves. They draw, choose suits and play pairs under the same rules as humans.

The starting seat rotates between rounds. If a bot leads, Player 1 starts the round after everyone has seen the scores. Bots pause whenever a human disconnects.

## Frontend development

Run the server as above. In another terminal, open the `frontend` directory and run `npm run dev`. Vite proxies the game WebSocket to port 8080. Use the URL printed by Vite for live updates. If you have already run `npm ci` in `frontend`, pass `-DskipNpmCi=true` to Maven to reuse those dependencies.

The client renders the deck as SVGs in `src/Cards.tsx`. The browser stores only the seat token and room code between reloads. Turn validation and scoring remain on the server.

## Play

Match the top rank or suit, or play an eight to choose a suit. Aces reverse direction and queens skip a player. After a two, play a legal pair if possible. Otherwise draw the penalty and take your turn. Consecutive twos increase the penalty by two cards each.

You can draw up to three times. A playable draw must be played immediately. Emptying a hand or exhausting the draw pile ends the round. Remaining cards add points to their owners. Eights score 50, tens and face cards 10, aces 1 and other cards their face value. Once anyone reaches 100, the lowest total wins.

## Sessions and privacy

The server sends a private snapshot to each player over `/game`. Each snapshot includes only that player's hand, their seat token and public table information. A room code identifies a table. Anyone with the code can join an open seat.

The browser keeps the seat token in session storage. Refresh the same tab to resume. If someone disconnects, the table pauses until they return. If a token is lost, start a new room in fresh tabs. Empty rooms expire after ten minutes. State is held in a single server process and is lost on restart. Use HTTPS when hosting remotely.

## Tests

In `frontend`, run `npm run lint`, `npm test` and `npm run build` to check React code, run Vitest and build the type-checked bundle. From the repository root, run `./mvnw clean verify` for unit and live WebSocket tests. To include the 26 headless Chrome scenarios, install Chrome and run

```powershell
.\mvnw.cmd "-DbrowserTests=true" clean verify
```

Selenium Manager locates a compatible driver. To use a local driver, add `"-Dwebdriver.chrome.driver=C:\path\to\chromedriver.exe"`. The first build downloads dependencies.

[GitHub Actions](.github/workflows/tests.yml) lints, tests and builds the React client and runs Maven verification with browser tests on pushes and pull requests. A manual run is available once the workflow is on the default branch. Failed runs upload Surefire reports.
