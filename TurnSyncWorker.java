package et4437.tictactoe;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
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
    
    private final int uid;
    
    private final boolean createdGame;
    
    private final GameTurnState turnState;
    
    private final Runnable closeBoard;
    
    private final GameTimeoutCleaner timeoutCleaner;
    
    public TurnSyncWorker(TicTacToeWS proxy, int gameId, Consumer<List<Move>> boardUpdater, Consumer<String> statusUpdater, Consumer<Integer> gameOverHandler, int uid, boolean createdGame, GameTurnState turnState, Runnable closeBoard, GameTimeoutCleaner timeoutCleaner){
        this.proxy = proxy;
        this.gameId = gameId;
        this.boardUpdater = boardUpdater;
        this.statusUpdater = statusUpdater;
        this.gameOverHandler = gameOverHandler;
        this.uid = uid;
        this.createdGame = createdGame;
        this.turnState = turnState;
        this.closeBoard = closeBoard;
        this.timeoutCleaner = timeoutCleaner;
    }
    @Override
    public void run(){
        String previousBoard = "";
        
        while(running){
            try{
                String stateResponse = proxy.getGameState(gameId);
                if(stateResponse == null || stateResponse.trim().startsWith("ERROR")){
                    String error = stateResponse == null ? "The server returns empty game state" : stateResponse.trim();
                    if("ERROR-NOGAME".equals(error)){
                        stop();
                        SwingUtilities.invokeLater(() -> {
                            statusUpdater.accept("This game no longer exists, it may have expired.");
                            if(closeBoard != null){
                                closeBoard.run();
                            }
                        });
                        break;
                    }else if ("ERROR-DB".equals(error)){
                        updateStatus("Database error. Please try again later.");
                    }else{
                        updateStatus("Server error: " + error);
                    }
                    Thread.sleep(POLL_INTERVAL);
                    continue;
                }
                int gameState = Integer.parseInt(stateResponse.trim());
                
                if(gameState == -1 || gameState == 0){
                    if(gameState == 0 && timeoutCleaner != null){
                        timeoutCleaner.cancel();
                    }
                    String boardResponse = proxy.getBoard(gameId);
                    List<Move> moves = new ArrayList<>();
                    if(boardResponse != null && !boardResponse.startsWith("ERROR")){
                        moves = parseBoard(boardResponse);
                    }
                    boolean isMyTurn = false;
                    
                    if(gameState == -1){
                        // Spec 5c: the creator makes the first move straight away,
                        // before anyone has joined. Once it is made, they just wait.
                        isMyTurn = createdGame && moves.isEmpty();
                    }else if (gameState == 0 && moves.isEmpty()){
                        // Creator always moves first; the joiner waits for it.
                        isMyTurn = createdGame;
                    }else if (gameState ==0 && !moves.isEmpty()){
                        int lastPlayerId = moves.get(moves.size() -1).getPlayerId();
                        isMyTurn = (lastPlayerId != uid);
                    }
                    final boolean turn = isMyTurn;
                    SwingUtilities.invokeLater(() -> {
                        turnState.updateTurn(turn);
                    });
                    
                    if (boardResponse != null && !boardResponse.startsWith("ERROR") && !boardResponse.equals(previousBoard)){
                        previousBoard = boardResponse;
                        List<Move> finalMoves = new ArrayList<>(moves);
                        
                        SwingUtilities.invokeLater(() -> {
                            boardUpdater.accept(finalMoves);
                        });
                    }
                    
                    
                    if (gameState == -1){
                        updateStatus(isMyTurn ? "Your turn - make the first move"
                                : "Waiting for opponent to join game");
                    }else{
                        updateStatus(isMyTurn ? "Your turn" : "Opponent's turn");
                    }
                }else if(gameState >= 1 && gameState <= 3){
                    final int finalState = gameState;
                    
                    SwingUtilities.invokeLater(() -> {
                        turnState.updateTurn(false);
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
