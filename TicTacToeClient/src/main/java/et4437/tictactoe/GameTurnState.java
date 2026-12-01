package et4437.tictactoe;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author Kengo
 */
public class GameTurnState {
    private volatile boolean myTurn;
    private boolean movePending;
    
    public GameTurnState(boolean initialTurn){
        this.myTurn = initialTurn;
        this.movePending = false;
    }
    
    public synchronized boolean tryBeginMove() {
        if(!myTurn || movePending){
            return false;
        }
        
        movePending = true;
        myTurn = false;
        return true;
    }
    
    public synchronized void moveSucceeded(){
        movePending = false;
        myTurn = false;
    }
    
    public synchronized void moveFailed(){
        movePending = false;
        myTurn = true;
    }
    
    public synchronized void updateTurn(boolean isMyTurn){
        if(!movePending){
            myTurn = isMyTurn;
        }
    }
    
    public synchronized boolean isMyTurn(){
        return myTurn && !movePending;
    }
}
