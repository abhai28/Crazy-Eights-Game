# Crazy Eights

A four-player card game built with Java 17, Spring Boot 4.2.1 and browser WebSockets.

## Run locally

Install a JDK 17 and use the included Maven wrapper. In PowerShell run

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS or Linux use `./mvnw spring-boot:run`. Open [localhost:8080](http://localhost:8080) in four independent tabs. Enter the same room code in each and select Register. Player 1 starts the game. Use another code for a separate table.

## Play

Match the top rank or suit, or play an eight to choose a suit. Aces reverse direction and queens skip a player. After a two, play a legal pair if possible. Otherwise draw the penalty and take your turn. Consecutive twos increase the penalty by two cards each.

You can draw up to three times. A playable draw must be played immediately. Emptying a hand or exhausting the draw pile ends the round. Remaining cards add points to their owners. Eights score 50, tens and face cards 10, aces 1 and other cards their face value. Once anyone reaches 100, the lowest total wins.

## Sessions and privacy

The server sends a private snapshot to each player over `/game`. Each snapshot includes only that player's hand, their seat token and public table information. A room code identifies a table. Anyone with the code can join an open seat.

The browser keeps the seat token in session storage. Refresh the same tab to resume. If someone disconnects, the table pauses until they return. If a token is lost, start a new room in fresh tabs. Empty rooms expire after ten minutes. State is held in a single server process and is lost on restart. Use HTTPS when hosting remotely.

## Tests

Run `./mvnw clean verify` for unit and live WebSocket tests. To include the 24 headless Chrome scenarios, install Chrome and run

```powershell
.\mvnw.cmd "-DbrowserTests=true" clean verify
```

Selenium Manager locates a compatible driver. To use a local driver, add `"-Dwebdriver.chrome.driver=C:\path\to\chromedriver.exe"`. The first build downloads dependencies.

[GitHub Actions](.github/workflows/tests.yml) checks the JavaScript syntax and runs Maven verification with browser tests on pushes and pull requests. A manual run is available once the workflow is on the default branch. Failed runs upload Surefire reports.
