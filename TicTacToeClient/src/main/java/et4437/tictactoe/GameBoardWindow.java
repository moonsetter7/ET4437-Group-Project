/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 *
 * @author Kengo
 */
public class GameBoardWindow extends JFrame{
    private JButton[][] boardButtons;
    private JLabel statusLabel;
    
    private static final int SIZE = 3;
    
    //GUI for the game board
    public GameBoardWindow(){
        BaseWindow.configureFrame(this, "Tic Tac Toe - Game");
        // the 3x3 grid needs a square window, so override the standard size
        setSize(500,500);
        setLocationRelativeTo(null);
        // frames add components straight to the content pane, so colour it too
        BaseWindow.configurePanel((JPanel) getContentPane());
        
        setLayout(new BorderLayout(10,10));
        
        JLabel title = new JLabel("TicTacToe Game", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 24));
        
        add(title, BorderLayout.NORTH);
        
        JPanel boardPanel = new JPanel(new GridLayout(SIZE,SIZE, 5, 5));
        BaseWindow.configurePanel(boardPanel);
        
        boardButtons = new JButton[SIZE][SIZE];
        
        for(int y =0; y< SIZE; y++){
            for (int x = 0; x<SIZE; x++){
                JButton cell = new JButton();
                cell.setFont(new Font("Arial", Font.BOLD, 45));
                cell.setFocusPainted(false);
                cell.setBackground(BaseWindow.BACKGROUND_COLOR);
                
                boardButtons[x][y] = cell;
                
                final int cellX = x;
                final int cellY = y;
                
                
                boardPanel.add(cell);
            }
        }
        add(boardPanel, BorderLayout.CENTER);
        
        statusLabel = new JLabel("Waiting for opponent to join", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        
        add(statusLabel, BorderLayout.SOUTH);
        
        
    }
    //Methods used for the game
    //Display X or O on the cells
    public void setMarker(int x , int y, String mark){
        if(x<0 || x>= SIZE || y<0 || y>= SIZE){
            throw new IllegalArgumentException("Invalid coordinate");
        }
        
        if(!mark.equals("X") && !mark.equals("O")){
            throw new IllegalArgumentException("Invalid mark");
        }
        boardButtons[x][y].setText(mark);
        boardButtons[x][y].setEnabled(false);
    }
    
    public JButton getBoardButton(int x, int y){
        return boardButtons[x][y];
    }
    
    public void clearBoard(){
        for(int x = 0; x<SIZE; x++){
            for(int y=0; y<SIZE; y++){
                boardButtons[x][y].setText("");
                boardButtons[x][y].setEnabled(true);
            }
        }
    }
    
    public void setStatus(String message) {
        statusLabel.setText(message);
    }
    
    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> {
            GameBoardWindow window = new GameBoardWindow();
            window.setVisible(true);
        });
    }
    
    
    
}
