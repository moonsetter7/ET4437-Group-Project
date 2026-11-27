/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import com.tttws.TicTacToeWS;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
/**
 *
 * @author kengo
 */
public class TurnSyncWorker implements Runnable{
    private final TicTacToeWS proxy;
    private final int gameId;
    //Update boardwindow
    private final Consumer<List<Move>> boardUpdater;
    //Status of turn
    private final Consumer<String> statusUpdater;
    //Game over 
    private final Consumer<Integer> gameOverHandler;
    
    private volatile boolean running = true;
    
    private static final long POLL_INTERVAL = 1000;
    
    public TurnSyncWorker(TicTacToeWS proxy, int gameId, Consumer<List<Move>> boardUpdater, Consumer<String> statusUpdater, Consumer<Integer> gameOverHandler){
        this.proxy = proxy;
        this.gameId = gameId;
        this.boardUpdater = boardUpdater;
        this.statusUpdater = statusUpdater;
        this.gameOverHandler = gameOverHandler;
    }
    @Override
    public void run(){
        String previousBoard = "";
        
        while(running){
            try{
                String stateResponse = proxy.getGameState(gameId);
                int gameState = Integer.parseInt(stateResponse.trim());
                
                if(gameState == -1 || gameState == 0){
                    String boardResponse = proxy.getBoard(gameId);
                    if(boardResponse != null && !boardResponse.startsWith("ERROR") && !boardResponse.equals(previousBoard)){
                        List<Move> moves = parseBoard(boardResponse);
                        previousBoard = boardResponse;
                        
                        SwingUtilities.invokeLater(() -> {
                            boardUpdater.accept(moves);
                            statusUpdater.accept(gameState == -1 ? "Waiting for opponent to join" : "Board updated");
                        });
                    }
                    
                    if (gameState == -1){
                        updateStatus("Waiting for opponent to join game");
                    }else{
                        updateStatus("Game in progress");
                    }
                }else if(gameState >= 1 && gameState <= 3){
                    final int finalState = gameState;
                    
                    SwingUtilities.invokeLater(() -> {
                        gameOverHandler.accept(finalState);
                    });
                    stop();
                    break;
            }else{
                    updateStatus("Unexpected game State" + stateResponse);
                }
                Thread.sleep(POLL_INTERVAL);
            
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
            stop();
        }catch(Exception e){
            updateStatus("Connection problem " + e.getMessage());
            try{
                Thread.sleep(POLL_INTERVAL);
            }catch(InterruptedException interrupted){
                Thread.currentThread().interrupt();
                stop();
            }
        }
    }
    }
    
    
    //Parsing board from server format
    private List<Move> parseBoard(String boardResponse){
        List<Move> moves = new ArrayList<>();
        String[] rows = boardResponse.split("\\r?\\n");
        
        for(String row: rows){
            if(row.trim().isEmpty()){
                continue;
            }
            
            String [] values = row.trim().split(",");
            
            if(values.length != 3){
                continue;
            }
            
            try{
                int playerId = Integer.parseInt(values[0].trim());
                int x = Integer.parseInt(values[1].trim());
                int y = Integer.parseInt(values[2].trim());
                
                moves.add(new Move(playerId, x,y));
            }catch(NumberFormatException e){
                //ignoring malformed rows
            }
        }
        return moves;
    }
    
    private void updateStatus(String message){
        SwingUtilities.invokeLater(() -> statusUpdater.accept(message));
    }
    
    public void stop(){
        running = false;
    }
    
    public static class Move{
        private final int playerId;
        private final int x;
        private final int y;
        
        public Move(int playerId, int x, int y){
            this.playerId = playerId;
            this.x = x;
            this.y = y;
        }
        
        public int getPlayerId(){
            return playerId;
        }
        public int getX(){
            return x;
        }
        public int getY(){
            return y;
        }
    }
    
}
