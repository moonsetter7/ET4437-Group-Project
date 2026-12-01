# ET4437 Group Project: Tic Tac Toe SOAP Client

A Java Swing client for the provided **TicTacToeWS** SOAP web service (GlassFish 8 + MySQL via XAMPP).
Group: Ivan, Kengo, Logan. Report (PDF, ≤20 pages) and client ZIP are due on Brightspace **4/12/2026**. Demos are in weeks 12 and 13.

> This README covers `main` as of commit `196f220`. Update the checklists as items land. Per-item owners and status are tracked in the **"To fix"** tab of the ET4437 Project spreadsheet (row letters are referenced below).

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
| Lobby window | ✅ Wired | Logan (UI), Ivan (wiring) | `WindowNavigation.openLobbyWindow(proxy, session)` implements `LobbyActions` and opens `LobbyWindow`: Create, My Scores, Leaderboard, Refresh, and a JTable that auto-refreshes every 5 s. Double-clicking a row and the Join Selected Game button both go through one `LobbyTableListener`. |
| **List of open games** (2) | ✅ Works | Logan | `fetchOpenGames()` → `proxy.showOpenGames()`, parsed by `OpenGamesTableModel` (handles `ERROR-NOGAMES` and `ERROR-DB`). |
| **Create a game** (3) | ✅ Wired, not yet tested with two clients | Kengo | Lobby → `GameCreationHandler.start()` calls `newGame(uid)` off the EDT. `openGameBoard` then builds an "X" board with one shared `GameTurnState`, starts the `GameTimeoutCleaner`, and starts a `TurnSyncWorker` on a daemon thread (`457f062`, `a7dafa0`). The creator can move before anyone joins (spec §5c), after which the status reads "Waiting for opponent to join game". |
| **Joining a game** (2) | ✅ Works| Kengo (code), Ivan (row H) | `LobbyActions.joinGame` calls `proxy.joinGame(session.getUid(), gid)` in a `SwingWorker`. On `"1"` it opens an "O" board through `WindowNavigation.openJoinedGameBoard`, which has its own `TurnSyncWorker` (`a7dafa0`).
| **Score board** (3) | ✅ Wired | Logan | `ScoreWindow` and `PlayerStats` compute W/L/D from `leagueTable()`, supplied by the lobby. Only meaningful once finished games call `setGameState`. |
| **Leader board** (4) | ✅ Wired | Logan | `LeaderboardWindow` ranks players by wins, then fewest losses, and has a sortable table. Same supplier. |
| **Delete unstarted games** (2) | ✅ Wired | Logan (cleaner), Kengo (wiring) | `GameTimeoutCleaner` starts when the creator's board opens. After 15 min it calls `deleteGame(gid, uid)`, tells the creator and closes the board. `TurnSyncWorker` cancels it once the game state reaches 0 (`457f062`). |
| Game board UI | ✅ Built | Kengo | `GameBoardWindow` is a 3×3 grid of JButtons, indexed `[x][y]` to match spec Appendix A, with a status label (`setStatus`) that `TurnSyncWorker` keeps up to date: "Your turn", "Opponent's turn", "Waiting for opponent to join game" (`df2d0f5`). |
| Making a move | ✅ Works | Kengo | `MoveActionListener` checks the shared `GameTurnState` (`tryBeginMove` / `moveSucceeded` / `moveFailed`), calls `checkSquare` then `takeSquare`, handles `ERROR-TAKEN`, treats any other `checkSquare` reply as an error, places the marker and calls `GameOverHandler.checkGameOver` (`fa88e47`). |
| Opponent sync thread | ✅ Running | Kengo, Ivan (turn rule) | `TurnSyncWorker` runs for both players. It polls `getGameState` and `getBoard` every 1 s, redraws the board, updates the status label and `GameTurnState`, cancels the timeout cleaner when someone joins, and closes the board on `ERROR-NOGAME`. Turn rule (`ed7abed`): on an empty board the creator moves; otherwise it's whoever didn't make the last move. |
| **Play a game** (12) | 🟡 Playable in code, not yet tested with two clients | Kengo (lead), with Ivan | The only open gameplay item in §4.2 is the low-priority handling of other `checkWin` errors; the known limitations are listed in §4.4. Still needs the two-client test (§5). |

The shared UI helpers are `BaseWindow` (sizes and colours) and `WindowNavigation`. `WindowNavigation` opens the start, login, register and lobby windows and the joining player's board; the score and leaderboard windows are opened from the `LobbyActions` methods. Its old commented-out placeholders for the game, score and leaderboard windows can be deleted.

**Close handling (creator's board):** `GameCreationHandler.openGameBoard` adds a `windowClosed` listener (from Logan's `loganbranch` change, applied to `main` by hand, not by merging the branch). Closing the creator's board stops its `TurnSyncWorker` and calls `deleteGame(gid, uid)` on a background thread. That is safe whenever the board closes: the server only deletes a game when `p1 = uid AND p2 IS NULL`, and answers `ERROR-GAMESTARTED` otherwise. The `GameTimeoutCleaner` is not cancelled on close, but it does nothing harmful afterwards: at 15 min its `deleteGame` gets `ERROR-GAMESTARTED`, so it shows no dialog.

---

## 4. What must be implemented

Owners follow the "To fix" sheet where a row exists, otherwise whoever wrote the file involved. Change them as you agree.

### 4.1 Wiring (small, unblocks everything else)

- [x] **`WindowNavigation.openLobbyWindow(proxy, session)`**: builds a `LobbyWindow` with a `LobbyActions` implementation (row H): **Owner: Ivan.**
  - [x] `fetchOpenGames()` → `proxy.showOpenGames()`
  - [x] `createGame()` → `new GameCreationHandler(proxy, uid, null, null).start()`. `start()` is a no-event entry point, and the create button is null-guarded.
  - [x] `joinGame(gid)` → `proxy.joinGame(session.getUid(), gid)` in a `SwingWorker`, then `openJoinedGameBoard` on `"1"` (Kengo, `a7dafa0`). See §4.2 for what's left.
  - [x] `showScores()` → `new ScoreWindow(session.getUsername(), <Supplier calling proxy.leagueTable()>)`
  - [x] `showLeaderboard()` → `new LeaderboardWindow(<same Supplier>)`
- [x] **`LoginWindow.onLoginSuccess`** calls `openLobbyWindow`, then disposes the login and start windows (spec §5). The stale TODO comment above the method can be removed. **Owner: Ivan.**
- [x] **`LobbyWindow` now uses `LobbyTableListener`** (To fix row N, commit `196f220`). One listener, built with `actions::joinGame`, handles both the double-click and the Join Selected Game button. The anonymous double-click listener and `LobbyWindow`'s private `joinSelected()` were removed. A double-click now only joins with the left button, and joins the row under the cursor. **Owner: Logan (file), done by Ivan.**

### 4.2 Gameplay (worth 12 marks, the biggest gap)

The server **does not enforce turns**: `takeSquare` only checks that the square is free. All turn control has to happen on the client.

- [x] **Board for the joining player (row I).** Done in `a7dafa0` as `WindowNavigation.openJoinedGameBoard`: marker "O", `createdGame = false`, a shared `GameTurnState` and its own `TurnSyncWorker`. It is a near-copy of `GameCreationHandler.openGameBoard` rather than one shared method, so any fix to one board (callbacks, close handling) has to be made in both. Merging them is optional cleanup. **Owner: Kengo.**
- [x] **Join flow, remaining checks (row H).** The call itself works (§4.1). Still missing: **Owner: Ivan.**
  - [x] Refuse a game whose creator is `session.getUsername()`. The server doesn't check, and joining your own game leaves both boards with the same uid, so it is never "your turn" on either.
  - [ ] Refresh the open games list after a failed join.
- [x] **One shared turn state per board.** Done with `GameTurnState`, one instance per board shared by all 9 `MoveActionListener`s (row B). The unused `myTurn` field and `setMyTurn()` were removed in `fa88e47`. **Owner: Kengo.**
- [x] **Work out whose turn it is from `getBoard()`.** Done in `TurnSyncWorker` (`ed7abed`): on an empty board the creator moves (even before anyone joins, spec §5c); otherwise it's whoever didn't make the last move. **Owner: Kengo, fixed by Ivan.**
- [x] **Start a `TurnSyncWorker` thread for every open board.** Both boards start one on a daemon thread (`a7dafa0`). Callbacks: **Owner: Kengo.**
  - `boardUpdater` clears the board and redraws every move (X for the creator, O for the joiner). Empty squares stay enabled while it's the opponent's turn; clicking one shows "Not your turn!". Enabling empty squares only on your turn would be tidier.
  - `statusUpdater` writes to the board's status label.
  - `gameOverHandler` calls `GameOverHandler.checkGameOver` again. See the game-over item below.
- [x] **Stop the worker when the board window closes** (row Q). Both boards add a `windowClosed` listener that calls `syncWorker.stop()`: the creator's in `GameCreationHandler` (which also calls `deleteGame`, see §3) and the joiner's in `WindowNavigation.openJoinedGameBoard` (`8e9f790`). Optionally also call `timeoutCleaner.cancel()` in the creator's listener to end the idle cleaner thread. **Owner: Kengo, done by Ivan.**
- [x] **`TurnSyncWorker` error parsing.** It checks for `ERROR` before `parseInt`, stops and closes the board on `ERROR-NOGAME`, and reports `ERROR-DB` (row C). **Owner: Kengo.**
- [x] ~~**Final move on the loser's screen (row L).**~~ Not fixing; kept as a known limitation (see §4.4). `TurnSyncWorker` only calls `getBoard` while the state is -1 or 0, so the other player usually never sees the final move drawn. **Owner: Unassigned (in Kengo's file).**
- [x] **Game-over ownership (row O).** The duplicate dialog is fixed: `GameOverHandler.endGame` returns early if a `gameEnded` flag is already set, so the mover's second call (from their own `TurnSyncWorker`) shows no second dialog and makes no second `setGameState`. Remaining, kept as a limitation (see §4.4): the opponent's client still calls `checkWin` and `setGameState` once, and the mover's sync thread still makes one extra `checkWin` call. **Owner: Kengo, done by Ivan.**
- [x] ~~`GameOverHandler.endGame` makes the `setGameState` SOAP call **on the EDT**.~~ Not fixing; kept as a known limitation (see §4.4). **Owner: Kengo.**
- [x] **Show the result clearly to both players (row P).** Not in the spec. `GameOverHandler.checkGameOver` now names each player's marker: "Player 1 (X) wins" / "Player 2 (O) wins" / "Draw". Player 1 is always the creator (X) and player 2 the joiner (O), so each player can read the result from their own marker without the board needing to know whose it is. **Owner: Kengo, done by Ivan.**
- [ ] Handle the other `checkWin` responses (`ERROR-NOMOVES`, `ERROR-RETRIEVE`, `ERROR-NOGAME`). They currently fall through to a generic "Cant check game outcome" dialog. Low priority. **Owner: Kengo.**

### 4.3 Create game and 15-minute deletion

- [x] Start the `GameTimeoutCleaner` once `newGame` succeeds. Done in `GameCreationHandler.openGameBoard` (`457f062`): on expiry it calls `deleteGame(gid, uid)`, shows "Game has expired…" and closes the board. **Owner: Logan, done by Kengo.**
- [x] Cancel the cleaner once someone joins. `TurnSyncWorker` calls `cancel()` when it sees state 0 (`457f062`). **Owner: Logan, done by Kengo.**
- [x] The creator makes the first move straight away (spec §5c), after which the board shows "Waiting for opponent to join game" (`ed7abed`). **Owner: Kengo.**
- [x] Optional: if the creator closes the board before anyone joins, call `deleteGame` right away. Done in `GameCreationHandler.openGameBoard` (Logan's change from `loganbranch`, applied by hand). **Owner: Logan.**

### 4.4 Correctness and polish

- [ ] The leaderboard only lists players who have finished a game, because `leagueTable` only covers games with two players. Spec §5b says "each registered user". The service has no "list users" operation, so state this limitation in the report. **Owner: Logan (report note).**
- [ ] If either player closes their board mid-game, the other player is never told and waits forever. The spec doesn't appear to require handling this; state it as a limitation in the report. **Owner: All (report note).**
- [ ] Row L: when a game ends, the player who didn't make the last move usually doesn't see that move drawn. `TurnSyncWorker` stops fetching the board once `getGameState` returns 1–3, so the result dialog shows on a board that is one move short. State it as a limitation in the report. **Owner: All (report note).**
- [ ] Row O: both clients write the game result. The mover saves it after their move, and the opponent's sync thread checks and saves it again when it sees the game end. Both write the same outcome (`checkWin` works it out from the moves stored on the server), so the stored result and scores are unaffected. State it as a limitation in the report. **Owner: All (report note).**
- [ ] `GameOverHandler.endGame` calls `setGameState` on the Swing thread (EDT), from `checkGameOver`'s `done()`. The window can freeze briefly while that one SOAP call runs, longer if the server is slow. State it as a limitation in the report. **Owner: All (report note).**
- [ ] Remove unused code: `cellX` and `cellY` and the `main` method in `GameBoardWindow`, and the duplicate `JFrame` import in `LoginWindow`. **Owner: Kengo (`GameBoardWindow`), Ivan (`LoginWindow`).**
- [ ] Add a logout button, or at least make sure closing the lobby exits cleanly. It currently uses `EXIT_ON_CLOSE`. **Owner: Ivan.**
- [x] Apply one consistent look across the windows. Every window now calls `BaseWindow.configureFrame` and colours its panels (and content pane) with `BaseWindow.configurePanel`. The game board (500×500, square grid) and score window (340×280) override the standard 600×400 size, and the lobby overrides the close operation to `EXIT_ON_CLOSE`. **Owner: All, done by Ivan.**
- [ ] Stop tracking build output: `target/` is committed for both projects (`ed7abed` changed a tracked `createdFiles.lst`). Add `target/` to `.gitignore`, then run `git rm -r --cached TicTacToeClient/target TicTacToeWS/target`. **Owner: Ivan.**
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
| Lobby wiring and login → lobby (done), join checks (self-join, refresh) | Ivan |
| Shared turn state and `TurnSyncWorker` integration (done), game-over rules, stopping the worker on close | Kengo |
| Timeout cleaner integration (done by Kengo), delete-on-close (done) | Logan |
| Report sections and screenshots | All |

---

