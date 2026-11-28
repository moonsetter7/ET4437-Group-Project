/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import javax.swing.*;
import com.tttws.TicTacToeWS;
import java.util.function.Supplier;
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
                // todo in step 3: proxy.joinGame(uid,gid) in a swingworker that opens "O" board
                JOptionPane.showMessageDialog(null, "Joining isn't implemented yet (game " + gameId + ").");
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
