# ET4437 Group Project: Tic Tac Toe SOAP Client

A Java Swing client for the provided **TicTacToeWS** SOAP web service (GlassFish 8 + MySQL via XAMPP).
Group: Ivan, Kengo, Logan. Report (PDF, ≤20 pages) and client ZIP are due on Brightspace **4/12/2026**. Demos are in weeks 12 and 13.

> This README covers `ivanbranch` as of commit `93e2b65`. Update the checklists as items land. Per-item owners and status are tracked in the **"To fix"** tab of the ET4437 Project spreadsheet (row letters are referenced below).

---

## 1. Repository layout

| Path | What it is |
|---|---|
| `TicTacToeClient/` | **Our deliverable.** A Maven Swing client, package `et4437.tictactoe`. |
| `TicTacToeWS/` | The provided web service. **Do not modify it** (spec §9). Only deploy or undeploy it. **Never put client code in here**: everything under its `src/main/java` is compiled into the server WAR, so stray client classes break the server build (this happened on `kengobranch` with a `Kengocode/` package; don't merge that branch as-is). |
| `tictactoe.sql` | The database dump. Import it with phpMyAdmin. |
| `ET4437 - Project Specification.pdf`, `ET4437 - Project Grading.pdf` | The brief and the marking scheme. |
| `TicTacToe Kengo file/`, `tictactoeclientfolder_logan/` | Raw source drops from teammates. Their contents are already copied into `TicTacToeClient`. Now git-ignored (see `.gitignore`). |

## 2. Running it

1. Start **MySQL** in XAMPP and import `tictactoe.sql`.
2. In NetBeans (JDK 25, GlassFish 8.0.0), **Run** `TicTacToeWS`.
3. Run `TicTacToeClient` (main class `et4437.tictactoe.TicTacToeClient`).

The endpoint defaults to `http://localhost:8080/TicTacToeWS/TicTacToeWebService`. For the demo, the service runs on a remote machine, so you can override the address without recompiling:

```
-Dttt.endpoint=http://<IP>:8080/TicTacToeWS/TicTacToeWebService
-Dttt.wsdl=http://<IP>:8080/TicTacToeWS/TicTacToeWebService?wsdl   (optional; defaults to endpoint + ?wsdl)
```

(See `WSDLEndpointConfig.java`.)

---

## 3. What currently works

| Feature (grading marks) | Status | Owner | Notes |
|---|---|---|---|
| Start window | ✅ Works | Ivan | `StartWindow` offers Login or Create account. Closing it exits the app. |
| **Registration** (2) | ✅ Works end-to-end | Ivan | `RegisterWindow` calls `proxy.register` on a background thread. It handles `ERROR-REPEAT` and other errors, blocks `'` characters, then opens Login with the username pre-filled. |
| **Login** (2) | ✅ Works | Ivan | `LoginWindow` calls `proxy.login` off the EDT, builds a `UserSession`, shows a confirmation, then opens the lobby via `WindowNavigation.openLobbyWindow` and closes the start and login windows. |
| Lobby window | ✅ Wired | Logan (UI), Ivan (wiring) | `WindowNavigation.openLobbyWindow(proxy, session)` implements `LobbyActions` and opens `LobbyWindow`: Create, My Scores, Leaderboard, Refresh, and a JTable that auto-refreshes every 5 s. Join is still a placeholder dialog. |
| **List of open games** (2) | ✅ Works | Logan | `fetchOpenGames()` → `proxy.showOpenGames()`, parsed by `OpenGamesTableModel` (handles `ERROR-NOGAMES` and `ERROR-DB`). |
| **Create a game** (3) | 🟡 Partially works | Kengo | Lobby → `new GameCreationHandler(proxy, uid, null, null).start()` calls `newGame(uid)` off the EDT and opens a board with "X" listeners and a shared `GameTurnState`. It never starts the sync thread or the timeout cleaner (To fix row J). |
| **Score board** (3) | ✅ Wired | Logan | `ScoreWindow` and `PlayerStats` compute W/L/D from `leagueTable()`, supplied by the lobby. Only meaningful once finished games call `setGameState`. |
| **Leader board** (4) | ✅ Wired | Logan | `LeaderboardWindow` ranks players by wins, then fewest losses, and has a sortable table. Same supplier. |
| **Delete unstarted games** (2) | 🟡 Logic ready | Logan | `GameTimeoutCleaner` (a Runnable) waits 15 min, then calls `deleteGame(gid, uid)` and can be cancelled. It is never started (row J). |
| Game board UI | 🟡 Built | Kengo | `GameBoardWindow` is a 3×3 grid of JButtons, indexed `[x][y]` to match spec Appendix A. It has no turn or status label yet; the bottom label is hardcoded to "Select your square". |
| Making a move | 🟡 Partially works | Kengo | `MoveActionListener` checks the shared `GameTurnState` (`tryBeginMove` / `moveSucceeded` / `moveFailed`), calls `checkSquare` then `takeSquare`, places the marker and calls `GameOverHandler.checkGameOver`. |
| Opponent sync thread | 🟡 Written, unused | Kengo | `TurnSyncWorker` polls `getGameState` and `getBoard` every 1 s, handles `ERROR-NOGAME` (closes the board) and `ERROR-DB`, works out whose turn it is from the last move's pid, and updates `GameTurnState`. Nothing constructs it yet (row J). |
| **Joining a game** (2) | ❌ Missing | Ivan | `LobbyActions.joinGame` shows a placeholder. Nothing calls `proxy.joinGame` yet (rows H and I). |
| **Play a game** (12) | ❌ Not playable between two clients | Kengo (lead), with Ivan | See §4.2. |

The shared UI helpers are `BaseWindow` (sizes and colours) and `WindowNavigation`. `WindowNavigation` opens the start, login, register and lobby windows; the score and leaderboard windows are opened from the `LobbyActions` methods. Its old commented-out placeholders for the game, score and leaderboard windows can be deleted.

---

## 4. What must be implemented

Owners follow the "To fix" sheet where a row exists, otherwise whoever wrote the file involved. Change them as you agree.

### 4.1 Wiring (small, unblocks everything else)

- [x] **`WindowNavigation.openLobbyWindow(proxy, session)`**: builds a `LobbyWindow` with a `LobbyActions` implementation (row H): **Owner: Ivan.**
  - [x] `fetchOpenGames()` → `proxy.showOpenGames()`
  - [x] `createGame()` → `new GameCreationHandler(proxy, uid, null, null).start()`. `start()` is a no-event entry point, and the create button is null-guarded.
  - [ ] `joinGame(gid)` → the join flow (§4.2). Currently a placeholder dialog.
  - [x] `showScores()` → `new ScoreWindow(session.getUsername(), <Supplier calling proxy.leagueTable()>)`
  - [x] `showLeaderboard()` → `new LeaderboardWindow(<same Supplier>)`
- [x] **`LoginWindow.onLoginSuccess`** calls `openLobbyWindow`, then disposes the login and start windows (spec §5). The stale TODO comment above the method can be removed. **Owner: Ivan.**
- [ ] Delete either `LobbyTableListener` or the anonymous double-click listener inside `LobbyWindow`. Right now they duplicate each other, and `LobbyTableListener` is unused. **Owner: Logan.**

### 4.2 Gameplay (worth 12 marks, the biggest gap)

The server **does not enforce turns**: `takeSquare` only checks that the square is free. All turn control has to happen on the client.

- [ ] **Shared open-board method (row I).** Move `GameCreationHandler.openGameBoard` out into a shared method, e.g. `openGameBoard(proxy, gid, uid, marker, createdGame)`, used by both create and join. It builds the board, creates one `GameTurnState(createdGame)`, attaches the 9 listeners with the right marker, and starts the `TurnSyncWorker` (row J). Agree between Ivan and Kengo who writes it. **Owner: Kengo / Ivan (agree who).**
- [ ] **Join flow (row H)**: call `proxy.joinGame(session.getUid(), gid)` (uid first; both are `int`, so a swap compiles silently) in a `SwingWorker`. If it returns `"1"`, call the shared open-board method with `"O"` and `createdGame = false`. Otherwise show an error and refresh the list. Stop players from joining their own game; compare the creator with `session.getUsername()`, since the server doesn't check. **Owner: Ivan.**
- [x] **One shared turn state per board.** Done with `GameTurnState`, one instance per board shared by all 9 `MoveActionListener`s (row B). `MoveActionListener` still has an unused `myTurn` field and `setMyTurn()` that can be deleted. **Owner: Kengo.**
- [x] **Work out whose turn it is from `getBoard()`.** Done in `TurnSyncWorker`: your turn if the board is empty and you created the game, or if the last move's pid isn't yours. Takes effect once the worker is started. **Owner: Kengo.**
- [ ] **Start a `TurnSyncWorker` thread for every open board**, using `new Thread(worker).start()`. Spec §6 makes threading essential. Its callbacks should: **Owner: Kengo.**
  - `boardUpdater`: draw the opponent's moves (X for player 1, O for player 2), then enable empty squares only when it's your turn
  - `statusUpdater`: show the text in a status label on the board, which needs to be added (e.g. "Your turn" or "Waiting for opponent…")
  - `gameOverHandler`: disable the board and show win, loss or draw **from this player's point of view**
  - Stop the worker when the board window closes (`windowClosed` → `worker.stop()`).
- [x] **`TurnSyncWorker` error parsing.** It now checks for `ERROR` before `parseInt`, stops and closes the board on `ERROR-NOGAME`, and reports `ERROR-DB` (row C). **Owner: Kengo.**
- [ ] **Final move on the loser's screen.** `TurnSyncWorker` only calls `getBoard` while the state is -1 or 0, so the winning move is never drawn for the other player. Fetch the board once more before handing off to game over. **Owner: Unassigned (in Kengo's file).**
- [ ] **Game-over ownership**. Only **one** client should call `setGameState`. The simplest rule is that the player who made the last move calls `checkWin`, then `setGameState`. The other client only learns the result through `getGameState` in the sync thread. Also, `GameOverHandler.endGame` currently makes the `setGameState` SOAP call **on the EDT**; move that into the worker. **Owner: Kengo.**
- [ ] Handle the other `checkWin` responses: `ERROR-NOMOVES`, `ERROR-RETRIEVE` and `ERROR-NOGAME`. **Owner: Kengo.**
- [ ] Map the outcome to the viewer: player 1 is the creator. A result of "1" means "You win" for the creator and "You lose" for the joiner. **Owner: Kengo.**

### 4.3 Create game and 15-minute deletion

- [ ] After `newGame` succeeds, start `new GameTimeoutCleaner(gid, g -> proxy.deleteGame(g, uid), () -> { close board; tell user }).start()`. **Owner: Logan.**
- [ ] Cancel the cleaner when the sync thread sees the state change from `-1` to `0` (someone joined). **Owner: Logan.**
- [ ] The creator should make the first move straight away (spec §5c), and the board should then show "Waiting for opponent". **Owner: Kengo.**
- [ ] Optional: if the creator closes the board before anyone joins, call `deleteGame` right away. **Owner: Logan.**

### 4.4 Correctness and polish

- [ ] The leaderboard only lists players who have finished a game, because `leagueTable` only covers games with two players. Spec §5b says "each registered user". The service has no "list users" operation, so state this limitation in the report. **Owner: Logan (report note).**
- [ ] Remove unused code: `cellX` and `cellY` in `GameBoardWindow`, the duplicate imports in `StartWindow`/`LoginWindow`, and the `main` in `GameBoardWindow`. **Owner: Kengo (`GameBoardWindow`), Ivan (`StartWindow`/`LoginWindow`).**
- [ ] Add a logout button, or at least make sure closing the lobby exits cleanly. It currently uses `EXIT_ON_CLOSE`. **Owner: Ivan.**
- [ ] Apply one consistent look across the windows: `BaseWindow` colours on the lobby, score, leaderboard and board windows (Design/Appearance is worth 4 marks). **Owner: All.**
- [ ] Stop tracking build output: `target/` is committed for both projects. Add `target/` to `.gitignore`, then run `git rm -r --cached TicTacToeClient/target TicTacToeWS/target`. **Owner: Ivan.**
- [ ] Add a comment header and `@author` to every Java file (spec §13). Several files still carry the NetBeans licence-template boilerplate. **Owner: All (each their own files).**

---

## 5. What's needed to finish the project

### Code and testing
- [ ] Finish everything in §4.
- [ ] Test end to end with **two clients at once**, as two different users on two machines or two NetBeans runs: register, log in, create a game, see it in the other client's list, join, play to a win, a loss and a draw, then check that the scores and leaderboard update.
- [ ] Test the 15-minute deletion with a short timeout, using the `GameTimeoutCleaner(gid, timeoutMs, …)` constructor.
- [ ] Test against a **remote** WSDL using `-Dttt.endpoint` before the demo (spec §10).

### Submission (due 4/12/2026)
- [ ] **Report PDF (≤20 pages, 14 marks)**: project specification, application structure (a class or window-flow diagram), a list of every Java file and what it does, the workload split, the deliverables achieved, **screenshots of every window**, and conclusions.
- [ ] **Client ZIP**: export the `TicTacToeClient` Maven project from NetBeans (File → Export Project → To ZIP).

### Demonstration (weeks 12–13, 10 marks)
Every member must take part. Show: register a new user → log in → score board and leader board → create a game → partner joins → play a full game together.

### Suggested ownership (adjust as agreed; per-item owners are in §3 and §4)

Kengo's files are the board, the moves, game over and the sync thread. Logan's are the lobby, scores, leaderboard and timeout. Ivan's are start, login, register and the session.

| Item | Owner |
|---|---|
| Lobby wiring, login → lobby (done), join flow | Ivan |
| Shared open-board method (row I) | Kengo / Ivan |
| Shared turn state, `TurnSyncWorker` integration, game-over rules | Kengo |
| Timeout cleaner integration | Logan |
| Report sections and screenshots | All |

---

