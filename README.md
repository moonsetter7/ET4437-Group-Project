# ET4437 Group Project: Tic Tac Toe SOAP Client

A Java Swing client for the provided **TicTacToeWS** SOAP web service (GlassFish 8 + MySQL via XAMPP).
Group: Ivan, Kengo, Logan. Report (PDF, ≤20 pages) and client ZIP are due on Brightspace **4/12/2026**. Demos are in weeks 12 and 13.

> This README covers the code as of commit `417bd2f` (plus uncommitted local changes). Update the checklists as items land.

---

## 1. Repository layout

| Path | What it is |
|---|---|
| `TicTacToeClient/` | **Our deliverable.** A Maven Swing client, package `et4437.tictactoe`. |
| `TicTacToeWS/` | The provided web service. **Do not modify it** (spec §9). Only deploy or undeploy it. |
| `tictactoe.sql` | The database dump. Import it with phpMyAdmin. |
| `ET4437 - Project Specification.pdf`, `ET4437 - Project Grading.pdf` | The brief and the marking scheme. |
| `TicTacToe Kengo file/`, `tictactoeclientfolder_logan/` | Raw source drops from teammates. Their contents are already copied into `TicTacToeClient`. Now git-ignored (see §6). |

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

| Feature (grading marks) | Status | Notes |
|---|---|---|
| Start window | ✅ Works | `StartWindow` offers Login or Create account. Closing it exits the app. |
| **Registration** (2) | ✅ Works end-to-end | `RegisterWindow` calls `proxy.register` on a background thread. It handles `ERROR-REPEAT` and other errors, blocks `'` characters, then opens Login with the username pre-filled. |
| **Login** (2) | ⚠️ Works, but it is a dead end | `LoginWindow` calls `proxy.login` off the EDT and builds a `UserSession`. On success it shows a dialog and closes the windows. **It does not open the lobby yet.** |
| Lobby window UI | 🟡 Built, not wired | `LobbyWindow` has Create, My Scores, Leaderboard, Refresh and Join buttons, plus a JTable that auto-refreshes every 5 s. It depends on a `LobbyActions` interface that nothing implements yet. |
| **List of open games** (2) | 🟡 Logic ready | `OpenGamesTableModel` parses `showOpenGames()` and handles `ERROR-NOGAMES` and `ERROR-DB`. It just needs to be fed by `LobbyActions.fetchOpenGames`. |
| **Create a game** (3) | 🟡 Partially works | `GameCreationHandler` calls `newGame(uid)` and opens a board with "X" listeners. It is not attached to the lobby button, and it never starts the sync thread or the timeout cleaner. |
| **Score board** (3) | 🟡 Logic ready | `ScoreWindow` and `PlayerStats` compute W/L/D from `leagueTable()`. They need `() -> proxy.leagueTable()` passed in from the lobby. |
| **Leader board** (4) | 🟡 Logic ready | `LeaderboardWindow` ranks players by wins, then fewest losses, and has a sortable table. It needs the same supplier. |
| **Delete unstarted games** (2) | 🟡 Logic ready | `GameTimeoutCleaner` (a Runnable) waits 15 min, then calls `deleteGame(gid, uid)` and can be cancelled. It is never started. |
| Game board UI | 🟡 Built | `GameBoardWindow` is a 3×3 grid of JButtons, indexed `[x][y]` to match spec Appendix A. It has no turn or status label yet. |
| Making a move | 🟡 Partially works | `MoveActionListener` calls `checkSquare` and then `takeSquare`, places the marker and calls `GameOverHandler.checkGameOver`. |
| Opponent sync thread | 🟡 Written, unused | `TurnSyncWorker` (a Runnable) polls `getGameState` and `getBoard` every 1 s and parses the moves. Nothing constructs it. |
| **Joining a game** (2) | ❌ Missing | Nothing calls `proxy.joinGame` anywhere. |
| **Play a game** (12) | ❌ Not playable between two clients | See §4.2. |

The shared UI helpers are `BaseWindow` (sizes and colours) and `WindowNavigation`. In `WindowNavigation`, only start, login and register are live. The lobby, game, score and leaderboard openers are commented out.

---

## 4. What must be implemented

### 4.1 Wiring (small, unblocks everything else)

- [ ] **`WindowNavigation.openLobby(proxy, session)`**. Build a `LobbyWindow` with a `LobbyActions` implementation:
  - `fetchOpenGames()` → `proxy.showOpenGames()`
  - `createGame()` → the `GameCreationHandler` logic (refactor it so it doesn't need a `JButton`, or pass the lobby's button in)
  - `joinGame(gid)` → the new join flow (§4.2)
  - `showScores()` → `new ScoreWindow(session.getUsername(), proxy::leagueTable).setVisible(true)`
  - `showLeaderboard()` → `new LeaderboardWindow(proxy::leagueTable).setVisible(true)`
- [ ] **`LoginWindow.onLoginSuccess`** must call `openLobby` (this resolves the TODO in that method). Spec §5 says the original window must disappear and the main game window must appear.
- [ ] Delete either `LobbyTableListener` or the anonymous double-click listener inside `LobbyWindow`. Right now they duplicate each other, and `LobbyTableListener` is unused.

### 4.2 Gameplay (worth 12 marks, the biggest gap)

The server **does not enforce turns**: `takeSquare` only checks that the square is free. All turn control has to happen on the client.

- [ ] **Join flow**: call `proxy.joinGame(uid, gid)`. If it returns `"1"`, open a `GameBoardWindow` with "O" listeners. Otherwise show an error and refresh the list. Stop players from joining their own game; compare the creator with `session.getUsername()`.
- [ ] **One shared turn state per board.** Each of the 9 `MoveActionListener`s currently has its **own** `myTurn` flag. After one click, the other 8 squares still accept moves, so one player can fill the board. Replace these with a single object per game, such as a `GameController` or an `AtomicBoolean`, that every listener reads.
- [ ] **Work out whose turn it is from `getBoard()`**. Its last row is `pId,x,y` for the player who moved last. It is your turn if `getBoard` returns `ERROR-NOMOVES` and you are the creator, or if the last `pId` is not yours. (Spec: the creator moves first, and the joiner makes the next move.)
- [ ] **Start a `TurnSyncWorker` thread for every open board**, using `new Thread(worker).start()`. Spec §6 makes threading essential. Its callbacks should:
  - `boardUpdater`: draw the opponent's moves (X for player 1, O for player 2), then enable empty squares only when it's your turn
  - `statusUpdater`: show the text in a status label on the board, which needs to be added (e.g. "Your turn" or "Waiting for opponent…")
  - `gameOverHandler`: disable the board and show win, loss or draw **from this player's point of view**
  - Stop the worker when the board window closes (`windowClosed` → `worker.stop()`).
- [ ] **Fix `TurnSyncWorker` parsing**. `Integer.parseInt(getGameState(...))` throws on `ERROR-NOGAME`, `ERROR-DB` and similar responses. It also only calls `getBoard` while the state is -1 or 0, so the final winning move is never drawn on the loser's screen. Fetch the board once more before handing off to game over.
- [ ] **Game-over ownership**. Only **one** client should call `setGameState`. The simplest rule is that the player who made the last move calls `checkWin`, then `setGameState`. The other client only learns the result through `getGameState` in the sync thread. Also, `GameOverHandler.endGame` currently makes the `setGameState` SOAP call **on the EDT**; move that into the worker.
- [ ] Handle the other `checkWin` responses: `ERROR-NOMOVES`, `ERROR-RETRIEVE` and `ERROR-NOGAME`.
- [ ] Map the outcome to the viewer: player 1 is the creator. A result of "1" means "You win" for the creator and "You lose" for the joiner.

### 4.3 Create game and 15-minute deletion

- [ ] After `newGame` succeeds, start `new GameTimeoutCleaner(gid, g -> proxy.deleteGame(g, uid), () -> { close board; tell user }).start()`.
- [ ] Cancel the cleaner when the sync thread sees the state change from `-1` to `0` (someone joined).
- [ ] The creator should make the first move straight away (spec §5c), and the board should then show "Waiting for opponent".
- [ ] Optional: if the creator closes the board before anyone joins, call `deleteGame` right away.

### 4.4 Correctness and polish

- [ ] The leaderboard only lists players who have finished a game, because `leagueTable` only covers games with two players. Spec §5b says "each registered user". The service has no "list users" operation, so state this limitation in the report.
- [ ] Remove unused code: `cellX` and `cellY` in `GameBoardWindow`, the duplicate imports in `StartWindow`/`LoginWindow`, and the `main` in `GameBoardWindow`.
- [ ] Add a logout button, or at least make sure closing the lobby exits cleanly. It currently uses `EXIT_ON_CLOSE`.
- [ ] Apply one consistent look across the windows: `BaseWindow` colours on the lobby, score, leaderboard and board windows (Design/Appearance is worth 4 marks).
- [ ] Add a comment header and `@author` to every Java file (spec §13). Several files still carry the NetBeans licence-template boilerplate.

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

### Suggested ownership (adjust as agreed)

Kengo's files are the board, the moves, game over and the sync thread. Logan's are the lobby, scores, leaderboard and timeout. Ivan's are start, login, register and the session.

| Item | Owner |
|---|---|
| Lobby wiring, login → lobby, join flow | Ivan / Logan |
| Shared turn state, `TurnSyncWorker` integration, game-over rules | Kengo |
| Timeout cleaner integration | Logan |
| Report sections and screenshots | All |

---

