package et4437.tictactoe;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
import com.tttws.TicTacToeWS;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/**
 *
 * @author kengo
 */
public class MoveActionListener implements ActionListener{
    
    private final TicTacToeWS proxy;
    private final GameBoardWindow boardWindow;
    
    private final int x;
    private final int y;
    private final int gameId;
    private final int playerId;
    
    private final GameOverHandler gameOverHandler;
    
    private boolean myTurn = true;
    
    private final String marker;
    private final GameTurnState turnState;
    
    public MoveActionListener(
            TicTacToeWS proxy,
            GameBoardWindow boardWindow,
            int x,
            int y,
            int gameId,
            int playerId,
            GameOverHandler gameOverHandler,
            String marker,
            GameTurnState turnState
            ){
        this.proxy = proxy;
        this.boardWindow = boardWindow;
        this.x = x;
        this.y = y;
        this.gameId = gameId;
        this.playerId = playerId;
        this.gameOverHandler = gameOverHandler;
        this.marker = marker;
        this.turnState = turnState;
    }
    
    @Override
    public void actionPerformed(ActionEvent e){
        if(!turnState.tryBeginMove()){
            JOptionPane.showMessageDialog(boardWindow, "Not your turn!");
            return;
        }
        
        JButton clickedButton = (JButton) e.getSource();
        
        //Prevent multiple clicks
        clickedButton.setEnabled(false);
        
        new SwingWorker<String, Void>(){
            @Override
            protected String doInBackground() throws Exception{
                String squareStatus = proxy.checkSquare(x,y,gameId);
                
                if("1".equals(squareStatus)){
                    return "Occupied";
                }
                if(!"0".equals(squareStatus)){
                    return "Error " + squareStatus;
                }
                return proxy.takeSquare(x, y, gameId, playerId);
            }
            
            @Override
            protected void done(){
                try{
                    String response = get();
                    if("Occupied".equals(response)){
                        JOptionPane.showMessageDialog(boardWindow, "Square is taken");
                        turnState.moveFailed();
                        clickedButton.setEnabled(false);
                        return;
                    }
                    if("1".equals(response)){
                        boardWindow.setMarker(x,y,marker);
                        
                        turnState.moveSucceeded();
                        
                        gameOverHandler.checkGameOver(gameId);
                    }else{
                        JOptionPane.showMessageDialog(boardWindow, "Move failed " + response);
                        turnState.moveFailed();
                        clickedButton.setEnabled(true);
                    }
                }catch (Exception ex){
                    JOptionPane.showMessageDialog(boardWindow, "Couldnt send move " + ex.getMessage());
                    turnState.moveFailed();
                    clickedButton.setEnabled(true);
                }
            }
        }.execute();
    }
    public void setMyTurn(boolean myTurn){
        this.myTurn = myTurn;
    }
}
