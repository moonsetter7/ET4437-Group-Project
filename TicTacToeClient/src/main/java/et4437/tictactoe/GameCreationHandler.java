package et4437.tictactoe;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
import com.tttws.TicTacToeWS;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
/**
 *
 * @author Kengo
 */
public class GameCreationHandler implements ActionListener{
    
    private final TicTacToeWS proxy;
    private final int uid;
    private final Consumer<Integer> openBoard;
    private final JButton createGameButton;
    
    public GameCreationHandler(
    TicTacToeWS proxy,
            int uid,
            JButton createGameButton,
            Consumer<Integer> openBoard){
        this.proxy = proxy;
        this.uid = uid;
        this.createGameButton = createGameButton;
        this.openBoard = openBoard;
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {

        // Only create 1 game
        if (createGameButton != null) createGameButton.setEnabled(false);

        new SwingWorker<Integer, Void>() {

            @Override
            protected Integer doInBackground() throws Exception {

                // Calling SOAP operation
                String response = proxy.newGame(uid);

                if (response == null || response.trim().isEmpty()) {
                    throw new Exception("The server returned an empty response.");
                }

                // The server returns the game ID, and parse the response
                try {
                    return Integer.parseInt(response.trim());
                } catch (NumberFormatException ex) {
                    throw new Exception(
                        "Could not create game. Server response: " + response
                    );
                }
            }

            @Override
            protected void done() {
                try {
                    int gameId = get();

                    JOptionPane.showMessageDialog(
                        null,
                        "Game created successfully!\nGame ID: " + gameId,
                        "Game Created",
                        JOptionPane.INFORMATION_MESSAGE
                    );

                        // Open the game board
                    openGameBoard(gameId);

                } catch (Exception ex) {

                    Throwable cause = ex.getCause();

                    String message = (cause != null)
                            ? cause.getMessage()
                            : ex.getMessage();

                    JOptionPane.showMessageDialog(
                        null,
                        "Unable to create game:\n" + message,
                        "Game Creation Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } finally {
                    if (createGameButton != null) createGameButton.setEnabled(true);
                }
            }

        }.execute();
    }
    
    /**
     * GameCreationHandler is for a button's actionlistener, meaning all work
     * is performed within an actionPerformed(actionevent).
     * Lobby Window has its own private create button, where creategame() is 
     * called with no event. So we have to add an entry point that doesn't need
     * an event with start()
    **/
    public void start() {
        actionPerformed(null);
    }
    private void openGameBoard(int gameId){
        GameBoardWindow boardWindow = new GameBoardWindow();
        GameOverHandler gameOverHandler = new GameOverHandler(proxy,boardWindow, null);
        GameTurnState turnState = new GameTurnState(false);
        GameTimeoutCleaner timeoutCleaner = new GameTimeoutCleaner(gameId, gid -> proxy.deleteGame(gid,uid),
        () -> {
            JOptionPane.showMessageDialog(boardWindow, "Game has expired since no one joined within 15 minutes.", "Game expired", JOptionPane.INFORMATION_MESSAGE);
            boardWindow.dispose();
        });
        timeoutCleaner.start();
        for(int x =0; x < 3; x++){
            for (int y = 0; y< 3; y++){
                MoveActionListener listener = 
                        new MoveActionListener(
                        proxy,
                        boardWindow,
                        x,
                        y,
                        gameId,
                        uid,
                        gameOverHandler,
                        "X",
                        turnState);
                boardWindow.getBoardButton(x,y).addActionListener(listener);
            }
        }
        TurnSyncWorker syncWorker = new TurnSyncWorker(proxy, gameId,
        moves -> {
            boardWindow.clearBoard();
            for(TurnSyncWorker.Move move: moves){
                String marker = move.getPlayerId() == uid ? "X" : "O";
                boardWindow.setMarker(move.getX(),move.getY(),marker);
                boardWindow.getBoardButton(move.getX(), move.getY()).setEnabled(false);
            }
        },
            status -> boardWindow.setStatus(status),
                outcome -> gameOverHandler.checkGameOver(gameId),
                uid,
                true,
                turnState,
                () -> boardWindow.dispose(),
                timeoutCleaner
        );
        Thread syncThread = new Thread(syncWorker);
        syncThread.setDaemon(true);
        syncThread.start();
        
        // If the creator closes the board before anyone joins, delete the game
        // right away. The server only deletes unstarted games of the creator
        // (it answers ERROR-GAMESTARTED otherwise), so this is safe to call
        // whenever the board closes.
        boardWindow.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent we) {
                syncWorker.stop();
                Thread t = new Thread(() -> {
                    try {
                        proxy.deleteGame(gameId, uid);
                    } catch (RuntimeException ex) {
                        // server unreachable: nothing more we can do
                    }
                }, "DeleteUnstartedGame-" + gameId);
                t.setDaemon(true);
                t.start();
            }
        });
        
        boardWindow.setVisible(true);
    }
}

