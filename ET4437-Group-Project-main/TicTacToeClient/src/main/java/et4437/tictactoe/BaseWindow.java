/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;

import javax.swing.*;
import java.awt.*;
/**
 *
 * @author kengo
 */
public class BaseWindow {
    //Basic window size
    public static final int WINDOW_WIDTH = 600;
    public static final int WINDOW_HEIGHT = 400;
    
    //Basic color scheme
    public static final Color BACKGROUND_COLOR = new Color(245,245,245);
    public static final Color PRIMARY_COLOR = new Color(74,95,53);
    
    //Basic configuration for when making a frame
    public static void configureFrame(JFrame frame, String title){
        frame.setTitle(title);
        frame.setSize(WINDOW_WIDTH,WINDOW_HEIGHT);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setBackground(BACKGROUND_COLOR);
        frame.setResizable(false);
    }
    
    public static void configurePanel(JPanel panel){
        panel.setBackground(BACKGROUND_COLOR);
        panel.setFont(new Font("Arial",Font.PLAIN,14));
    }
    
}
