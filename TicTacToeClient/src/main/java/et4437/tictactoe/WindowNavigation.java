/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import javax.swing.*;
import com.tttws.TicTacToeWS;
import java.util.function.Supplier;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
/**
 *
 * @author kengo
 */
public class WindowNavigation {
    //Open startup window
    public static void openStartupWindow(TicTacToeWS proxy){
        new StartWindow(proxy).setVisible(true);
    }
    
    //Open login window
    public static void openLoginWindow(TicTacToeWS proxy, JFrame startWindow){
        //Placeholder = loginWindow
        new LoginWindow(proxy, startWindow).setVisible(true);
    }
    
    private static void openJoinedGameBoard(TicTacToeWS proxy, int uid, int gameId){
        GameBoardWindow boardWindow = new GameBoardWindow();
        GameOverHandler gameOverHandler = new GameOverHandler(proxy, boardWindow, null);
        GameTurnState turnState = new GameTurnState(false);
        for (int x = 0; x<3; x++){
            for (int y =0; y<3; y++){
                MoveActionListener listener = new MoveActionListener(
                proxy,
                boardWindow,
                x,
                y,
                gameId,
                uid,
                gameOverHandler,
                "O",
                turnState);
                boardWindow.getBoardButton(x, y).addActionListener(listener);
            }
        }
        TurnSyncWorker syncWorker = new TurnSyncWorker(
        proxy,
        gameId,
        moves -> {
            boardWindow.clearBoard();
            for(TurnSyncWorker.Move move : moves){
                String marker = move.getPlayerId() == uid ? "O" : "X";
                boardWindow.setMarker(move.getX(),move.getY(),marker);
                boardWindow.getBoardButton(move.getX(), move.getY()).setEnabled(false);
            }
        },
        status -> boardWindow.setStatus(status),
                outcome -> gameOverHandler.checkGameOver(gameId),
                uid,
                false,
                turnState,
                () -> boardWindow.dispose(),
                null
        );
        Thread syncThread = new Thread(syncWorker);
        syncThread.setDaemon(true);
        syncThread.start();
        // stop polling the server when the joiner's board is closed by listening
        // to board's window status, and tells thread to stop upon window close
        boardWindow.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                syncWorker.stop();
            }
        });
        boardWindow.setVisible(true);
    }
    
    
    
    
    //Open Registration window
    public static void openRegistrationWindow(TicTacToeWS proxy, JFrame startWindow){
        //Placeholder = registrationWindow
        new RegisterWindow(proxy, startWindow).setVisible(true);
    }
    
    //Open Lobby window after successful login
    public static void openLobbyWindow(TicTacToeWS proxy, UserSession session){
        // lets implement the lobby actions interface
        LobbyWindow.LobbyActions actions = new LobbyWindow.LobbyActions() {
            @Override
            public String fetchOpenGames() {
                return proxy.showOpenGames(); 
            }
            
            @Override
            public void createGame() {
                new GameCreationHandler(proxy, session.getUid(), null, null).start();
            }
            
            @Override
            public void joinGame(int gameId) {
                new SwingWorker<String, Void>(){
                    @Override
                    protected String doInBackground() throws Exception{
                        return proxy.joinGame(session.getUid(), gameId);
                    }
                    
                    @Override
                    protected void done(){
                        try{
                            String response = get();
                            
                            if(!"1".equals(response)){
                                JOptionPane.showMessageDialog(null,"Unable to join game: " + response, "Join game error", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                            WindowNavigation.openJoinedGameBoard(proxy,session.getUid(),gameId);
                        }catch (Exception ex){
                            JOptionPane.showMessageDialog(null, "Could not join game: " + ex.getMessage(),"Join game error", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }.execute();
            }
            
            @Override
            public void showScores() {
                new ScoreWindow(session.getUsername(), new Supplier<String>() {
                    @Override
                    public String get() {
                        return proxy.leagueTable();
                    }
                }).setVisible(true);
            }
            
            @Override
            public void showLeaderboard() {
                new LeaderboardWindow(new Supplier<String>() {
                    @Override
                    public String get() {
                        return proxy.leagueTable();
                    }
                }).setVisible(true);
            }
        };
        new LobbyWindow(session.getUsername(), actions).setVisible(true);
    }
    /*
    //open the tic tac toe game window
    public static void openGameWindow(){
        //Placeholder = gameWindow
        new gameWindow().setVisible(true);
    }
    
    //open scores window
    public static void openScoreWindow(){
        //Placeholder = scoreWindow
        new scoreWindow().setVisible(true);
    }
    
    //open leaderboard window
    public static void openLeaderboardWindow(){
        //placeholder = leaderboardWindow
        new leaderboardWindow().setVisible(true);
    }
*/
}
