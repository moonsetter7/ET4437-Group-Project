/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import com.tttws.TicTacToeWS;
import javax.swing.*;
import java.util.function.Consumer;

/**
 *
 * @author kengo
 */
public class GameOverHandler {
    private TicTacToeWS proxy;
    private GameBoardWindow boardWindow;
    private Consumer<Integer> scoreUpdater;
    // set once this board has shown the result, so the dialog only appears once
    private boolean gameEnded = false;
    
    public GameOverHandler(TicTacToeWS proxy, GameBoardWindow boardWindow, Consumer<Integer> scoreUpdater){
        this.proxy = proxy;
        this.boardWindow = boardWindow;
        this.scoreUpdater = scoreUpdater;
    }
    
    public void checkGameOver(int gameId){
        SwingWorker<String, Void> worker = new SwingWorker<String,Void>(){
            @Override
            protected String doInBackground() throws Exception {
                return proxy.checkWin(gameId);
            }
            @Override
            protected void done(){
                try{
                    String result = get();
                    switch(result) {
                        case"0":
                            break;
                            
                        case"1":
                            endGame(gameId,1,"Player 1 (X) wins");
                            break;
                        
                        case "2":
                            endGame(gameId, 2, "Player 2 (O) wins");
                            break;
                            
                        case "3":
                            endGame(gameId, 3, "Draw");
                            break;
                            
                        default:
                            JOptionPane.showMessageDialog(boardWindow,"Cant check game outcome" + result);
                            break;
                    }
                    
                }catch(Exception e){
                    JOptionPane.showMessageDialog(boardWindow, "Error checking game outcome " + e.getMessage());
                }
            }
        };
        worker.execute();
    }
    private void endGame(int gameId, int outcome, String message){
        // the mover reaches here twice (after their move and from the sync thread)
        if(gameEnded){
            return;
        }
        gameEnded = true;
        try{
            String response = proxy.setGameState(gameId,outcome);
            
            if(!"1".equals(response)){
                JOptionPane.showMessageDialog(boardWindow, "Couldnt save game state " + response);
            }
            if(scoreUpdater != null){
                scoreUpdater.accept(outcome);
            }
            for(int x = 0; x<3; x++){
                for(int y=0; y<3; y++){
                    boardWindow.getBoardButton(x,y).setEnabled(false);
                }
            }
            JOptionPane.showMessageDialog(boardWindow,message,"Game Over",JOptionPane.INFORMATION_MESSAGE);
        }catch(Exception e){
            JOptionPane.showMessageDialog(boardWindow, "Error finishing game " + e.getMessage());
        }
    }
}
