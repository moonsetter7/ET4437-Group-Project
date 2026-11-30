/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package et4437.tictactoe;
import javax.swing.*;
import java.awt.*;
import com.tttws.TicTacToeWS;
import com.tttws.TicTacToeWebService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

/**
 * Starting window. Offers client two distinct choices: 'Login using existing
 * credentials', or 'Create an account (register)' using JButtons.
 * @author Etho
 */
public class StartWindow extends JFrame {
    /**
     * Makes the start window 
     * @param proxy     the web service proxy that's passed on to
     *                  the login and registration windows        
     */
    public StartWindow(TicTacToeWS proxy) {
        BaseWindow.configureFrame(this, "Tic Tac Toe");
        // Closing this window MUST exit the whole application
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // using flowlayout because we only use two buttons
        JPanel panel = new JPanel(new FlowLayout());
        
        // add a push button to login
        JButton loginBtn = new JButton("Login using existing credentials");
        panel.add(loginBtn);
        // add a push button to register
        JButton registerBtn = new JButton("Create an account");
        panel.add(registerBtn);
        
        loginBtn.addActionListener(e-> WindowNavigation.openLoginWindow(proxy,this));
        registerBtn.addActionListener(e->WindowNavigation.openRegistrationWindow(proxy,this));
        
        BaseWindow.configurePanel(panel);
        add(panel);
        
        // condense startwindow, its a small window anyways
        pack();
        setLocationRelativeTo(null);
        
    }
}
