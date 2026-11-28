/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import javax.swing.*;
import com.tttws.TicTacToeWS;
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
    /*
    //Open Lobby window
    public static void openLobbyWindow(){
        //Placeholder = lobbyWindow
        new lobbyWindow().setVisible(true);
    }
    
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
